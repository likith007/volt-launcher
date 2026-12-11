package com.volt.launcher.widgets

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import com.volt.launcher.R
import com.volt.launcher.core.common.dp
import com.volt.launcher.design.components.ClockView
import com.volt.launcher.design.theme.VoltPalette
import com.volt.launcher.media.MediaUiState
import kotlin.random.Random

/**
 * Safe in-app screensaver. It is a normal view, so the reverse camera, calls and
 * projection keep their system priority. A slow drift avoids OLED/image retention.
 */
class ScreensaverView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private val shiftContainer: View
    private val clock: ClockView
    private val media: TextView
    private val handler = Handler(Looper.getMainLooper())
    private var reduceMotion = false

    var onDismiss: (() -> Unit)? = null

    private val drift = object : Runnable {
        override fun run() {
            if (!reduceMotion && isAttachedToWindow) {
                val maxX = context.dp(26f)
                val maxY = context.dp(14f)
                shiftContainer.animate()
                    .translationX(Random.nextFloat() * 2f * maxX - maxX)
                    .translationY(Random.nextFloat() * 2f * maxY - maxY)
                    .setDuration(12_000L)
                    .start()
            }
            handler.postDelayed(this, 22_000L)
        }
    }

    init {
        LayoutInflater.from(context).inflate(R.layout.view_screensaver, this, true)
        shiftContainer = findViewById(R.id.shiftContainer)
        clock = findViewById(R.id.screensaverClock)
        media = findViewById(R.id.screensaverMedia)
        setOnClickListener { onDismiss?.invoke() }
    }

    fun applyPalette(palette: VoltPalette) {
        setBackgroundColor(0xFF000000.toInt())
        clock.timeColor = palette.text
        clock.dateColor = palette.textSecondary
        clock.accentColor = palette.accent
        media.setTextColor(palette.textSecondary)
    }

    fun bind(state: MediaUiState) {
        media.text = if (state.permissionGranted && state.hasSession) {
            if (state.artist.isBlank()) state.title else "${state.title}  ·  ${state.artist}"
        } else {
            ""
        }
    }

    fun setReduceMotion(value: Boolean) {
        reduceMotion = value
        if (value) {
            shiftContainer.animate().cancel()
            shiftContainer.translationX = 0f
            shiftContainer.translationY = 0f
        }
    }

    fun start() {
        handler.removeCallbacks(drift)
        shiftContainer.translationX = 0f
        shiftContainer.translationY = 0f
        handler.postDelayed(drift, 8_000L)
    }

    fun stop() {
        handler.removeCallbacks(drift)
        shiftContainer.animate().cancel()
        shiftContainer.translationX = 0f
        shiftContainer.translationY = 0f
    }
}
