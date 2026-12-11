package com.volt.launcher.widgets

import android.content.Context
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import com.volt.launcher.R
import com.volt.launcher.core.common.dpInt
import com.volt.launcher.design.components.iconButton
import com.volt.launcher.design.theme.VoltPalette
import com.volt.launcher.media.MediaUiState

/** Bottom mini-bar: persistent media transport plus quick cockpit actions. */
class MiniBarView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val homeButton: ImageButton = context.iconButton(R.drawable.ic_home, "Dashboard", 40f)
    private val label = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.MARQUEE
        marqueeRepeatLimit = -1
        isSingleLine = true
        isSelected = true
        gravity = Gravity.CENTER_VERTICAL
        setPadding(context.dpInt(10f), 0, context.dpInt(10f), 0)
    }
    private val previousButton: ImageButton = context.iconButton(R.drawable.ic_previous, "Previous track", 38f)
    private val playPauseButton: ImageButton = context.iconButton(R.drawable.ic_play, "Play", 42f)
    private val nextButton: ImageButton = context.iconButton(R.drawable.ic_next, "Next track", 38f)
    private val focusButton: ImageButton = context.iconButton(R.drawable.ic_eye, "Focus mode", 38f)
    private val screensaverButton: ImageButton = context.iconButton(R.drawable.ic_moon, "Screensaver", 38f)
    private val settingsButton: ImageButton = context.iconButton(R.drawable.ic_settings, "Settings", 38f)

    var onHome: (() -> Unit)? = null
    var onPrevious: (() -> Unit)? = null
    var onPlayPause: (() -> Unit)? = null
    var onNext: (() -> Unit)? = null
    var onFocus: (() -> Unit)? = null
    var onScreensaver: (() -> Unit)? = null
    var onSettings: (() -> Unit)? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(context.dpInt(6f), 0, context.dpInt(6f), 0)
        addView(homeButton)
        addView(label, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        addView(previousButton)
        addView(playPauseButton)
        addView(nextButton)
        addView(focusButton)
        addView(screensaverButton)
        addView(settingsButton)

        homeButton.setOnClickListener { onHome?.invoke() }
        previousButton.setOnClickListener { onPrevious?.invoke() }
        playPauseButton.setOnClickListener { onPlayPause?.invoke() }
        nextButton.setOnClickListener { onNext?.invoke() }
        focusButton.setOnClickListener { onFocus?.invoke() }
        screensaverButton.setOnClickListener { onScreensaver?.invoke() }
        settingsButton.setOnClickListener { onSettings?.invoke() }
    }

    fun applyPalette(palette: VoltPalette) {
        setBackgroundColor(palette.surface)
        label.setTextColor(palette.textSecondary)
        listOf(
            homeButton, previousButton, playPauseButton,
            nextButton, focusButton, screensaverButton, settingsButton
        ).forEach { it.setColorFilter(palette.textSecondary) }
        playPauseButton.setColorFilter(palette.accent)
    }

    fun bind(state: MediaUiState, contextLabel: String) {
        if (state.permissionGranted && state.hasSession) {
            label.text = if (state.artist.isBlank()) state.title
            else "${state.title}  ·  ${state.artist}"
            playPauseButton.setImageResource(
                if (state.playing) R.drawable.ic_pause else R.drawable.ic_play
            )
            previousButton.isEnabled = state.canSkipPrevious
            previousButton.alpha = if (state.canSkipPrevious) 1f else 0.35f
            nextButton.isEnabled = state.canSkipNext
            nextButton.alpha = if (state.canSkipNext) 1f else 0.35f
        } else {
            label.text = contextLabel
            playPauseButton.setImageResource(R.drawable.ic_play)
            previousButton.isEnabled = false
            previousButton.alpha = 0.35f
            nextButton.isEnabled = false
            nextButton.alpha = 0.35f
        }
    }
}
