package com.volt.launcher.media

import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.PlaybackState

data class MediaSessionInfo(
    val packageName: String,
    val label: String,
    val isActive: Boolean
)

data class MediaUiState(
    val permissionGranted: Boolean = false,
    val sessions: List<MediaSessionInfo> = emptyList(),
    val activePackage: String? = null,
    val appLabel: String = "",
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val canSeek: Boolean = false,
    val canSkipNext: Boolean = false,
    val canSkipPrevious: Boolean = false,
    val artwork: Bitmap? = null,
    val error: String? = null
) {
    val hasSession: Boolean get() = activePackage != null
    val hasMetadata: Boolean get() = title.isNotBlank()
    val progressFraction: Float
        get() = if (durationMs > 0L) (positionMs.toFloat() / durationMs).coerceIn(0f, 1f) else 0f
}

object MediaStateMapper {
    fun isPlaying(state: PlaybackState?): Boolean =
        state?.state == PlaybackState.STATE_PLAYING

    fun isBuffering(state: PlaybackState?): Boolean =
        state?.state == PlaybackState.STATE_BUFFERING ||
            state?.state == PlaybackState.STATE_CONNECTING

    fun canSeek(state: PlaybackState?): Boolean =
        state != null && (state.actions and PlaybackState.ACTION_SEEK_TO) != 0L

    fun canSkipNext(state: PlaybackState?): Boolean =
        state != null && (state.actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L

    fun canSkipPrevious(state: PlaybackState?): Boolean =
        state != null && (state.actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L

    fun title(metadata: MediaMetadata?): String =
        metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)?.trim().orEmpty()

    fun artist(metadata: MediaMetadata?): String {
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.trim().orEmpty()
        if (artist.isNotBlank()) return artist
        return metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.trim().orEmpty()
    }

    fun album(metadata: MediaMetadata?): String =
        metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM)?.trim().orEmpty()

    fun duration(metadata: MediaMetadata?): Long {
        val direct = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        return direct.coerceAtLeast(0L)
    }
}
