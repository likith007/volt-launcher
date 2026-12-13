package com.volt.launcher.ui.screens

import android.app.AlertDialog
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import com.volt.launcher.BuildConfig
import com.volt.launcher.R
import com.volt.launcher.core.common.dpInt
import com.volt.launcher.core.common.setPressableBackground
import com.volt.launcher.core.common.withAlpha
import com.volt.launcher.core.config.AppSettings
import com.volt.launcher.core.config.AppSort
import com.volt.launcher.core.config.AppearanceMode
import com.volt.launcher.core.config.DashboardLayoutPolicy
import com.volt.launcher.core.config.DrivingMode
import com.volt.launcher.core.config.ThemeId
import com.volt.launcher.core.config.WidgetId
import com.volt.launcher.core.diagnostics.CrashLogger
import com.volt.launcher.data.AppContainer
import com.volt.launcher.design.components.iconButton
import com.volt.launcher.design.theme.ColorContrast
import com.volt.launcher.design.theme.VoltPalette
import com.volt.launcher.ui.Screen
import kotlinx.coroutines.launch
import java.util.Locale

class SettingsScreen(
    host: com.volt.launcher.MainActivity,
    container: AppContainer
) : Screen(host, container, R.layout.screen_settings) {

    private val versionLabel: TextView = root.findViewById(R.id.versionLabel)
    private val settingsContainer: LinearLayout = root.findViewById(R.id.settingsContainer)

    private var settings: AppSettings = AppSettings()

    override fun applyPalette(palette: VoltPalette) {
        root.setBackgroundColor(palette.background)
        versionLabel.setTextColor(palette.textSecondary)
        super.applyPalette(palette)
    }

    override fun onSettings(value: AppSettings) {
        settings = value
        versionLabel.text = host.appVersion()
        rebuild()
    }

    override fun onResume() {
        rebuild()
    }

    private fun rebuild() {
        val palette = host.currentPalette()
        settingsContainer.removeAllViews()

        section("Appearance")
        row("Theme", "Complete palette, not an overlay", settings.themeId.label) {
            choose("Theme", ThemeId.entries.map { it.label }) { index ->
                host.updateSettings { it.copy(themeId = ThemeId.entries[index]) }
            }
        }
        row("Appearance mode", "Automatic follows the local clock", settings.appearanceMode.label) {
            choose("Appearance mode", AppearanceMode.entries.map { it.label }) { index ->
                host.updateSettings { it.copy(appearanceMode = AppearanceMode.entries[index]) }
            }
        }
        row("Driving mode", settings.drivingMode.description, settings.drivingMode.label) {
            choose(
                "Driving mode",
                DrivingMode.entries.map { "${it.label} — ${it.description}" }
            ) { index ->
                host.updateSettings { it.copy(drivingMode = DrivingMode.entries[index]) }
            }
        }
        accentRow(palette)
        action("Theme preview", "Preview the palette and run a WCAG contrast check") {
            showThemePreview()
        }
        toggleRow(
            "Focus mode",
            "Hide the information panel and reduce distractions",
            settings.focusEnabled
        ) { enabled -> host.updateSettings { it.copy(focusEnabled = enabled) } }
        toggleRow(
            "Reduce motion",
            "Disable the screensaver drift and non-essential animation",
            settings.reduceMotion
        ) { enabled -> host.updateSettings { it.copy(reduceMotion = enabled) } }

        section("Layout and controls")
        toggleRow(
            "Right-hand drive",
            "Mirror the rail and information panel",
            settings.rhd
        ) { enabled -> host.updateSettings { it.copy(rhd = enabled) } }
        toggleRow(
            "Metric units",
            "Show km/h, kilometres and °C",
            settings.metricUnits
        ) { enabled -> host.updateSettings { it.copy(metricUnits = enabled) } }
        row("Application sorting", "Used by the app drawer", settings.appSort.label) {
            choose("Application sorting", AppSort.entries.map { it.label }) { index ->
                host.updateSettings { it.copy(appSort = AppSort.entries[index]) }
            }
        }
        row(
            "Preferred navigation",
            "Handoff target for the dashboard and voice commands",
            preferredNavLabel()
        ) { choosePreferredNav() }
        row(
            "Home destination",
            "Saved locally; used by the navigation home button",
            settings.homeDestination.ifBlank { "Not set" }
        ) { editHomeDestination() }
        row(
            "Preferred media player",
            "Wins when several media sessions are active",
            preferredMediaLabel()
        ) { choosePreferredMediaPlayer() }
        action("Edit dock shortcuts", "Choose up to five applications for the dashboard dock") {
            editDockShortcuts()
        }

        section("Dashboard widgets")
        info(
            "Order",
            "Use the arrows to move a widget. Unknown or missing entries are repaired automatically."
        )
        settings.widgetOrder.forEachIndexed { index, id ->
            widgetRow(id, index)
        }

        section("Display and screensaver")
        toggleRow(
            "Screensaver",
            "Safe in-app clock; system camera and call priority is preserved",
            settings.screensaverEnabled
        ) { enabled -> host.updateSettings { it.copy(screensaverEnabled = enabled) } }
        row("Screensaver timeout", "Measured from the last interaction", timeoutLabel(settings.screensaverTimeoutSec)) {
            val labels = listOf("30 seconds", "1 minute", "2 minutes", "5 minutes", "10 minutes", "30 minutes")
            val values = listOf(30, 60, 120, 300, 600, 1800)
            choose("Screensaver timeout", labels) { index ->
                host.updateSettings { it.copy(screensaverTimeoutSec = values[index]) }
            }
        }
        action("Start screensaver now", "Tapping anywhere dismisses it") {
            host.startScreensaver()
        }
        action("Display brightness", "Opens the genuine Android display settings") {
            host.startActivitySafely(android.content.Intent(android.provider.Settings.ACTION_DISPLAY_SETTINGS))
        }

        section("Weather")
        row(
            "Weather location",
            "Open-Meteo · no API key · cached offline",
            weatherLabel()
        ) { pickWeatherLocation() }
        action("Refresh weather now", "Requires a configured location and network") {
            if (settings.weatherLat == null || settings.weatherLon == null) {
                host.toast("Set a weather location first")
            } else {
                container.weatherRepository.refresh()
                host.toast("Refreshing weather")
            }
        }
        action("Clear cached weather", "The next refresh downloads fresh data") {
            container.settingsRepository.clearWeatherCache()
            host.toast("Weather cache cleared")
        }

        section("Vehicle and diagnostics")
        row(
            "OBD-II adapter",
            "Bluetooth SPP · read-only ELM327",
            settings.obdDeviceName.ifBlank {
                settings.obdDeviceAddress.ifBlank { "Not configured" }
            }
        ) { chooseObdDevice() }
        toggleRow(
            "Automatic reconnect",
            "Retry up to twice with a bounded backoff after a dropped adapter",
            settings.obdAutoReconnect
        ) { enabled -> host.updateSettings { it.copy(obdAutoReconnect = enabled) } }
        action("Diagnostics", "Genuine capability, permission and state report") {
            host.showDiagnostics()
        }
        if (BuildConfig.DEBUG) {
            toggleRow(
                "Mock telemetry (debug)",
                "Debug builds only. Never part of a release build.",
                settings.mockTelemetry
            ) { enabled -> host.updateSettings { it.copy(mockTelemetry = enabled) } }
        }

        section("Applications")
        row(
            "Hidden applications",
            "Restore entries removed from the app drawer",
            "${settings.hiddenApps.size} hidden"
        ) { restoreHiddenApps() }
        action("Clear favourites and dock", "Keeps installed applications untouched") {
            host.confirm(
                "Clear shortcuts?",
                "This clears the dock and favourite markers only.",
                "Clear"
            ) {
                host.updateSettings { it.copy(dock = emptyList(), favorites = emptySet()) }
            }
        }
        action("Clear recent launches", "Only stored launch history is removed") {
            host.updateSettings { it.copy(recents = emptyList(), launchCounts = emptyMap()) }
            host.toast("Launch history cleared")
        }

        section("Permissions")
        row(
            "Media session access",
            "Notification-listener access for the transport controls",
            if (container.mediaRepository.hasNotificationAccess()) "Granted" else "Not granted"
        ) { host.requestNotificationAccess() }
        row(
            "Location access",
            "Used for GPS speed, heading and trip distance only",
            if (container.locationRepository.hasPermission()) "Granted" else "Not granted"
        ) {
            if (container.locationRepository.hasPermission()) {
                container.connectivityMonitor.openLocationSettings()
            } else {
                host.requestLocationPermission()
            }
        }

        section("Backup and recovery")
        action("Export settings", "Share a local JSON backup; nothing is uploaded") {
            host.exportBackup()
        }
        action("Import settings", "Restore a JSON backup created by VOLT") {
            host.importBackup()
        }
        action("Crash logs", "${CrashLogger.list(host).size} local log(s) · never uploaded") {
            AlertDialog.Builder(host, R.style.Theme_Volt_Dialog)
                .setTitle("Crash logs")
                .setItems(arrayOf("Share latest log", "Clear all logs")) { _, index ->
                    if (index == 0) host.shareCrashLogs() else host.clearCrashLogs()
                }
                .setNegativeButton(R.string.close, null)
                .show()
        }
        action("Reset VOLT", "Clears settings, theme, layout and shortcuts on this device") {
            host.resetSettings()
        }

        section("About")
        info("Version", host.appVersion())
        info("Package", host.packageName)
        info("Build", "${BuildConfig.BUILD_TYPE} · minSdk 29 · targetSdk 29")
        info("Android", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        info("ABI", Build.SUPPORTED_ABIS.joinToString(", "))
        info("Licence", "MIT · open source")
        info(
            "Data policy",
            "Settings, trip and cached weather stay on this device. " +
                "Weather uses Open-Meteo. No analytics and no uploads."
        )
        spacer()
        TextView(host).apply {
            text = "VOLT is an independent launcher. It is not affiliated with the vehicle " +
                "head-unit vendor. Unverified vendor signals remain disabled."
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 10f)
            setTextColor(palette.textSecondary)
            setLineSpacing(host.dpInt(3f).toFloat(), 1f)
            setPadding(0, host.dpInt(2f), 0, host.dpInt(12f))
        }.also { settingsContainer.addView(it) }
    }

    // ------------------------------------------------------------- rows

    private fun section(title: String) {
        val palette = host.currentPalette()
        settingsContainer.addView(TextView(host).apply {
            text = title.uppercase(Locale.US)
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 9f)
            letterSpacing = 0.16f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(palette.cyan)
            setPadding(host.dpInt(4f), host.dpInt(18f), 0, host.dpInt(6f))
        })
    }

    private fun row(
        title: String,
        subtitle: String? = null,
        value: String? = null,
        onClick: (() -> Unit)? = null
    ): LinearLayout {
        val palette = host.currentPalette()
        val row = LinearLayout(host).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = host.dpInt(54f)
            setPadding(host.dpInt(14f), host.dpInt(4f), host.dpInt(12f), host.dpInt(4f))
            if (onClick != null) {
                setPressableBackground(
                    fill = palette.surfaceSoft, radiusDp = 12f,
                    ripple = palette.accent.withAlpha(40)
                )
                setOnClickListener { onClick.invoke() }
            } else {
                setBackgroundColor(0x00000000)
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = host.dpInt(1f) }
        }
        val textColumn = LinearLayout(host).apply {
            orientation = LinearLayout.VERTICAL
        }
        textColumn.addView(TextView(host).apply {
            text = title
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
            setTextColor(palette.text)
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
        if (!subtitle.isNullOrBlank()) {
            textColumn.addView(TextView(host).apply {
                text = subtitle
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 10f)
                setTextColor(palette.textSecondary)
                setPadding(0, host.dpInt(1f), 0, 0)
                maxLines = 2
            })
        }
        row.addView(
            textColumn,
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        if (!value.isNullOrBlank()) {
            row.addView(TextView(host).apply {
                text = value
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(palette.cyan)
                gravity = Gravity.END
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
                maxWidth = host.dpInt(220f)
                setPadding(host.dpInt(10f), 0, 0, 0)
            })
        }
        settingsContainer.addView(row)
        return row
    }

    private fun toggleRow(
        title: String,
        subtitle: String,
        checked: Boolean,
        onChange: (Boolean) -> Unit
    ) {
        val palette = host.currentPalette()
        val row = row(title, subtitle, value = null)
        val toggle = Switch(host).apply {
            isChecked = checked
            contentDescription = title
            thumbTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(palette.accent, palette.textSecondary)
            )
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(palette.accent.withAlpha(110), palette.divider)
            )
            setOnCheckedChangeListener { _, value -> onChange(value) }
        }
        row.addView(
            toggle,
            LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = host.dpInt(8f) }
        )
    }

    private fun action(title: String, subtitle: String, onClick: () -> Unit) {
        row(title, subtitle, value = null, onClick = onClick)
    }

    private fun info(title: String, value: String) {
        val palette = host.currentPalette()
        val line = LinearLayout(host).apply {
            orientation = LinearLayout.HORIZONTAL
            minimumHeight = host.dpInt(28f)
            gravity = Gravity.CENTER_VERTICAL
            setPadding(host.dpInt(14f), 0, host.dpInt(12f), 0)
        }
        line.addView(
            TextView(host).apply {
                text = title
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11f)
                setTextColor(palette.textSecondary)
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        )
        line.addView(TextView(host).apply {
            text = value
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11f)
            setTextColor(palette.text)
            gravity = Gravity.END
            maxLines = 2
            setPadding(host.dpInt(12f), 0, 0, 0)
        })
        settingsContainer.addView(line)
    }

    private fun spacer() {
        settingsContainer.addView(View(host).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, host.dpInt(8f)
            )
        })
    }

    // ------------------------------------------------------------- dialogs

    private fun choose(title: String, values: List<String>, onSelect: (Int) -> Unit) {
        AlertDialog.Builder(host, R.style.Theme_Volt_Dialog)
            .setTitle(title)
            .setItems(values.toTypedArray()) { _, index -> onSelect(index) }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun accentRow(palette: VoltPalette) {
        val row = row(
            "Custom accent",
            "Choosing a colour switches to the Custom Accent theme",
            "#${String.format(Locale.US, "%06X", settings.customAccent and 0xFFFFFF)}"
        ) { pickAccent() }
        row.addView(View(host).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(settings.customAccent)
                setStroke(host.dpInt(1f), palette.divider)
            }
            layoutParams = LinearLayout.LayoutParams(host.dpInt(22f), host.dpInt(22f)).apply {
                marginStart = host.dpInt(8f)
            }
        })
    }

    private fun pickAccent() {
        val palette = host.currentPalette()
        val colors = listOf(
            0xFF258BFF.toInt(), 0xFF22D3EE.toInt(), 0xFF38D99B.toInt(),
            0xFFFFBD59.toInt(), 0xFFFF6176.toInt(), 0xFF9D6BFF.toInt(),
            0xFFB8C4D4.toInt(), 0xFFFFFFFF.toInt()
        )
        val container = LinearLayout(host).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(host.dpInt(16f), host.dpInt(16f), host.dpInt(16f), host.dpInt(16f))
        }
        colors.forEach { color ->
            container.addView(View(host).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(color)
                    setStroke(
                        host.dpInt(if (color == settings.customAccent) 3f else 1f),
                        if (color == settings.customAccent) palette.text else palette.divider
                    )
                }
                layoutParams = LinearLayout.LayoutParams(host.dpInt(38f), host.dpInt(38f)).apply {
                    marginStart = host.dpInt(4f)
                    marginEnd = host.dpInt(4f)
                }
                setOnClickListener {
                    host.updateSettings { it.copy(themeId = ThemeId.CUSTOM, customAccent = color) }
                    val ratio = ColorContrast.ratio(color, host.currentPalette().background)
                    if (!ColorContrast.isReadable(color, host.currentPalette().background)) {
                        host.toast(
                            "Accent contrast ${ColorContrast.format(ratio)} — below 4.5:1. " +
                                "Theme preview can check other palettes."
                        )
                    }
                }
            })
        }
        AlertDialog.Builder(host, R.style.Theme_Volt_Dialog)
            .setTitle("Custom accent")
            .setView(container)
            .setNegativeButton(R.string.close, null)
            .show()
    }

    private fun editHomeDestination() {
        val input = EditText(host).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine()
            hint = "Address or place name"
            setText(settings.homeDestination)
        }
        AlertDialog.Builder(host, R.style.Theme_Volt_Dialog)
            .setTitle("Home destination")
            .setView(input)
            .setPositiveButton(R.string.save) { _, _ ->
                val value = input.text?.toString()?.trim().orEmpty()
                host.updateSettings { it.copy(homeDestination = value) }
                host.toast(if (value.isBlank()) "Home destination cleared" else "Home destination saved")
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun choosePreferredNav() {
        val apps = container.applicationsRepository.apps.value
        val candidates = apps.filter {
            it.category == "Navigation" ||
                it.packageName in com.volt.launcher.applications.ApplicationsRepository.NAVIGATION_PACKAGES
        }.ifEmpty { apps }
        if (candidates.isEmpty()) {
            host.toast("No installed applications available")
            return
        }
        val labels = candidates.map { app ->
            if (app.packageName == settings.preferredNav) "✓  ${app.label}" else app.label
        }
        AlertDialog.Builder(host, R.style.Theme_Volt_Dialog)
            .setTitle("Preferred navigation")
            .setItems(labels.toTypedArray()) { _, index ->
                host.updateSettings { it.copy(preferredNav = candidates[index].packageName) }
            }
            .setNeutralButton("Clear") { _, _ ->
                host.updateSettings { it.copy(preferredNav = null) }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun pickWeatherLocation() {
        val input = EditText(host).apply {
            inputType = InputType.TYPE_CLASS_TEXT
            setSingleLine()
            hint = "City or place name"
            setText(settings.weatherCity)
        }
        AlertDialog.Builder(host, R.style.Theme_Volt_Dialog)
            .setTitle("Weather location")
            .setMessage("Search Open-Meteo geocoding, or use the current GPS fix.")
            .setView(input)
            .setPositiveButton("Search") { _, _ ->
                val query = input.text?.toString()?.trim().orEmpty()
                if (query.isBlank()) {
                    host.toast("Enter a city name")
                    return@setPositiveButton
                }
                host.toast("Searching…")
                host.appScope.launch {
                    container.weatherRepository.geocode(query)
                        .onSuccess { results ->
                            if (results.isEmpty()) {
                                host.toast("No location matched \"$query\"")
                                return@onSuccess
                            }
                            val labels = results.map {
                                "${it.displayName()}  ·  " + String.format(
                                    Locale.US, "%.3f, %.3f", it.latitude, it.longitude
                                )
                            }
                            AlertDialog.Builder(host, R.style.Theme_Volt_Dialog)
                                .setTitle("Choose a location")
                                .setItems(labels.toTypedArray()) { _, index ->
                                    val location = results[index]
                                    container.weatherRepository.onLocationChanged(
                                        location.name, location.latitude, location.longitude
                                    )
                                    host.toast("Weather location: ${location.displayName()}")
                                }
                                .setNegativeButton(R.string.cancel, null)
                                .show()
                        }
                        .onFailure {
                            host.toast("Location lookup failed: ${it.message}")
                        }
                }
            }
            .setNeutralButton("Use GPS fix") { _, _ ->
                val gps = container.locationRepository.state.value
                val lat = gps.latitude
                val lon = gps.longitude
                if (lat == null || lon == null) {
                    host.toast("No GPS fix available. Grant location access and try again.")
                } else {
                    container.weatherRepository.onLocationChanged(
                        settings.weatherCity.ifBlank { "Current location" }, lat, lon
                    )
                    host.toast("Using the current GPS fix")
                }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun chooseObdDevice() {
        if (!container.obdRepository.bluetoothEnabled()) {
            host.toast("Bluetooth is disabled")
            container.connectivityMonitor.openBluetoothSettings()
            return
        }
        val devices = container.obdRepository.pairedDevices()
        if (devices.isEmpty()) {
            host.toast("No paired Bluetooth devices. Pair the adapter in Android settings first.")
            container.connectivityMonitor.openBluetoothSettings()
            return
        }
        val labels = devices.map { "${it.name}  ·  ${it.address}" }
        AlertDialog.Builder(host, R.style.Theme_Volt_Dialog)
            .setTitle("OBD-II adapter")
            .setItems(labels.toTypedArray()) { _, index ->
                val device = devices[index]
                host.updateSettings {
                    it.copy(obdDeviceAddress = device.address, obdDeviceName = device.name)
                }
                container.obdRepository.connect(device.address, device.name)
                host.toast("Connecting to ${device.name}")
            }
            .setNeutralButton("Disconnect") { _, _ -> container.obdRepository.disconnect() }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun restoreHiddenApps() {
        val hidden = settings.hiddenApps
        if (hidden.isEmpty()) {
            host.toast("No hidden applications")
            return
        }
        val apps = container.applicationsRepository.apps.value
        val labels = hidden.map { pkg ->
            apps.firstOrNull { it.packageName == pkg }?.label ?: pkg
        }
        // Checked means "restore this application". Nothing is restored silently.
        val checked = BooleanArray(hidden.size) { false }
        AlertDialog.Builder(host, R.style.Theme_Volt_Dialog)
            .setTitle("Hidden applications")
            .setMultiChoiceItems(labels.toTypedArray(), checked) { _, index, isChecked ->
                checked[index] = isChecked
            }
            .setPositiveButton("Restore selected") { _, _ ->
                val remaining = hidden.filterIndexed { index, _ -> !checked[index] }
                val restored = hidden.size - remaining.size
                host.updateSettings { it.copy(hiddenApps = remaining.toSet()) }
                host.toast(
                    if (restored == 0) {
                        "Select the applications to restore"
                    } else {
                        "$restored application(s) restored"
                    }
                )
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    // ------------------------------------------------------------- helpers

    private fun setWidgetVisible(id: String, visible: Boolean) {
        host.updateSettings { current ->
            val next = DashboardLayoutPolicy.setVisible(
                current.widgetVisibility, current.widgetOrder, id, visible
            )
            current.copy(widgetVisibility = next)
        }
    }

    private fun widgetRow(id: String, index: Int) {
        val palette = host.currentPalette()
        val label = WidgetId.labels[id] ?: id
        val visible = id in settings.widgetVisibility
        val row = row(label, if (visible) "Visible" else "Hidden")
        val canMoveUp = index > 0
        val canMoveDown = index < settings.widgetOrder.lastIndex
        row.addView(host.iconButton(R.drawable.ic_arrow_up, "Move $label up", 34f).apply {
            imageTintList = ColorStateList.valueOf(if (canMoveUp) palette.cyan else palette.divider)
            alpha = if (canMoveUp) 1f else 0.35f
            isEnabled = canMoveUp
            setOnClickListener { moveWidget(id, -1) }
        })
        row.addView(host.iconButton(R.drawable.ic_arrow_down, "Move $label down", 34f).apply {
            imageTintList = ColorStateList.valueOf(if (canMoveDown) palette.cyan else palette.divider)
            alpha = if (canMoveDown) 1f else 0.35f
            isEnabled = canMoveDown
            setOnClickListener { moveWidget(id, 1) }
        })
        row.addView(Switch(host).apply {
            isChecked = visible
            contentDescription = label
            thumbTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(palette.accent, palette.textSecondary)
            )
            trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(palette.accent.withAlpha(110), palette.divider)
            )
            setOnCheckedChangeListener { _, value -> setWidgetVisible(id, value) }
        }, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.WRAP_CONTENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply { marginStart = host.dpInt(4f) })
    }

    private fun moveWidget(id: String, delta: Int) {
        host.updateSettings { current ->
            current.copy(
                widgetOrder = DashboardLayoutPolicy.move(current.widgetOrder, id, delta)
            )
        }
    }

    private fun preferredMediaLabel(): String {
        val packageName = settings.preferredMediaPlayer ?: return "Automatic"
        return container.applicationsRepository.apps.value
            .firstOrNull { it.packageName == packageName }?.label ?: packageName
    }

    private fun choosePreferredMediaPlayer() {
        val apps = container.applicationsRepository.apps.value
        val sessions = container.mediaRepository.state.value.sessions
        val packageNames = (
            sessions.map { it.packageName } +
                apps.filter { it.category == "Media" }.map { it.packageName }
            ).distinct()
        if (packageNames.isEmpty()) {
            host.toast("No media applications or active sessions found")
            return
        }
        val labelsByName = apps.associate { it.packageName to it.label } +
            sessions.associate { it.packageName to it.label }
        val labels = packageNames.map { packageName ->
            val name = labelsByName[packageName] ?: packageName
            if (packageName == settings.preferredMediaPlayer) "✓  $name" else name
        }
        AlertDialog.Builder(host, R.style.Theme_Volt_Dialog)
            .setTitle("Preferred media player")
            .setItems(labels.toTypedArray()) { _, index ->
                val packageName = packageNames[index]
                host.updateSettings { it.copy(preferredMediaPlayer = packageName) }
                container.mediaRepository.refresh()
                host.toast("Preferred media player set")
            }
            .setNeutralButton("Automatic") { _, _ ->
                host.updateSettings { it.copy(preferredMediaPlayer = null) }
                container.mediaRepository.refresh()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun editDockShortcuts() {
        val apps = container.applicationsRepository.apps.value
            .sortedBy { it.label.lowercase(Locale.US) }
        if (apps.isEmpty()) {
            host.toast("No installed applications available")
            return
        }
        // With no explicit shortcut list the dashboard falls back to favourites, recents,
        // then the first five apps. Preselect that effective dock so the editor matches
        // what the user actually sees.
        val byPackage = apps.associateBy { it.packageName }
        val effective = when {
            settings.dock.isNotEmpty() -> settings.dock.mapNotNull { byPackage[it] }
            settings.favorites.isNotEmpty() -> settings.favorites.mapNotNull { byPackage[it] }
            settings.recents.isNotEmpty() -> settings.recents.mapNotNull { byPackage[it] }
            else -> apps.take(5)
        }.map { it.packageName }.toSet()
        val checked = BooleanArray(apps.size) { apps[it].packageName in effective }
        AlertDialog.Builder(host, R.style.Theme_Volt_Dialog)
            .setTitle("Dock shortcuts (max 5)")
            .setMultiChoiceItems(apps.map { it.label }.toTypedArray(), checked) { _, index, value ->
                checked[index] = value
            }
            .setPositiveButton(R.string.save) { _, _ ->
                val selected = apps.filterIndexed { index, _ -> checked[index] }
                    .map { it.packageName }
                    .take(5)
                host.updateSettings { it.copy(dock = selected) }
                host.toast(
                    if (selected.isEmpty()) "Dock cleared" else "${selected.size} dock shortcut(s) saved"
                )
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun showThemePreview() {
        val palette = host.currentPalette()
        val rows = LinearLayout(host).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(host.dpInt(18f), host.dpInt(10f), host.dpInt(18f), host.dpInt(10f))
        }
        fun addPreview(label: String, foreground: Int, background: Int) {
            val ratio = ColorContrast.ratio(foreground, background)
            val readable = ColorContrast.isReadable(foreground, background)
            val line = LinearLayout(host).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = host.dpInt(36f)
            }
            line.addView(View(host).apply {
                setBackground(GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = host.dpInt(4f).toFloat()
                    setColor(foreground)
                    setStroke(host.dpInt(1f), palette.divider)
                })
                layoutParams = LinearLayout.LayoutParams(host.dpInt(18f), host.dpInt(18f))
            })
            line.addView(TextView(host).apply {
                text = "$label · ${ColorContrast.format(ratio)} · " +
                    if (readable) "readable" else "LOW CONTRAST"
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11f)
                setTextColor(if (readable) palette.success else palette.error)
                setPadding(host.dpInt(10f), 0, 0, 0)
            })
            rows.addView(line)
        }
        addPreview("Text", palette.text, palette.background)
        addPreview("Secondary text", palette.textSecondary, palette.background)
        addPreview("Accent", palette.accent, palette.background)
        addPreview("Cyan", palette.cyan, palette.background)
        addPreview("Text on surface", palette.text, palette.surface)
        addPreview("Accent on surface", palette.accent, palette.surface)
        AlertDialog.Builder(host, R.style.Theme_Volt_Dialog)
            .setTitle("Theme preview · ${palette.name}")
            .setView(rows)
            .setMessage("WCAG 2.1 AA needs 4.5:1 for normal text. Decorative colours are exempt.")
            .setNegativeButton(R.string.close, null)
            .show()
    }

    private fun preferredNavLabel(): String {
        val pkg = settings.preferredNav ?: return "Not selected"
        return container.applicationsRepository.apps.value
            .firstOrNull { it.packageName == pkg }?.label ?: pkg
    }

    private fun weatherLabel(): String {
        val lat = settings.weatherLat
        val lon = settings.weatherLon
        if (lat == null || lon == null) return "Not configured"
        val city = settings.weatherCity.ifBlank { "Custom point" }
        return "$city · " + String.format(Locale.US, "%.2f, %.2f", lat, lon)
    }

    private fun timeoutLabel(seconds: Int): String = when {
        seconds < 60 -> "$seconds seconds"
        seconds % 60 == 0 -> "${seconds / 60} min"
        else -> "$seconds seconds"
    }
}
