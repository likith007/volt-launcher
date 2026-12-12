package com.volt.launcher.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.util.LruCache
import com.volt.launcher.core.config.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Bridges the system notification listener to the launcher. The listener service
 * only notifies this process; it does not read notification content for display.
 */
object MediaListenerBridge {
    @Volatile
    var onConnected: (() -> Unit)? = null
}

class MediaNotificationListener : NotificationListenerService() {
    override fun onListenerConnected() {
        super.onListenerConnected()
        MediaListenerBridge.onConnected?.invoke()
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        MediaListenerBridge.onConnected?.invoke()
    }
}

data class MediaCommandResult(val success: Boolean, val message: String? = null)

class MediaRepository(
    private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val sessionManager =
        context.getSystemService(MediaSessionManager::class.java)
    private val listenerComponent = ComponentName(context, MediaNotificationListener::class.java)
    private val artworkCache = LruCache<String, Bitmap>(12 * 1024)

    private val _state = MutableStateFlow(MediaUiState())
    val state: StateFlow<MediaUiState> = _state.asStateFlow()

    private var controllers = mutableMapOf<String, MediaController>()
    private var active: MediaController? = null
    private var pollingJob: Job? = null
    private var registered = false
    private var lastArtworkKey: String = ""

    private val sessionListener = MediaSessionManager.OnActiveSessionsChangedListener { list ->
        applySessions(list.orEmpty())
    }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = refreshState()
        override fun onPlaybackStateChanged(state: PlaybackState?) = refreshState()
        override fun onSessionDestroyed() {
            reconnectSessions()
        }
    }

    init {
        MediaListenerBridge.onConnected = { reconnectSessions() }
        scope.launch {
            if (hasNotificationAccess()) {
                reconnectSessions()
            } else {
                _state.value = MediaUiState(
                    permissionGranted = false,
                    error = "Notification access is required to read media sessions"
                )
            }
        }
    }

    fun hasNotificationAccess(): Boolean {
        val manager = sessionManager ?: return false
        return runCatching {
            manager.getActiveSessions(listenerComponent)
            true
        }.getOrElse { false }
    }

    fun start() {
        if (registered) return
        if (!hasNotificationAccess()) {
            _state.value = _state.value.copy(
                permissionGranted = false,
                error = "Notification access is required to read media sessions"
            )
            return
        }
        runCatching {
            sessionManager?.addOnActiveSessionsChangedListener(sessionListener, listenerComponent)
            registered = true
            reconnectSessions()
        }.onFailure {
            _state.value = _state.value.copy(
                permissionGranted = false,
                error = it.message ?: "Could not access media sessions"
            )
        }
    }

    /** Re-discovers sessions and refreshes the current controller state. */
    fun refresh() {
        reconnectSessions()
    }

    fun stop() {
        runCatching {
            if (registered) {
                sessionManager?.removeOnActiveSessionsChangedListener(sessionListener)
            }
        }
        registered = false
        pollingJob?.cancel()
        pollingJob = null
        controllers.values.forEach { runCatching { it.unregisterCallback(controllerCallback) } }
        controllers.clear()
        active = null
        _state.value = _state.value.copy(sessions = emptyList(), playing = false)
    }

    private fun reconnectSessions() {
        if (!hasNotificationAccess()) {
            _state.value = MediaUiState(
                permissionGranted = false,
                error = "Notification access is required to read media sessions"
            )
            return
        }
        start()
        val sessions = runCatching {
            sessionManager?.getActiveSessions(listenerComponent).orEmpty()
        }.getOrElse {
            _state.value = _state.value.copy(error = it.message ?: "Session discovery failed")
            return
        }
        applySessions(sessions)
    }

    private fun applySessions(sessions: List<MediaController>) {
        val previousActivePackage = active?.packageName
        controllers.values.forEach { runCatching { it.unregisterCallback(controllerCallback) } }
        controllers = sessions.associateBy { it.packageName }.toMutableMap()
        controllers.values.forEach { controller ->
            runCatching { controller.registerCallback(controllerCallback) }
        }

        val preferred = settingsRepository.settings.value.preferredMediaPlayer
        val chosenPackage = MediaSelectionPolicy.choose(
            candidates = controllers.values.map { controller ->
                val metadata = runCatching { controller.metadata }.getOrNull()
                MediaCandidate(
                    packageName = controller.packageName,
                    playing = controller.playbackState?.state == PlaybackState.STATE_PLAYING,
                    hasMetadata = !MediaStateMapper.title(metadata).isBlank()
                )
            },
            preferredPackage = preferred,
            previousPackage = previousActivePackage
        )
        val chosen = chosenPackage?.let { controllers[it] }

        active = chosen
        if (chosen != null && pollingJob == null) {
            startPolling()
        }
        if (chosen == null) {
            pollingJob?.cancel()
            pollingJob = null
        }
        _state.value = _state.value.copy(permissionGranted = true)
        refreshState()
    }

    private fun startPolling() {
        pollingJob?.cancel()
        pollingJob = scope.launch {
            while (isActive) {
                refreshState()
                delay(if (_state.value.playing) 900L else 2500L)
            }
        }
    }

    fun selectSession(packageName: String) {
        val controller = controllers[packageName] ?: return
        active = controller
        refreshState()
    }

    private fun refreshState() {
        val controller = active
        if (controller == null) {
            lastArtworkKey = ""
            _state.value = _state.value.copy(
                permissionGranted = hasNotificationAccess(),
                artwork = null,
                sessions = controllers.map {
                    MediaSessionInfo(it.key, labelFor(it.key), it.key == active?.packageName)
                },
                activePackage = null,
                title = "",
                artist = "",
                album = "",
                playing = false,
                positionMs = 0L,
                durationMs = 0L,
                canSeek = false,
                canSkipNext = false,
                canSkipPrevious = false
            )
            return
        }

        val metadata = runCatching { controller.metadata }.getOrNull()
        val playback = runCatching { controller.playbackState }.getOrNull()
        val title = MediaStateMapper.title(metadata)
        val artist = MediaStateMapper.artist(metadata)
        val album = MediaStateMapper.album(metadata)
        val duration = MediaStateMapper.duration(metadata)
        val position = if (playback != null && playback.state == PlaybackState.STATE_PLAYING) {
            (playback.position + (SystemClock.elapsedRealtime() - playback.lastPositionUpdateTime) *
                (playback.playbackSpeed.takeIf { it > 0f } ?: 0f)).toLong()
        } else {
            playback?.position ?: 0L
        }.coerceAtLeast(0L)

        val key = "${controller.packageName}|$title|$artist|$album"
        if (key != lastArtworkKey) {
            lastArtworkKey = key
            val cached = artworkCache.get(key)
            if (cached != null) {
                _state.value = _state.value.copy(artwork = cached)
            } else {
                // Never keep the previous track's cover on screen while the new
                // metadata has no artwork or its artwork is still loading.
                _state.value = _state.value.copy(artwork = null)
                loadArtwork(controller, metadata, key)
            }
        }

        _state.value = _state.value.copy(
            permissionGranted = true,
            sessions = controllers.map {
                MediaSessionInfo(it.key, labelFor(it.key), it.key == controller.packageName)
            },
            activePackage = controller.packageName,
            appLabel = labelFor(controller.packageName),
            title = title.ifBlank { "Unknown track" },
            artist = artist,
            album = album,
            playing = MediaStateMapper.isPlaying(playback),
            buffering = MediaStateMapper.isBuffering(playback),
            positionMs = position.coerceAtMost(if (duration > 0) duration else position),
            durationMs = duration,
            canSeek = MediaStateMapper.canSeek(playback),
            canSkipNext = MediaStateMapper.canSkipNext(playback),
            canSkipPrevious = MediaStateMapper.canSkipPrevious(playback),
            error = null
        )
        if (pollingJob == null) startPolling()
    }

    private fun loadArtwork(controller: MediaController, metadata: MediaMetadata?, key: String) {
        scope.launch {
            val bitmap = withContext(Dispatchers.IO) {
                runCatching {
                    val direct = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                        ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
                    if (direct != null) {
                        downscale(direct, 256)
                    } else {
                        val uri: Uri? = metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
                            ?.let { Uri.parse(it) }
                            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ART_URI)
                                ?.let { Uri.parse(it) }
                        uri?.let { loadFromUri(it, 256) }
                    }
                }.getOrNull()
            }
            if (bitmap != null) {
                artworkCache.put(key, bitmap)
                if (lastArtworkKey == key) {
                    _state.value = _state.value.copy(artwork = bitmap)
                }
            }
        }
    }

    fun artwork(): Bitmap? = _state.value.artwork

    fun playPause(): MediaCommandResult {
        val controller = active ?: return MediaCommandResult(false, "No active media session")
        val actions = controller.playbackState?.actions ?: 0L
        return runCatching {
            if (MediaStateMapper.isPlaying(controller.playbackState)) {
                controller.transportControls.pause()
            } else {
                if (actions and PlaybackState.ACTION_PLAY == 0L) {
                    return MediaCommandResult(false, "This app does not accept play commands")
                }
                controller.transportControls.play()
            }
            MediaCommandResult(true)
        }.getOrElse { MediaCommandResult(false, it.message ?: "Playback command failed") }
    }

    fun next(): MediaCommandResult {
        val controller = active ?: return MediaCommandResult(false, "No active media session")
        if (!MediaStateMapper.canSkipNext(controller.playbackState)) {
            return MediaCommandResult(false, "Next is not supported by this app")
        }
        return runCatching {
            controller.transportControls.skipToNext()
            MediaCommandResult(true)
        }.getOrElse { MediaCommandResult(false, it.message ?: "Next failed") }
    }

    fun previous(): MediaCommandResult {
        val controller = active ?: return MediaCommandResult(false, "No active media session")
        if (!MediaStateMapper.canSkipPrevious(controller.playbackState)) {
            return MediaCommandResult(false, "Previous is not supported by this app")
        }
        return runCatching {
            controller.transportControls.skipToPrevious()
            MediaCommandResult(true)
        }.getOrElse { MediaCommandResult(false, it.message ?: "Previous failed") }
    }

    fun seekTo(positionMs: Long): MediaCommandResult {
        val controller = active ?: return MediaCommandResult(false, "No active media session")
        if (!MediaStateMapper.canSeek(controller.playbackState)) {
            return MediaCommandResult(false, "Seeking is not supported by this app")
        }
        return runCatching {
            controller.transportControls.seekTo(positionMs.coerceAtLeast(0L))
            MediaCommandResult(true)
        }.getOrElse { MediaCommandResult(false, it.message ?: "Seek failed") }
    }

    fun selectNextSession() {
        val values = controllers.values.toList()
        if (values.size < 2) return
        val currentIndex = values.indexOfFirst { it.packageName == active?.packageName }
        val next = values[(currentIndex + 1).mod(values.size)]
        active = next
        refreshState()
    }

    private fun labelFor(packageName: String): String = runCatching {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString()
    }.getOrDefault(packageName)

    private fun downscale(source: Bitmap, maxSize: Int): Bitmap {
        val largest = maxOf(source.width, source.height)
        if (largest <= maxSize) return source
        val ratio = maxSize.toFloat() / largest
        val scaled = Bitmap.createScaledBitmap(
            source,
            (source.width * ratio).toInt().coerceAtLeast(1),
            (source.height * ratio).toInt().coerceAtLeast(1),
            true
        )
        if (scaled !== source) source.recycle()
        return scaled
    }

    private fun loadFromUri(uri: Uri, maxSize: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > maxSize * 2 && bounds.outHeight / sample > maxSize * 2) {
            sample *= 2
        }
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null
        return if (maxOf(bitmap.width, bitmap.height) > maxSize) {
            val ratio = maxSize.toFloat() / maxOf(bitmap.width, bitmap.height)
            val scaled = Bitmap.createScaledBitmap(
                bitmap,
                (bitmap.width * ratio).toInt().coerceAtLeast(1),
                (bitmap.height * ratio).toInt().coerceAtLeast(1),
                true
            )
            if (scaled !== bitmap) bitmap.recycle()
            scaled
        } else {
            bitmap
        }
    }
}
