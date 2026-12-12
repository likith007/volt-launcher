package com.volt.launcher.ui.screens

import android.graphics.Bitmap
import android.util.TypedValue
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.volt.launcher.R
import com.volt.launcher.applications.InstalledApp
import com.volt.launcher.core.common.dpInt
import com.volt.launcher.core.common.setPressableBackground
import com.volt.launcher.core.common.setRoundedBackground
import com.volt.launcher.core.config.AppSettings
import com.volt.launcher.core.config.DrivingMode
import com.volt.launcher.core.config.WidgetId
import com.volt.launcher.core.navigation.Destination
import com.volt.launcher.data.AppContainer
import com.volt.launcher.design.theme.VoltPalette
import com.volt.launcher.media.MediaUiState
import com.volt.launcher.ui.Screen
import com.volt.launcher.widgets.MediaCardView
import java.util.Calendar
import java.util.Locale

class DashboardScreen(
    host: com.volt.launcher.MainActivity,
    container: AppContainer
) : Screen(host, container, R.layout.screen_dashboard) {

    private val greeting: TextView = root.findViewById(R.id.greeting)
    private val subGreeting: TextView = root.findViewById(R.id.subGreeting)
    private val modeChip: TextView = root.findViewById(R.id.modeChip)
    private val mediaCard: MediaCardView = root.findViewById(R.id.mediaCard)
    private val bottomRow: View = root.findViewById(R.id.bottomRow)
    private val navCard: View = root.findViewById(R.id.navCard)
    private val navIcon: ImageView = root.findViewById(R.id.navIcon)
    private val navAppName: TextView = root.findViewById(R.id.navAppName)
    private val navHint: TextView = root.findViewById(R.id.navHint)
    private val navAction: TextView = root.findViewById(R.id.navAction)
    private val quickCard: View = root.findViewById(R.id.quickCard)
    private val focusAction: View = root.findViewById(R.id.focusAction)
    private val focusLabel: TextView = root.findViewById(R.id.focusLabel)
    private val voiceAction: View = root.findViewById(R.id.voiceAction)
    private val screensaverAction: View = root.findViewById(R.id.screensaverAction)

    private var apps: List<InstalledApp> = emptyList()
    private var settings: AppSettings = AppSettings()

    init {
        mediaCard.onPlayPause = { host.mediaPlayPause() }
        mediaCard.onNext = { host.mediaNext() }
        mediaCard.onPrevious = { host.mediaPrevious() }
        mediaCard.onSeek = { host.mediaSeek(it) }
        mediaCard.onOpenMedia = { host.open(Destination.MEDIA) }
        mediaCard.onRequestAccess = { host.requestNotificationAccess() }

        navCard.setOnClickListener { host.open(Destination.NAVIGATE) }
        navAction.setOnClickListener { openNavigation() }
        modeChip.setOnClickListener { host.open(Destination.VEHICLE) }
        focusAction.setOnClickListener { host.toggleFocus() }
        voiceAction.setOnClickListener { host.startVoiceCommand() }
        screensaverAction.setOnClickListener { host.startScreensaver() }
        greeting.text = greetingForHour()
    }

    override fun applyPalette(palette: VoltPalette) {
        greeting.setTextColor(palette.text)
        subGreeting.setTextColor(palette.textSecondary)
        mediaCard.applyPalette(palette)
        navCard.setRoundedBackground(palette.surface, 18f, palette.divider, 1f)
        quickCard.setRoundedBackground(palette.surface, 18f, palette.divider, 1f)
        navAppName.setTextColor(palette.text)
        navHint.setTextColor(palette.textSecondary)
        navIcon.setColorFilter(palette.cyan)
        navAction.setTextColor(palette.text)
        navAction.setPressableBackground(
            fill = palette.accentSoft, radiusDp = 12f,
            ripple = palette.accentAlpha(60),
            strokeColor = palette.accentAlpha(90), strokeWidthDp = 1f
        )
        modeChip.setTextColor(palette.cyan)
        modeChip.setPressableBackground(
            fill = palette.accentSoft, radiusDp = 16f,
            ripple = palette.accentAlpha(50)
        )
        focusLabel.setTextColor(
            if (settings.focusEnabled) palette.success else palette.text
        )
        listOf(focusAction, voiceAction, screensaverAction).forEachIndexed { index, view ->
            view.setPressableBackground(
                fill = 0x00000000, radiusDp = 14f,
                ripple = palette.accentAlpha(40)
            )
            val icon = (view as? LinearLayout)?.getChildAt(0) as? ImageView
            icon?.setColorFilter(
                when {
                    index == 0 && settings.focusEnabled -> palette.success
                    index == 0 -> palette.text
                    else -> palette.cyan
                }
            )
        }
        super.applyPalette(palette)
    }

    override fun onSettings(value: AppSettings) {
        settings = value
        subGreeting.text = "${themeLabel()}  ·  ${value.drivingMode.label}"
        modeChip.text = value.drivingMode.label.uppercase(Locale.US)
        focusLabel.text = if (value.focusEnabled) "Focus on" else "Focus"
        mediaCard.visibility = visible(value, WidgetId.MEDIA)
        val passenger = value.drivingMode == DrivingMode.PASSENGER
        val navVisible = !passenger && value.isWidgetVisible(WidgetId.NAVIGATION)
        val quickVisible = !passenger && value.isWidgetVisible(WidgetId.QUICK_ACTIONS)
        navCard.visibility = if (navVisible) View.VISIBLE else View.GONE
        quickCard.visibility = if (quickVisible) View.VISIBLE else View.GONE
        bottomRow.visibility = if (navVisible || quickVisible) View.VISIBLE else View.GONE
        reorderBottomRow(value)
        updateNavTarget()
        applyPalette(host.currentPalette())
    }

    override fun onMedia(state: MediaUiState) {
        mediaCard.bind(state)
        mediaCard.applyPalette(host.currentPalette())
    }

    override fun onApps(value: List<InstalledApp>) {
        apps = value
        updateNavTarget()
    }

    private fun visible(settings: AppSettings, id: String): Int =
        if (settings.isWidgetVisible(id)) View.VISIBLE else View.GONE

    private var navBeforeQuick: Boolean? = null

    /** Honours the widget order for the two dashboard cards without drag-and-drop. */
    private fun reorderBottomRow(settings: AppSettings) {
        val navIndex = settings.widgetOrder.indexOf(WidgetId.NAVIGATION)
        val quickIndex = settings.widgetOrder.indexOf(WidgetId.QUICK_ACTIONS)
        val navFirst = navIndex <= quickIndex
        if (navBeforeQuick == navFirst) return
        navBeforeQuick = navFirst
        val navParams = (navCard.layoutParams as? LinearLayout.LayoutParams)
            ?: LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f)
        val quickParams = (quickCard.layoutParams as? LinearLayout.LayoutParams)
            ?: LinearLayout.LayoutParams(
                host.dpInt(212f), LinearLayout.LayoutParams.MATCH_PARENT
            ).apply { marginStart = host.dpInt(10f) }
        val row = bottomRow as LinearLayout
        row.removeView(navCard)
        row.removeView(quickCard)
        if (navFirst) {
            navParams.marginStart = 0
            navParams.marginEnd = 0
            quickParams.marginStart = host.dpInt(10f)
            quickParams.marginEnd = 0
            row.addView(navCard, navParams)
            row.addView(quickCard, quickParams)
        } else {
            quickParams.marginStart = 0
            quickParams.marginEnd = host.dpInt(10f)
            navParams.marginStart = 0
            navParams.marginEnd = 0
            row.addView(quickCard, quickParams)
            row.addView(navCard, navParams)
        }
    }

    private fun updateNavTarget() {
        val packageName = settings.preferredNav
        val app = apps.firstOrNull { it.packageName == packageName }
        if (app == null) {
            navAppName.text = "Choose a map app"
            navHint.text = "Handoff to an installed navigation app"
            navIcon.setImageResource(R.drawable.ic_navigate)
            navIcon.setColorFilter(host.currentPalette().cyan)
            navAction.text = "Choose"
            navAction.alpha = 0.7f
        } else {
            navAppName.text = app.label
            navHint.text = "Preferred app · tap Navigate to hand off"
            val bitmap: Bitmap? = container.applicationsRepository.icon(app.packageName)
            if (bitmap != null) {
                navIcon.setImageBitmap(bitmap)
                navIcon.clearColorFilter()
            } else {
                navIcon.setImageResource(R.drawable.ic_navigate)
                navIcon.setColorFilter(host.currentPalette().cyan)
            }
            navAction.text = "Navigate"
            navAction.alpha = 1f
        }
    }

    private fun openNavigation() {
        val home = settings.homeDestination.trim()
        host.open(Destination.NAVIGATE)
        if (home.isNotBlank()) {
            // Real geo: handoff to the preferred map app, reusing the Navigation screen.
            (host.currentScreenForTest() as? NavigationScreen)?.navigateTo(home, autoStart = true)
        }
    }

    private fun themeLabel(): String = settings.themeId.label

    private fun greetingForHour(): String = when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Good night"
    }

    private fun VoltPalette.accentAlpha(alpha: Int): Int =
        (accent and 0x00FFFFFF) or (alpha shl 24)
}
