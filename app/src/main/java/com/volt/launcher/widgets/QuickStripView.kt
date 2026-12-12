package com.volt.launcher.widgets

import android.content.Context
import android.text.TextUtils
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.Space
import android.widget.TextView
import com.volt.launcher.R
import com.volt.launcher.connectivity.ConnectivityState
import com.volt.launcher.core.common.dpInt
import com.volt.launcher.core.common.setPressableBackground
import com.volt.launcher.core.config.AppSettings
import com.volt.launcher.design.components.ClockView
import com.volt.launcher.design.components.iconButton
import com.volt.launcher.design.components.pill
import com.volt.launcher.design.theme.VoltPalette
import com.volt.launcher.vehicle.GpsState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Top status strip: real clock, date, genuine connectivity summary, driving mode
 * chip, focus control, screensaver, brightness and settings shortcuts.
 */
class QuickStripView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val clock = ClockView(context).apply {
        compact = true
        showDate = false
    }
    private val dateText = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
        maxLines = 1
    }
    private val statusText = TextView(context).apply {
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
        maxLines = 1
        maxWidth = context.dpInt(330f)
        ellipsize = TextUtils.TruncateAt.END
        letterSpacing = 0.02f
    }
    private val accessChip = context.pill("MEDIA ACCESS", 0xFFFFFFFF.toInt(), 0x00000000, 0x33FFFFFF)
    private val focusChip = context.pill("FOCUS", 0xFFFFFFFF.toInt(), 0x00000000, 0x33FFFFFF)
    private val modeChip = context.pill("PARK", 0xFFFFFFFF.toInt(), 0x00000000, 0x33FFFFFF)
    private val screensaverButton = context.iconButton(R.drawable.ic_moon, "Start screensaver")
    private val brightnessButton = context.iconButton(R.drawable.ic_brightness, "Display brightness")
    private val settingsButton = context.iconButton(R.drawable.ic_settings, "Open settings")

    private var palette: VoltPalette? = null

    var onOpenSettings: (() -> Unit)? = null
    var onStartScreensaver: (() -> Unit)? = null
    var onOpenBrightness: (() -> Unit)? = null
    var onToggleFocus: (() -> Unit)? = null
    var onOpenMode: (() -> Unit)? = null
    var onNotificationAccess: (() -> Unit)? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(context.dpInt(16f), 0, context.dpInt(8f), 0)
        addView(
            clock,
            LayoutParams(context.dpInt(62f), LayoutParams.MATCH_PARENT)
        )
        addView(
            dateText,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                marginStart = context.dpInt(2f)
                marginEnd = context.dpInt(14f)
            }
        )
        addView(Space(context), LayoutParams(0, 1, 1f))
        addView(
            statusText,
            LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
                marginEnd = context.dpInt(12f)
            }
        )
        addView(accessChip, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            marginEnd = context.dpInt(6f)
        })
        addView(focusChip, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            marginEnd = context.dpInt(6f)
        })
        addView(modeChip, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply {
            marginEnd = context.dpInt(4f)
        })
        addView(screensaverButton)
        addView(brightnessButton)
        addView(settingsButton)

        settingsButton.setOnClickListener { onOpenSettings?.invoke() }
        screensaverButton.setOnClickListener { onStartScreensaver?.invoke() }
        brightnessButton.setOnClickListener { onOpenBrightness?.invoke() }
        focusChip.setOnClickListener { onToggleFocus?.invoke() }
        modeChip.setOnClickListener { onOpenMode?.invoke() }
        accessChip.setOnClickListener { onNotificationAccess?.invoke() }
    }

    fun applyPalette(value: VoltPalette) {
        palette = value
        dateText.setTextColor(value.textSecondary)
        statusText.setTextColor(value.textSecondary)
        clock.timeColor = value.text
        clock.dateColor = value.textSecondary
        clock.accentColor = value.accent
        listOf(screensaverButton, brightnessButton, settingsButton).forEach {
            it.setColorFilter(value.textSecondary)
        }
        focusChip.setTextColor(value.accent)
        focusChip.setPressableBackground(
            fill = value.accentSoft, radiusDp = 14f,
            ripple = value.accent.withAlphaLocal(40)
        )
        modeChip.setTextColor(value.cyan)
        modeChip.setPressableBackground(
            fill = value.accentSoft, radiusDp = 14f,
            ripple = value.accent.withAlphaLocal(40)
        )
        accessChip.setTextColor(value.warning)
        accessChip.setPressableBackground(
            fill = value.warning.withAlphaLocal(28), radiusDp = 14f,
            ripple = value.warning.withAlphaLocal(50)
        )
    }

    fun bind(
        settings: AppSettings,
        connectivity: ConnectivityState,
        gps: GpsState,
        notificationAccess: Boolean
    ) {
        val value = palette ?: return
        dateText.text = SimpleDateFormat("EEE d MMM", Locale.getDefault()).format(Date())
        val gpsLabel = when {
            !gps.permissionGranted -> "GPS permission"
            !gps.providerEnabled -> "GPS off"
            gps.fixStale -> "GPS stale"
            gps.hasFix -> "GPS fix"
            else -> "GPS searching"
        }
        val segments = mutableListOf(connectivity.transportLabel, gpsLabel)
        connectivity.bluetoothAudioDevice?.let { segments.add("BT audio") }
        statusText.text = segments.joinToString("   ·   ")
        statusText.setTextColor(
            if ((gps.hasFix && !gps.fixStale) || connectivity.networkConnected) {
                value.textSecondary
            } else {
                value.warning
            }
        )
        focusChip.text = if (settings.focusEnabled) "FOCUS ON" else "FOCUS"
        focusChip.setTextColor(if (settings.focusEnabled) value.success else value.accent)
        modeChip.text = settings.drivingMode.label.uppercase(Locale.US)
        accessChip.visibility = if (notificationAccess) GONE else VISIBLE
    }

    private fun Int.withAlphaLocal(alpha: Int): Int = (this and 0x00FFFFFF) or (alpha shl 24)
}
