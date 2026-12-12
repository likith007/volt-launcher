package com.volt.launcher.ui.screens

import android.app.AlertDialog
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.volt.launcher.R
import com.volt.launcher.connectivity.ConnectivityState
import com.volt.launcher.core.common.Capability
import com.volt.launcher.core.common.Signal
import com.volt.launcher.core.common.dpInt
import com.volt.launcher.core.common.formatDistanceKm
import com.volt.launcher.core.common.formatDuration
import com.volt.launcher.core.common.setPressableBackground
import com.volt.launcher.core.common.setRoundedBackground
import com.volt.launcher.core.config.AppSettings
import com.volt.launcher.core.config.DrivingMode
import com.volt.launcher.data.AppContainer
import com.volt.launcher.design.components.CompassView
import com.volt.launcher.design.components.SpeedGaugeView
import com.volt.launcher.design.theme.VoltPalette
import com.volt.launcher.integration.obd.ObdConnectionPolicy
import com.volt.launcher.integration.obd.ObdPid
import com.volt.launcher.integration.obd.ObdState
import com.volt.launcher.integration.obd.ObdStatus
import com.volt.launcher.ui.Screen
import com.volt.launcher.vehicle.GpsState
import java.util.Locale

class VehicleScreen(
    host: com.volt.launcher.MainActivity,
    container: AppContainer
) : Screen(host, container, R.layout.screen_vehicle) {

    private val sourceChip: TextView = root.findViewById(R.id.sourceChip)
    private val gaugeCard: View = root.findViewById(R.id.gaugeCard)
    private val speedGauge: SpeedGaugeView = root.findViewById(R.id.speedGauge)
    private val compassCard: View = root.findViewById(R.id.compassCard)
    private val compass: CompassView = root.findViewById(R.id.compass)
    private val statusCard: View = root.findViewById(R.id.statusCard)
    private val fixStatus: TextView = root.findViewById(R.id.fixStatus)
    private val accuracy: TextView = root.findViewById(R.id.accuracy)
    private val tripCard: View = root.findViewById(R.id.tripCard)
    private val tripDistance: TextView = root.findViewById(R.id.tripDistance)
    private val tripDuration: TextView = root.findViewById(R.id.tripDuration)
    private val resetTrip: TextView = root.findViewById(R.id.resetTrip)
    private val modeCard: View = root.findViewById(R.id.modeCard)
    private val modeRow: LinearLayout = root.findViewById(R.id.modeRow)
    private val obdCard: LinearLayout = root.findViewById(R.id.obdCard)
    private val connectivityCard: LinearLayout = root.findViewById(R.id.connectivityCard)
    private val capabilityCard: LinearLayout = root.findViewById(R.id.capabilityCard)
    private val diagnosticsAction: TextView = root.findViewById(R.id.diagnosticsAction)

    private var settings: AppSettings = AppSettings()
    private var gps: GpsState = GpsState()
    private var connectivity: ConnectivityState = ConnectivityState()
    private var obd: ObdState = ObdState()

    init {
        resetTrip.setOnClickListener {
            host.confirm(
                title = "Reset GPS trip?",
                message = "Distance and duration are stored on this device only.",
                action = "Reset"
            ) {
                container.locationRepository.resetTrip()
                host.toast("Trip reset")
            }
        }
        diagnosticsAction.setOnClickListener { host.showDiagnostics() }
        renderModes()
    }

    override fun applyPalette(palette: VoltPalette) {
        root.setBackgroundColor(palette.background)
        sourceChip.setTextColor(palette.cyan)
        sourceChip.setPressableBackground(
            fill = palette.accentSoft, radiusDp = 15f,
            ripple = accentAlpha(palette, 40)
        )
        listOf(gaugeCard, compassCard, statusCard, tripCard, modeCard).forEach {
            it.setRoundedBackground(palette.surface, 18f, palette.divider, 1f)
        }
        speedGauge.trackColor = palette.divider
        speedGauge.accentColor = palette.accent
        speedGauge.textColor = palette.text
        speedGauge.secondaryColor = palette.textSecondary
        speedGauge.warningColor = palette.warning
        compass.ringColor = palette.divider
        compass.accentColor = palette.accent
        compass.textColor = palette.text
        compass.secondaryColor = palette.textSecondary
        fixStatus.setTextColor(palette.text)
        accuracy.setTextColor(palette.textSecondary)
        tripDistance.setTextColor(palette.text)
        tripDuration.setTextColor(palette.textSecondary)
        resetTrip.setTextColor(palette.cyan)
        resetTrip.setPressableBackground(
            fill = 0x00000000, radiusDp = 12f, ripple = accentAlpha(palette, 40)
        )
        diagnosticsAction.setTextColor(palette.text)
        diagnosticsAction.setPressableBackground(
            fill = palette.accentSoft, radiusDp = 14f,
            ripple = accentAlpha(palette, 50),
            strokeColor = palette.divider, strokeWidthDp = 1f
        )
        renderModes()
        renderObd()
        renderConnectivity()
        renderCapabilities()
        super.applyPalette(palette)
    }

    override fun onSettings(value: AppSettings) {
        settings = value
        sourceChip.text = container.vehicleProvider().providerName.uppercase(Locale.US)
        speedGauge.unitLabel = if (value.metricUnits) "km/h" else "mph"
        speedGauge.maxSpeed = if (value.metricUnits) 200f else 125f
        applyPalette(host.currentPalette())
        applyGps(gps)
    }

    override fun onGps(state: GpsState) {
        gps = state
        applyGps(state)
    }

    override fun onConnectivity(state: ConnectivityState) {
        connectivity = state
        renderConnectivity()
    }

    override fun onObd(state: ObdState) {
        obd = state
        renderObd()
    }

    private fun applyGps(state: GpsState) {
        val metric = settings.metricUnits
        speedGauge.speedKph = state.speedKph?.let {
            if (metric) it else it * 0.621371f
        }
        compass.heading = state.headingDegrees
        fixStatus.text = when {
            !state.permissionGranted -> "Location permission is required for GPS speed and heading"
            !state.providerEnabled -> "GPS is disabled in system settings"
            state.fixStale -> "GPS fix is stale — live speed and heading are hidden"
            state.hasFix -> "GPS fix acquired"
            else -> "Waiting for a GPS fix"
        }
        accuracy.text = buildString {
            if (!state.permissionGranted) {
                append("Grant location access to enable GPS telemetry.")
            } else if (!state.providerEnabled) {
                append("Open location settings to enable the GPS provider.")
            } else {
                append(state.satellitesNote.ifBlank { "Accuracy unavailable" })
                state.fixAgeMillis?.let { append(" · fix ${it / 1000}s old") }
                if (state.error != null) append(" · ").append(state.error)
            }
        }
        tripDistance.text = if (metric) {
            formatDistanceKm(state.tripDistanceKm)
        } else {
            String.format(Locale.US, "%.1f mi", state.tripDistanceKm * 0.621371)
        }
        tripDuration.text = formatDuration(state.tripDurationSeconds * 1000L)
    }

    private fun renderModes() {
        if (modeRow.childCount > 0) modeRow.removeAllViews()
        val palette = host.currentPalette()
        DrivingMode.entries.forEach { mode ->
            val selected = settings.drivingMode == mode
            val chip = TextView(host).apply {
                text = mode.label
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(if (selected) palette.accent else palette.textSecondary)
                gravity = Gravity.CENTER
                setPadding(host.dpInt(16f), 0, host.dpInt(16f), 0)
                minimumHeight = host.dpInt(38f)
                setPressableBackground(
                    fill = if (selected) palette.accentSoft else 0x00000000,
                    radiusDp = 16f,
                    ripple = accentAlpha(palette, 44),
                    strokeColor = if (selected) accentAlpha(palette, 100) else palette.divider,
                    strokeWidthDp = 1f
                )
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, host.dpInt(38f)
                ).apply { marginEnd = host.dpInt(8f) }
                setOnClickListener {
                    if (settings.drivingMode != mode) host.setDrivingMode(mode)
                }
            }
            modeRow.addView(chip)
        }
    }

    private fun renderConnectivity() {
        connectivityCard.removeAllViews()
        val palette = host.currentPalette()
        connectivityCard.setRoundedBackground(palette.surface, 18f, palette.divider, 1f)
        connectivityCard.addView(label("CONNECTIVITY", palette))
        addStatusRow(
            "Wi-Fi",
            when {
                connectivity.wifiConnected -> "Connected"
                connectivity.wifiEnabled -> "Enabled, no network"
                else -> "Off"
            },
            if (connectivity.wifiConnected) palette.success else palette.textSecondary
        ) { container.connectivityMonitor.openWifiSettings() }
        addStatusRow(
            "Bluetooth",
            when {
                connectivity.bluetoothAudioDevice != null ->
                    "Audio: ${connectivity.bluetoothAudioDevice}"
                connectivity.bluetoothEnabled ->
                    "On · ${connectivity.bluetoothPairedCount} paired"
                else -> "Off"
            },
            if (connectivity.bluetoothAudioDevice != null) palette.success else palette.textSecondary
        ) { container.connectivityMonitor.openBluetoothSettings() }
        addStatusRow(
            "GPS",
            if (connectivity.gpsEnabled) "Provider enabled" else "Provider disabled",
            if (connectivity.gpsEnabled) palette.success else palette.warning
        ) {
            if (!container.locationRepository.hasPermission()) {
                host.requestLocationPermission()
            } else {
                container.connectivityMonitor.openLocationSettings()
            }
        }
        addStatusRow(
            "Network",
            if (connectivity.networkConnected) {
                connectivity.transportLabel +
                    if (connectivity.internetValidated) " · validated" else " · no internet validation"
            } else {
                "No active network"
            },
            if (connectivity.internetValidated) palette.success else palette.warning
        ) {
            host.startActivitySafely(
                android.content.Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS)
            )
        }
    }

    private fun renderCapabilities() {
        capabilityCard.removeAllViews()
        val palette = host.currentPalette()
        capabilityCard.setRoundedBackground(palette.surface, 18f, palette.divider, 1f)
        capabilityCard.addView(label("VEHICLE SIGNAL CAPABILITIES", palette))
        val capabilities: List<Capability> = container.vehicleProvider().capabilities()
        capabilities.forEach { capability ->
            val row = LinearLayout(host).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(0, host.dpInt(8f), 0, host.dpInt(8f))
            }
            val header = LinearLayout(host).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
            }
            val name = TextView(host).apply {
                text = capability.label
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12f)
                setTextColor(palette.text)
            }
            val state = TextView(host).apply {
                text = if (capability.supported) "AVAILABLE" else "UNAVAILABLE"
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 9f)
                setTextColor(if (capability.supported) palette.success else palette.warning)
                setPadding(host.dpInt(8f), 0, 0, 0)
            }
            header.addView(
                name,
                LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            )
            header.addView(state)
            val source = TextView(host).apply {
                text = capability.source
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 10f)
                setTextColor(palette.textSecondary)
            }
            val detail = TextView(host).apply {
                text = capability.detail
                setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 10f)
                setTextColor(palette.textSecondary)
                setPadding(0, host.dpInt(1f), 0, 0)
            }
            row.addView(header)
            row.addView(source)
            row.addView(detail)
            capabilityCard.addView(row)
        }
        val standard = container.vehicleProvider()
        val speedSignal: Signal<*> = standard.speedKph()
        val speedText = when (speedSignal) {
            is Signal.Available<*> -> "GPS speed is available"
            is Signal.PermissionRequired -> speedSignal.reason
            is Signal.Unavailable -> speedSignal.reason
        }
        capabilityCard.addView(
            small("$speedText. Fuel level, illumination, reverse and ignition are only shown when a verified source exists.", palette)
        )
    }

    private fun renderObd() {
        obdCard.removeAllViews()
        val palette = host.currentPalette()
        obdCard.setRoundedBackground(palette.surface, 18f, palette.divider, 1f)
        obdCard.addView(label("OBD-II ADAPTER (READ ONLY)", palette))

        val status = TextView(host).apply {
            text = when (obd.status) {
                ObdStatus.DISCONNECTED -> "Not connected"
                ObdStatus.CONNECTING -> "Connecting…"
                ObdStatus.INITIALIZING -> "Initialising adapter…"
                ObdStatus.DISCOVERING_PIDS -> "Discovering supported PIDs…"
                ObdStatus.RECONNECTING ->
                    "Reconnecting (${obd.reconnectAttempt}/${ObdConnectionPolicy.MAX_AUTO_RECONNECTS})…"
                ObdStatus.CONNECTED -> "Connected" + if (obd.deviceName.isNotBlank()) " · ${obd.deviceName}" else ""
                ObdStatus.ERROR -> "Error"
            }
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(
                when (obd.status) {
                    ObdStatus.CONNECTED -> palette.success
                    ObdStatus.ERROR -> palette.error
                    ObdStatus.RECONNECTING -> palette.warning
                    else -> palette.text
                }
            )
            setPadding(0, host.dpInt(6f), 0, 0)
        }
        obdCard.addView(status)
        obd.message?.let { obdCard.addView(small(it, palette)) }
        if (obd.adapterVersion.isNotBlank()) {
            obdCard.addView(small("Adapter: ${obd.adapterVersion}", palette))
        }
        if (obd.adapterVoltage != null) {
            obdCard.addView(small("Adapter voltage: ${String.format(Locale.US, "%.1f V", obd.adapterVoltage)}", palette))
        }
        obd.dtcMessage?.let { obdCard.addView(small(it, palette)) }
        if (obd.diagnosticCodes.isNotEmpty()) {
            obd.diagnosticCodes.chunked(4).forEach { group ->
                obdCard.addView(small(group.joinToString("   "), palette))
            }
        }
        if (obd.status == ObdStatus.CONNECTED) {
            val fresh = ObdConnectionPolicy.isValueFresh(
                obd.lastValueAtMillis, System.currentTimeMillis()
            )
            val values = if (fresh) obd.values else emptyMap()
            ObdPid.entries.forEach { pid ->
                val value = values[pid.name] ?: return@forEach
                addKeyValue(
                    pid.label,
                    String.format(Locale.US, "%.1f %s", value, pid.unit),
                    palette
                )
            }
            when {
                obd.values.isNotEmpty() && !fresh -> obdCard.addView(
                    small("The last live values are stale and are hidden until the adapter responds again.", palette)
                )
                values.isEmpty() -> obdCard.addView(
                    small("Adapter connected, but no supported vehicle PIDs have returned data yet.", palette)
                )
            }
        }

        val actions = LinearLayout(host).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, host.dpInt(8f), 0, 0)
        }
        val select = action("Select device", palette) { pickObdDevice() }
        val connect = if (obd.status == ObdStatus.CONNECTED) {
            action("Disconnect", palette) { container.obdRepository.disconnect() }
        } else {
            action("Connect", palette) {
                val address = settings.obdDeviceAddress
                if (address.isBlank()) {
                    pickObdDevice()
                } else {
                    container.obdRepository.connect(address, settings.obdDeviceName)
                }
            }
        }
        val dtc = action("Read codes", palette) { container.obdRepository.readDiagnosticCodes() }
        actions.addView(select)
        actions.addView(connect)
        actions.addView(dtc)
        obdCard.addView(actions)
        obdCard.addView(
            small(
                "ELM327 over Bluetooth SPP. Read-only: VOLT never clears diagnostic codes. " +
                    "The completed list is only shown when the adapter reports it.",
                palette
            )
        )
    }

    private fun pickObdDevice() {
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
        val labels = devices.map { "${it.name}\n${it.address}" }.toTypedArray()
        AlertDialog.Builder(host, R.style.Theme_Volt_Dialog)
            .setTitle("Paired Bluetooth devices")
            .setItems(labels) { _, index ->
                val device = devices[index]
                host.updateSettings {
                    it.copy(
                        obdDeviceAddress = device.address,
                        obdDeviceName = device.name
                    )
                }
                container.obdRepository.connect(device.address, device.name)
                host.toast("Connecting to ${device.name}")
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun addStatusRow(
        title: String,
        value: String,
        valueColor: Int,
        onClick: () -> Unit
    ) {
        val palette = host.currentPalette()
        val row = LinearLayout(host).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = host.dpInt(34f)
            setPadding(0, host.dpInt(2f), 0, host.dpInt(2f))
            setPressableBackground(
                fill = 0x00000000, radiusDp = 10f, ripple = accentAlpha(palette, 34)
            )
            setOnClickListener { onClick() }
        }
        val name = TextView(host).apply {
            text = title
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextColor(palette.textSecondary)
        }
        val state = TextView(host).apply {
            text = value
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11f)
            setTextColor(valueColor)
            gravity = Gravity.END
        }
        row.addView(name, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(state)
        connectivityCard.addView(row)
    }

    private fun addKeyValue(title: String, value: String, palette: VoltPalette) {
        val row = LinearLayout(host).apply {
            orientation = LinearLayout.HORIZONTAL
            minimumHeight = host.dpInt(26f)
            gravity = Gravity.CENTER_VERTICAL
        }
        val name = TextView(host).apply {
            text = title
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11f)
            setTextColor(palette.textSecondary)
        }
        val state = TextView(host).apply {
            text = value
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 11f)
            setTextColor(palette.text)
            gravity = Gravity.END
        }
        row.addView(name, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(state)
        obdCard.addView(row)
    }

    private fun action(text: String, palette: VoltPalette, onClick: () -> Unit): TextView =
        TextView(host).apply {
            this.text = text
            setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 10f)
            setTextColor(palette.cyan)
            gravity = Gravity.CENTER
            setPadding(host.dpInt(12f), 0, host.dpInt(12f), 0)
            minimumHeight = host.dpInt(32f)
            setPressableBackground(
                fill = palette.accentSoft, radiusDp = 12f,
                ripple = accentAlpha(palette, 44)
            )
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, host.dpInt(32f)
            ).apply { marginEnd = host.dpInt(6f) }
            setOnClickListener { onClick() }
        }

    private fun label(text: String, palette: VoltPalette): TextView = TextView(host).apply {
        this.text = text
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 9f)
        letterSpacing = 0.16f
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setTextColor(palette.textSecondary)
    }

    private fun small(text: String, palette: VoltPalette): TextView = TextView(host).apply {
        this.text = text
        setTextSize(android.util.TypedValue.COMPLEX_UNIT_SP, 10f)
        setTextColor(palette.textSecondary)
        setPadding(0, host.dpInt(2f), 0, 0)
    }

    private fun accentAlpha(palette: VoltPalette, alpha: Int): Int =
        (palette.accent and 0x00FFFFFF) or (alpha shl 24)
}
