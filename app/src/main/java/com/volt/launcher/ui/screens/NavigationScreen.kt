package com.volt.launcher.ui.screens

import android.app.AlertDialog
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.volt.launcher.R
import com.volt.launcher.applications.InstalledApp
import com.volt.launcher.core.common.dpInt
import com.volt.launcher.core.common.setPressableBackground
import com.volt.launcher.core.common.setRoundedBackground
import com.volt.launcher.core.config.AppSettings
import com.volt.launcher.data.AppContainer
import com.volt.launcher.design.theme.ThemeApplier
import com.volt.launcher.design.theme.VoltPalette
import com.volt.launcher.ui.Screen
import java.util.Locale

class NavigationScreen(
    host: com.volt.launcher.MainActivity,
    container: AppContainer
) : Screen(host, container, R.layout.screen_navigation) {

    private val changePreferred: TextView = root.findViewById(R.id.changePreferred)
    private val preferredCard: View = root.findViewById(R.id.preferredCard)
    private val preferredIcon: ImageView = root.findViewById(R.id.preferredIcon)
    private val preferredName: TextView = root.findViewById(R.id.preferredName)
    private val preferredStatus: TextView = root.findViewById(R.id.preferredStatus)
    private val launchPreferred: TextView = root.findViewById(R.id.launchPreferred)
    private val destinationInput: EditText = root.findViewById(R.id.destination)
    private val navigateButton: TextView = root.findViewById(R.id.navigateButton)
    private val homeButton: TextView = root.findViewById(R.id.homeButton)
    private val locationNote: TextView = root.findViewById(R.id.locationNote)
    private val appList: LinearLayout = root.findViewById(R.id.appList)
    private val noMaps: TextView = root.findViewById(R.id.noMaps)

    private var settings: AppSettings = AppSettings()
    private var apps: List<InstalledApp> = emptyList()

    init {
        changePreferred.setOnClickListener { choosePreferred() }
        preferredCard.setOnClickListener { choosePreferred() }
        launchPreferred.setOnClickListener { launchPreferredApp() }
        navigateButton.setOnClickListener {
            handoff(destinationInput.text?.toString().orEmpty())
        }
        destinationInput.setOnEditorActionListener { _, _, _ ->
            handoff(destinationInput.text?.toString().orEmpty())
            true
        }
        homeButton.setOnClickListener {
            val saved = settings.homeDestination.trim()
            if (saved.isBlank()) {
                val typed = destinationInput.text?.toString()?.trim().orEmpty()
                if (typed.isBlank()) {
                    host.toast("Type a home destination first")
                } else {
                    host.updateSettings { it.copy(homeDestination = typed) }
                    host.toast("Home destination saved")
                    handoff(typed)
                }
            } else {
                destinationInput.setText(saved)
                handoff(saved)
            }
        }
        homeButton.setOnLongClickListener {
            val typed = destinationInput.text?.toString()?.trim().orEmpty()
            if (typed.isBlank()) {
                host.toast("Type a home destination first")
            } else {
                host.updateSettings { it.copy(homeDestination = typed) }
                host.toast("Home destination saved")
            }
            true
        }
    }

    fun navigateTo(destinationName: String, autoStart: Boolean) {
        destinationInput.setText(destinationName)
        if (autoStart) handoff(destinationName)
    }

    override fun applyPalette(palette: VoltPalette) {
        root.setBackgroundColor(palette.background)
        changePreferred.setTextColor(palette.cyan)
        preferredCard.setPressableBackground(
            fill = palette.surface, radiusDp = 18f,
            ripple = accentAlpha(palette, 40),
            strokeColor = palette.divider, strokeWidthDp = 1f
        )
        preferredName.setTextColor(palette.text)
        preferredStatus.setTextColor(palette.textSecondary)
        locationNote.setTextColor(palette.textSecondary)
        noMaps.setTextColor(palette.textSecondary)
        destinationInput.setTextColor(palette.text)
        destinationInput.setHintTextColor(palette.textSecondary)
        navigateButton.setTextColor(palette.text)
        navigateButton.setPressableBackground(
            fill = palette.accentSoft, radiusDp = 14f,
            ripple = accentAlpha(palette, 60),
            strokeColor = accentAlpha(palette, 90), strokeWidthDp = 1f
        )
        homeButton.setTextColor(palette.cyan)
        homeButton.setPressableBackground(
            fill = 0x00000000, radiusDp = 14f, ripple = accentAlpha(palette, 40)
        )
        launchPreferred.setTextColor(palette.text)
        launchPreferred.setPressableBackground(
            fill = palette.accentSoft, radiusDp = 12f, ripple = accentAlpha(palette, 50)
        )
        super.applyPalette(palette)
        renderAppList()
    }

    override fun onSettings(value: AppSettings) {
        settings = value
        updatePreferred()
        applyPalette(host.currentPalette())
    }

    override fun onApps(value: List<InstalledApp>) {
        apps = value
        updatePreferred()
        renderAppList()
    }

    override fun onGps(state: com.volt.launcher.vehicle.GpsState) {
        locationNote.text = when {
            !state.permissionGranted ->
                "Location permission is not granted. Handoff still works, but the current position is unavailable."
            !state.providerEnabled ->
                "GPS is disabled in system settings. Handoff still works."
            state.fixStale ->
                "GPS fix is stale. Live speed and heading are hidden."
            state.hasFix -> buildString {
                append("Current GPS fix")
                state.latitude?.let { lat ->
                    append(" · ")
                    append(String.format(Locale.US, "%.5f", lat))
                }
                state.longitude?.let { lon ->
                    append(", ")
                    append(String.format(Locale.US, "%.5f", lon))
                }
                state.accuracyMeters?.let { append(" · ±${it.toInt()} m") }
            }
            else -> "Waiting for a GPS fix. Handoff does not require a fix."
        }
    }

    private fun updatePreferred() {
        val app = preferredApp()
        if (app == null) {
            preferredName.text = "Not selected"
            preferredStatus.text = "Choose an installed map application"
            preferredIcon.setImageResource(R.drawable.ic_navigate)
            preferredIcon.setColorFilter(host.currentPalette().cyan)
            launchPreferred.text = "Choose"
            launchPreferred.alpha = 0.75f
        } else {
            preferredName.text = app.label
            preferredStatus.text = "Handoff target · ${app.packageName}"
            val bitmap: Bitmap? = container.applicationsRepository.icon(app.packageName)
            if (bitmap != null) {
                preferredIcon.setImageBitmap(bitmap)
                preferredIcon.clearColorFilter()
            } else {
                preferredIcon.setImageResource(R.drawable.ic_navigate)
                preferredIcon.setColorFilter(host.currentPalette().cyan)
            }
            launchPreferred.text = "Open map"
            launchPreferred.alpha = 1f
        }
    }

    private fun preferredApp(): InstalledApp? {
        val pkg = settings.preferredNav ?: return null
        return apps.firstOrNull { it.packageName == pkg }
    }

    private fun mapApps(): List<InstalledApp> = apps.filter {
        it.category == "Navigation" ||
            it.packageName in com.volt.launcher.applications.ApplicationsRepository.NAVIGATION_PACKAGES
    }

    private fun choosePreferred() {
        val candidates = mapApps().ifEmpty { apps }
        if (candidates.isEmpty()) {
            host.toast("No installed applications to choose from")
            return
        }
        val labels = candidates.map { app ->
            if (app.packageName == settings.preferredNav) "✓  ${app.label}" else app.label
        }.toTypedArray()
        AlertDialog.Builder(host, R.style.Theme_Volt_Dialog)
            .setTitle("Preferred navigation app")
            .setItems(labels) { _, index ->
                val app = candidates[index]
                host.updateSettings { it.copy(preferredNav = app.packageName) }
                host.toast("${app.label} set as preferred")
            }
            .setNeutralButton("Clear") { _, _ ->
                host.updateSettings { it.copy(preferredNav = null) }
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun launchPreferredApp() {
        val app = preferredApp()
        when {
            app != null -> host.launchApp(app)
            mapApps().isNotEmpty() -> choosePreferred()
            else -> host.toast("Install a navigation app first")
        }
    }

    private fun handoff(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            destinationInput.requestFocus()
            host.toast("Enter a destination or address")
            return
        }
        val geo = Uri.parse("geo:0,0?q=" + Uri.encode(trimmed))
        val generic = Intent(Intent.ACTION_VIEW, geo)
        val preferred = settings.preferredNav
        var intent = generic
        if (!preferred.isNullOrBlank()) {
            val targeted = Intent(generic).setPackage(preferred)
            if (targeted.resolveActivity(host.packageManager) != null) intent = targeted
        }
        if (intent.resolveActivity(host.packageManager) == null) {
            host.toast("No installed app can handle navigation handoff")
            return
        }
        host.startActivitySafely(intent)
    }

    private fun renderAppList() {
        appList.removeAllViews()
        val palette = host.currentPalette()
        val maps = mapApps()
        noMaps.visibility = if (maps.isEmpty()) View.VISIBLE else View.GONE
        maps.forEachIndexed { index, app ->
            val row = LinearLayout(host).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(host.dpInt(14f), 0, host.dpInt(10f), 0)
                minimumHeight = host.dpInt(56f)
                if (index > 0) {
                    setRoundedBackground(0x00000000, 0f)
                }
                setPressableBackground(
                    fill = if (index % 2 == 0) palette.surfaceSoft else 0x00000000,
                    radiusDp = 12f,
                    ripple = accentAlpha(palette, 36)
                )
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = host.dpInt(2f) }
            }
            val icon = ImageView(host).apply {
                layoutParams = LinearLayout.LayoutParams(host.dpInt(34f), host.dpInt(34f))
                scaleType = ImageView.ScaleType.FIT_CENTER
                contentDescription = app.label
            }
            val bitmap = container.applicationsRepository.icon(app.packageName)
            if (bitmap != null) {
                icon.setImageBitmap(bitmap)
            } else {
                icon.setImageResource(R.drawable.ic_navigate)
                icon.setColorFilter(palette.cyan)
            }
            val textColumn = LinearLayout(host).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(host.dpInt(12f), 0, host.dpInt(8f), 0)
                layoutParams = LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f
                )
            }
            val name = TextView(host).apply {
                this.text = app.label
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 14f)
                setTextColor(palette.text)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }
            val packageLabel = TextView(host).apply {
                text = app.packageName
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 10f)
                setTextColor(palette.textSecondary)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            }
            textColumn.addView(name)
            textColumn.addView(packageLabel)
            val isPreferred = app.packageName == settings.preferredNav
            val action = TextView(host).apply {
                this.text = if (isPreferred) "PREFERRED" else "USE"
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 10f)
                setTextColor(if (isPreferred) palette.accent else palette.cyan)
                gravity = Gravity.CENTER
                setPadding(host.dpInt(12f), 0, host.dpInt(12f), 0)
                minimumHeight = host.dpInt(32f)
                setPressableBackground(
                    fill = if (isPreferred) palette.accentSoft else 0x00000000,
                    radiusDp = 12f,
                    ripple = accentAlpha(palette, 48)
                )
                setOnClickListener {
                    host.updateSettings { it.copy(preferredNav = app.packageName) }
                    host.toast("${app.label} set as preferred")
                }
            }
            row.addView(icon)
            row.addView(textColumn)
            row.addView(action)
            row.setOnClickListener { host.launchApp(app) }
            appList.addView(row)
        }
        ThemeApplier.recolorText(appList, palette)
    }

    private fun accentAlpha(palette: VoltPalette, alpha: Int): Int =
        (palette.accent and 0x00FFFFFF) or (alpha shl 24)
}
