package com.volt.launcher.widgets

import android.content.Context
import android.content.res.ColorStateList
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import com.volt.launcher.R
import com.volt.launcher.core.common.formatDuration
import com.volt.launcher.core.common.setRoundedBackground
import com.volt.launcher.design.theme.VoltPalette
import com.volt.launcher.media.MediaUiState

/**
 * Dashboard media card. It binds only to a real MediaSession; when no session
 * exists it explains what is required instead of showing placeholder metadata.
 */
class MediaCardView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val content: View
    private val emptyState: View
    private val emptyTitle: TextView
    private val emptyMessage: TextView
    private val emptyAction: TextView
    private val appLabel: TextView
    private val playbackStatus: TextView
    private val titleView: TextView
    private val artistView: TextView
    private val seekBar: SeekBar
    private val positionView: TextView
    private val durationView: TextView
    private val previous: ImageButton
    private val playPause: ImageButton
    private val next: ImageButton
    private val artwork: ImageView
    private val artworkPlaceholder: ImageView

    private var durationMs: Long = 0L
    private var userSeeking = false
    private var permissionGranted = false

    var onPlayPause: (() -> Unit)? = null
    var onNext: (() -> Unit)? = null
    var onPrevious: (() -> Unit)? = null
    var onSeek: ((Long) -> Unit)? = null
    var onOpenMedia: (() -> Unit)? = null
    var onRequestAccess: (() -> Unit)? = null

    init {
        LayoutInflater.from(context).inflate(R.layout.view_media_card, this, true)
        content = findViewById(R.id.content)
        emptyState = findViewById(R.id.emptyState)
        emptyTitle = findViewById(R.id.emptyTitle)
        emptyMessage = findViewById(R.id.emptyMessage)
        emptyAction = findViewById(R.id.emptyAction)
        appLabel = findViewById(R.id.appLabel)
        playbackStatus = findViewById(R.id.playbackStatus)
        titleView = findViewById(R.id.title)
        artistView = findViewById(R.id.artist)
        seekBar = findViewById(R.id.seekBar)
        positionView = findViewById(R.id.position)
        durationView = findViewById(R.id.duration)
        previous = findViewById(R.id.previous)
        playPause = findViewById(R.id.playPause)
        next = findViewById(R.id.next)
        artwork = findViewById(R.id.artwork)
        artworkPlaceholder = findViewById(R.id.artworkPlaceholder)

        playPause.setOnClickListener { onPlayPause?.invoke() }
        next.setOnClickListener { onNext?.invoke() }
        previous.setOnClickListener { onPrevious?.invoke() }
        emptyAction.setOnClickListener {
            if (permissionGranted) onOpenMedia?.invoke() else onRequestAccess?.invoke()
        }
        seekBar.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar?, progress: Int, fromUser: Boolean) {
                if (fromUser && durationMs > 0L) {
                    positionView.text = formatDuration(durationMs * progress / 1000L)
                }
            }

            override fun onStartTrackingTouch(bar: SeekBar?) {
                userSeeking = true
            }

            override fun onStopTrackingTouch(bar: SeekBar?) {
                userSeeking = false
                val target = durationMs * (bar?.progress ?: 0) / 1000L
                if (durationMs > 0L) onSeek?.invoke(target)
            }
        })
    }

    fun applyPalette(palette: VoltPalette) {
        setRoundedBackground(
            fill = palette.surface,
            radiusDp = 18f,
            strokeColor = palette.divider,
            strokeWidthDp = 1f
        )
        appLabel.setTextColor(palette.cyan)
        playbackStatus.setTextColor(palette.textSecondary)
        titleView.setTextColor(palette.text)
        artistView.setTextColor(palette.textSecondary)
        positionView.setTextColor(palette.textSecondary)
        durationView.setTextColor(palette.textSecondary)
        emptyTitle.setTextColor(palette.text)
        emptyMessage.setTextColor(palette.textSecondary)
        emptyAction.setTextColor(palette.text)
        emptyAction.setRoundedBackground(
            fill = palette.accentSoft, radiusDp = 12f,
            strokeColor = palette.accent.withAlphaLocal(90), strokeWidthDp = 1f
        )
        artworkPlaceholder.setColorFilter(palette.textSecondary)
        seekBar.progressTintList = ColorStateList.valueOf(palette.accent)
        seekBar.thumbTintList = ColorStateList.valueOf(palette.accent)
        seekBar.progressBackgroundTintList = ColorStateList.valueOf(palette.divider)
        playPause.setColorFilter(palette.text)
        previous.setColorFilter(palette.text)
        next.setColorFilter(palette.text)
    }

    fun bind(state: MediaUiState) {
        permissionGranted = state.permissionGranted
        if (state.permissionGranted && state.hasSession) {
            content.visibility = View.VISIBLE
            emptyState.visibility = View.GONE
            appLabel.text = state.appLabel.uppercase()
            playbackStatus.text = when {
                state.buffering -> "BUFFERING"
                state.playing -> "PLAYING"
                else -> "PAUSED"
            }
            titleView.text = state.title
            artistView.text = state.artist.ifBlank { state.album }
            durationMs = state.durationMs
            if (!userSeeking) {
                seekBar.progress = (state.progressFraction * 1000f).toInt()
                positionView.text = formatDuration(state.positionMs)
            }
            seekBar.isEnabled = state.canSeek
            durationView.text = if (state.durationMs > 0L) formatDuration(state.durationMs) else "--:--"
            playPause.setImageResource(if (state.playing) R.drawable.ic_pause else R.drawable.ic_play)
            playPause.contentDescription = context.getString(
                if (state.playing) R.string.cd_pause else R.string.cd_play
            )
            previous.isEnabled = state.canSkipPrevious
            previous.alpha = if (state.canSkipPrevious) 1f else 0.35f
            next.isEnabled = state.canSkipNext
            next.alpha = if (state.canSkipNext) 1f else 0.35f
            val art = state.artwork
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
            content.visibility = View.GONE
            emptyState.visibility = View.VISIBLE
            if (state.permissionGranted) {
                emptyTitle.text = "No active media session"
                emptyMessage.text =
                    "Play something in any app that publishes a media session to see it here."
                emptyAction.text = "Open media centre"
            } else {
                emptyTitle.text = "Media needs notification access"
                emptyMessage.text =
                    "VOLT reads playback metadata only. It never stores your notifications."
                emptyAction.text = "Grant access"
            }
            durationMs = 0L
        }
    }

    private fun Int.withAlphaLocal(alpha: Int): Int = (this and 0x00FFFFFF) or (alpha shl 24)
}
