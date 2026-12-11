package com.volt.launcher.ui.screens

import android.content.Intent
import android.content.res.ColorStateList
import android.provider.Settings
import android.util.TypedValue
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.volt.launcher.R
import com.volt.launcher.core.common.dpInt
import com.volt.launcher.core.common.formatDuration
import com.volt.launcher.core.common.setPressableBackground
import com.volt.launcher.core.common.setRoundedBackground
import com.volt.launcher.core.config.AppSettings
import com.volt.launcher.core.navigation.Destination
import com.volt.launcher.data.AppContainer
import com.volt.launcher.design.theme.VoltPalette
import com.volt.launcher.media.MediaUiState
import com.volt.launcher.ui.Screen

class MediaScreen(
    host: com.volt.launcher.MainActivity,
    container: AppContainer
) : Screen(host, container, R.layout.screen_media) {

    private val accessChip: TextView = root.findViewById(R.id.accessChip)
    private val body: View = root.findViewById(R.id.body)
    private val artwork: ImageView = root.findViewById(R.id.artwork)
    private val artworkPlaceholder: ImageView = root.findViewById(R.id.artworkPlaceholder)
    private val appLabel: TextView = root.findViewById(R.id.appLabel)
    private val title: TextView = root.findViewById(R.id.title)
    private val artist: TextView = root.findViewById(R.id.artist)
    private val album: TextView = root.findViewById(R.id.album)
    private val seekBar: SeekBar = root.findViewById(R.id.seekBar)
    private val position: TextView = root.findViewById(R.id.position)
    private val duration: TextView = root.findViewById(R.id.duration)
    private val previous: ImageButton = root.findViewById(R.id.previous)
    private val playPause: ImageButton = root.findViewById(R.id.playPause)
    private val next: ImageButton = root.findViewById(R.id.next)
    private val audioSettings: TextView = root.findViewById(R.id.audioSettings)
    private val permissionState: View = root.findViewById(R.id.permissionState)
    private val grantAccess: TextView = root.findViewById(R.id.grantAccess)
    private val noSessionState: View = root.findViewById(R.id.noSessionState)
    private val refreshSessions: TextView = root.findViewById(R.id.refreshSessions)
    private val sessionRow: LinearLayout = root.findViewById(R.id.sessionRow)

    private var durationMs = 0L
    private var userSeeking = false
    private var state: MediaUiState = MediaUiState()

    init {
        playPause.setOnClickListener { host.mediaPlayPause() }
        previous.setOnClickListener { host.mediaPrevious() }
        next.setOnClickListener { host.mediaNext() }
        accessChip.setOnClickListener {
            if (!state.permissionGranted) host.requestNotificationAccess()
        }
        grantAccess.setOnClickListener { host.requestNotificationAccess() }
        refreshSessions.setOnClickListener { host.refreshMediaSessions() }
        audioSettings.setOnClickListener {
            host.startActivitySafely(Intent(Settings.ACTION_SOUND_SETTINGS))
        }
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser && durationMs > 0L) {
                    position.text = formatDuration(durationMs * progress / 1000L)
                }
            }

            override fun onStartTrackingTouch(bar: SeekBar?) {
                userSeeking = true
            }

            override fun onStopTrackingTouch(bar: SeekBar?) {
                userSeeking = false
                if (durationMs > 0L) {
                    host.mediaSeek(durationMs * (bar?.progress ?: 0) / 1000L)
                }
            }
        })
    }

    override fun applyPalette(palette: VoltPalette) {
        root.setRoundedBackground(palette.surface, 18f, palette.divider, 1f)
        accessChip.setTextColor(palette.textSecondary)
        appLabel.setTextColor(palette.cyan)
        title.setTextColor(palette.text)
        artist.setTextColor(palette.textSecondary)
        album.setTextColor(palette.textSecondary)
        position.setTextColor(palette.textSecondary)
        duration.setTextColor(palette.textSecondary)
        artworkPlaceholder.setColorFilter(palette.textSecondary)
        seekBar.progressTintList = ColorStateList.valueOf(palette.accent)
        seekBar.thumbTintList = ColorStateList.valueOf(palette.accent)
        seekBar.progressBackgroundTintList = ColorStateList.valueOf(palette.divider)
        listOf(previous, playPause, next).forEach { it.setColorFilter(palette.text) }
        playPause.setColorFilter(palette.accent)
        audioSettings.setTextColor(palette.text)
        audioSettings.setPressableBackground(
            fill = palette.accentSoft, radiusDp = 12f,
            ripple = palette.accentAlpha(50)
        )
        grantAccess.setTextColor(palette.text)
        grantAccess.setPressableBackground(
            fill = palette.accentSoft, radiusDp = 12f,
            ripple = palette.accentAlpha(50),
            strokeColor = palette.accentAlpha(90), strokeWidthDp = 1f
        )
        refreshSessions.setTextColor(palette.text)
        refreshSessions.setPressableBackground(
            fill = palette.accentSoft, radiusDp = 12f,
            ripple = palette.accentAlpha(50)
        )
        super.applyPalette(palette)
        renderSessions()
    }

    override fun onSettings(settings: AppSettings) = Unit

    override fun onMedia(value: MediaUiState) {
        state = value
        val hasAccess = value.permissionGranted
        accessChip.text = if (hasAccess) "ACCESS GRANTED" else "GRANT ACCESS"
        accessChip.setTextColor(
            if (hasAccess) host.currentPalette().success else host.currentPalette().warning
        )
        val showBody = hasAccess && value.hasSession
        body.visibility = if (showBody) View.VISIBLE else View.GONE
        permissionState.visibility = if (!hasAccess) View.VISIBLE else View.GONE
        noSessionState.visibility = if (hasAccess && !value.hasSession) View.VISIBLE else View.GONE
        accessChip.visibility = if (hasAccess) View.VISIBLE else View.GONE
        if (showBody) {
            appLabel.text = value.appLabel.uppercase()
            title.text = value.title
            artist.text = value.artist
            album.text = value.album
            durationMs = value.durationMs
            if (!userSeeking) {
                seekBar.progress = (value.progressFraction * 1000f).toInt()
                position.text = formatDuration(value.positionMs)
            }
            duration.text = if (value.durationMs > 0L) formatDuration(value.durationMs) else "--:--"
            seekBar.isEnabled = value.canSeek
            playPause.setImageResource(if (value.playing) R.drawable.ic_pause else R.drawable.ic_play)
            playPause.contentDescription = host.getString(
                if (value.playing) R.string.cd_pause else R.string.cd_play
            )
            previous.isEnabled = value.canSkipPrevious
            previous.alpha = if (value.canSkipPrevious) 1f else 0.35f
            next.isEnabled = value.canSkipNext
            next.alpha = if (value.canSkipNext) 1f else 0.35f
            val art = value.artwork
            if (art != null) {
                artwork.setImageBitmap(art)
                artwork.visibility = View.VISIBLE
                artworkPlaceholder.visibility = View.GONE
            } else {
                artwork.setImageDrawable(null)
                artwork.visibility = View.GONE
                artworkPlaceholder.visibility = View.VISIBLE
            }
        } else {
            durationMs = 0L
            artwork.setImageDrawable(null)
        }
        renderSessions()
    }

    private fun renderSessions() {
        sessionRow.removeAllViews()
        val palette = host.currentPalette()
        sessionRow.visibility = if (state.sessions.size > 1) View.VISIBLE else View.GONE
        state.sessions.forEach { session ->
            val chip = TextView(host).apply {
                text = session.label
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                setPadding(host.dpInt(12f), 0, host.dpInt(12f), 0)
                gravity = android.view.Gravity.CENTER
                setTextColor(if (session.isActive) palette.accent else palette.textSecondary)
                setPressableBackground(
                    fill = if (session.isActive) palette.accentSoft else 0x00000000,
                    radiusDp = 14f,
                    ripple = palette.accentAlpha(40)
                )
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, host.dpInt(32f)
                ).apply { marginEnd = host.dpInt(6f) }
                setOnClickListener {
                    container.mediaRepository.selectSession(session.packageName)
                    host.refreshMediaSessions()
                }
            }
            sessionRow.addView(chip)
        }
        if (state.sessions.size <= 1) {
            sessionRow.visibility = View.GONE
        }
    }

    private fun VoltPalette.accentAlpha(alpha: Int): Int =
        (accent and 0x00FFFFFF) or (alpha shl 24)
}
