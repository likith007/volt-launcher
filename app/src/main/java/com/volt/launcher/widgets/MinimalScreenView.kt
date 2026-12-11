package com.volt.launcher.widgets

import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import com.volt.launcher.R
import com.volt.launcher.core.common.withAlpha
import com.volt.launcher.design.components.ClockView
import com.volt.launcher.design.theme.VoltPalette
import com.volt.launcher.media.MediaUiState

/** Minimal driving mode: clock, current track and a way back. */
class MinimalScreenView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val clock: ClockView
    private val media: TextView
    private val artist: TextView
    private val previous: ImageButton
    private val playPause: ImageButton
    private val next: ImageButton
    private val exit: TextView

    var onPrevious: (() -> Unit)? = null
    var onPlayPause: (() -> Unit)? = null
    var onNext: (() -> Unit)? = null
    var onExit: (() -> Unit)? = null

    init {
        LayoutInflater.from(context).inflate(R.layout.view_minimal, this, true)
        clock = findViewById(R.id.minimalClock)
        media = findViewById(R.id.minimalMedia)
        artist = findViewById(R.id.minimalArtist)
        previous = findViewById(R.id.minimalPrevious)
        playPause = findViewById(R.id.minimalPlayPause)
        next = findViewById(R.id.minimalNext)
        exit = findViewById(R.id.exitMinimal)
        previous.setOnClickListener { onPrevious?.invoke() }
        playPause.setOnClickListener { onPlayPause?.invoke() }
        next.setOnClickListener { onNext?.invoke() }
        exit.setOnClickListener { onExit?.invoke() }
        playPause.setImageResource(R.drawable.ic_play)
    }

    fun applyPalette(palette: VoltPalette) {
        setBackgroundColor(palette.background)
        clock.timeColor = palette.text
        clock.dateColor = palette.textSecondary
        clock.accentColor = palette.accent
        media.setTextColor(palette.text)
        artist.setTextColor(palette.textSecondary)
        listOf(previous, playPause, next).forEach { it.setColorFilter(palette.text) }
        playPause.setColorFilter(palette.accent)
        exit.setTextColor(palette.text)
        exit.background = com.volt.launcher.core.common.roundedBackground(
            fill = palette.accentSoft,
            radiusPx = context.resources.displayMetrics.density * 16f,
            strokeColor = palette.accent.withAlpha(120),
            strokeWidthPx = (context.resources.displayMetrics.density * 1f).toInt()
        )
    }

    fun bind(state: MediaUiState) {
        if (state.permissionGranted && state.hasSession) {
            media.text = state.title
            artist.text = state.artist.ifBlank { state.album }
            playPause.setImageResource(
                if (state.playing) R.drawable.ic_pause else R.drawable.ic_play
            )
            previous.isEnabled = state.canSkipPrevious
            next.isEnabled = state.canSkipNext
            previous.alpha = if (state.canSkipPrevious) 1f else 0.35f
            next.alpha = if (state.canSkipNext) 1f else 0.35f
        } else {
            media.text = "No active media"
            artist.text = if (state.permissionGranted) {
                "Start playback in a media app"
            } else {
                "Notification access is required for media"
            }
            playPause.setImageResource(R.drawable.ic_play)
            previous.isEnabled = false
            next.isEnabled = false
            previous.alpha = 0.35f
            next.alpha = 0.35f
        }
    }
}
