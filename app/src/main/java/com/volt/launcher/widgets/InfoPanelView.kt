package com.volt.launcher.widgets

import android.content.Context
import android.graphics.Bitmap
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.volt.launcher.R
import com.volt.launcher.applications.InstalledApp
import com.volt.launcher.connectivity.ConnectivityState
import com.volt.launcher.core.common.dpInt
import com.volt.launcher.core.common.formatDistanceKm
import com.volt.launcher.core.common.formatDuration
import com.volt.launcher.core.common.setPressableBackground
import com.volt.launcher.core.common.setRoundedBackground
import com.volt.launcher.core.config.AppSettings
import com.volt.launcher.core.config.WidgetId
import com.volt.launcher.dashboard.WeatherKind
import com.volt.launcher.dashboard.WeatherUiState
import com.volt.launcher.design.components.ClockView
import com.volt.launcher.design.theme.VoltPalette
import com.volt.launcher.vehicle.GpsState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Right-hand information panel: clock, weather, connectivity, GPS and dock. */
class InfoPanelView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private val clock: ClockView
    private val weatherCard: View
    private val weatherIcon: ImageView
    private val weatherTemp: TextView
    private val weatherCondition: TextView
    private val weatherMeta: TextView
    private val weatherRefresh: ImageButton
    private val connectivityCard: View
    private val wifiStatus: View
    private val wifiIcon: ImageView
    private val wifiLabel: TextView
    private val btStatus: View
    private val btIcon: ImageView
    private val btLabel: TextView
    private val gpsStatus: View
    private val gpsIcon: ImageView
    private val gpsLabel: TextView
    private val networkStatus: View
    private val networkIcon: ImageView
    private val networkLabel: TextView
    private val vehicleCard: View
    private val speedValue: TextView
    private val speedUnit: TextView
    private val speedSource: TextView
    private val tripValue: TextView
    private val tripTime: TextView
    private val dock: DockView
    private val dockLabel: TextView
    private val spacer: View

    /**
     * Inflating [R.layout.view_info_panel] with `attachToRoot = true` adds the XML root as
     * the only child of this view. Reorder inside that container; adding its children
     * directly to `this` would throw “specified child already has a parent”.
     */
    private val content: ViewGroup

    var onRefreshWeather: (() -> Unit)? = null
    var onOpenWifi: (() -> Unit)? = null
    var onOpenBluetooth: (() -> Unit)? = null
    var onOpenLocation: (() -> Unit)? = null
    var onOpenNetwork: (() -> Unit)? = null
    var onOpenVehicle: (() -> Unit)? = null

    init {
        LayoutInflater.from(context).inflate(R.layout.view_info_panel, this, true)
        clock = findViewById(R.id.panelClock)
        weatherCard = findViewById(R.id.weatherCard)
        weatherIcon = findViewById(R.id.weatherIcon)
        weatherTemp = findViewById(R.id.weatherTemp)
        weatherCondition = findViewById(R.id.weatherCondition)
        weatherMeta = findViewById(R.id.weatherMeta)
        weatherRefresh = findViewById(R.id.weatherRefresh)
        connectivityCard = findViewById(R.id.connectivityCard)
        wifiStatus = findViewById(R.id.wifiStatus)
        wifiIcon = findViewById(R.id.wifiIcon)
        wifiLabel = findViewById(R.id.wifiLabel)
        btStatus = findViewById(R.id.btStatus)
        btIcon = findViewById(R.id.btIcon)
        btLabel = findViewById(R.id.btLabel)
        gpsStatus = findViewById(R.id.gpsStatus)
        gpsIcon = findViewById(R.id.gpsIcon)
        gpsLabel = findViewById(R.id.gpsLabel)
        networkStatus = findViewById(R.id.networkStatus)
        networkIcon = findViewById(R.id.networkIcon)
        networkLabel = findViewById(R.id.networkLabel)
        vehicleCard = findViewById(R.id.vehicleCard)
        speedValue = findViewById(R.id.speedValue)
        speedUnit = findViewById(R.id.speedUnit)
        speedSource = findViewById(R.id.speedSource)
        tripValue = findViewById(R.id.tripValue)
        tripTime = findViewById(R.id.tripTime)
        dock = findViewById(R.id.dock)
        dockLabel = findViewById(R.id.dockLabel)
        spacer = findViewById(R.id.panelSpacer)
        content = (clock.parent as? ViewGroup) ?: this

        weatherRefresh.setOnClickListener { onRefreshWeather?.invoke() }
        weatherCard.setOnClickListener { onRefreshWeather?.invoke() }
        wifiStatus.setOnClickListener { onOpenWifi?.invoke() }
        btStatus.setOnClickListener { onOpenBluetooth?.invoke() }
        gpsStatus.setOnClickListener { onOpenLocation?.invoke() }
        networkStatus.setOnClickListener { onOpenNetwork?.invoke() }
        vehicleCard.setOnClickListener { onOpenVehicle?.invoke() }
    }

    private var appliedOrder: List<String> = emptyList()

    fun applyWidgetVisibility(settings: AppSettings) {
        fun state(id: String): Int =
            if (settings.isWidgetVisible(id)) View.VISIBLE else View.GONE
        val groups = linkedMapOf(
            WidgetId.CLOCK to listOf(clock),
            WidgetId.WEATHER to listOf(weatherCard),
            WidgetId.CONNECTIVITY to listOf(connectivityCard),
            WidgetId.VEHICLE to listOf(vehicleCard),
            WidgetId.DOCK to listOf(dockLabel, dock)
        )
        // Include known groups that an older settings document may not have listed, so a
        // reorder never makes a widget disappear.
        val order = (settings.widgetOrder.filter { it in groups } +
            groups.keys.filter { it !in settings.widgetOrder }).distinct()
        if (order != appliedOrder) {
            appliedOrder = order
            content.removeAllViews()
            // Rebuild in stored order, keeping the flexible gap immediately before the
            // dock so the dock stays anchored to the bottom of the panel.
            var spacerAdded = false
            order.forEach { id ->
                if (id == WidgetId.DOCK && !spacerAdded) {
                    content.addView(spacer)
                    spacerAdded = true
                }
                groups[id].orEmpty().forEach { content.addView(it) }
            }
            if (!spacerAdded) content.addView(spacer)
        }
        groups.forEach { (id, views) ->
            views.forEach { it.visibility = state(id) }
        }
    }

    fun applyPalette(palette: VoltPalette) {
        currentPalette = palette
        setBackgroundColor(palette.surface)
        clock.timeColor = palette.text
        clock.dateColor = palette.textSecondary
        clock.accentColor = palette.accent
        weatherCard.setRoundedBackground(palette.surfaceElevated, 16f, palette.divider, 1f)
        connectivityCard.setRoundedBackground(palette.surfaceElevated, 16f, palette.divider, 1f)
        vehicleCard.setRoundedBackground(palette.surfaceElevated, 16f, palette.divider, 1f)
        weatherTemp.setTextColor(palette.text)
        weatherCondition.setTextColor(palette.textSecondary)
        weatherMeta.setTextColor(palette.textSecondary)
        weatherRefresh.setColorFilter(palette.textSecondary)
        wifiLabel.setTextColor(palette.textSecondary)
        btLabel.setTextColor(palette.textSecondary)
        gpsLabel.setTextColor(palette.textSecondary)
        networkLabel.setTextColor(palette.textSecondary)
        speedValue.setTextColor(palette.text)
        speedUnit.setTextColor(palette.textSecondary)
        speedSource.setTextColor(palette.cyan)
        tripValue.setTextColor(palette.text)
        tripTime.setTextColor(palette.textSecondary)
        dockLabel.setTextColor(palette.textSecondary)
        dock.applyPalette(palette)
        listOf(wifiStatus, btStatus, gpsStatus, networkStatus).forEach {
            it.setPressableBackground(
                fill = 0x00000000, radiusDp = 12f,
                ripple = palette.accent.withAlphaLocal(36)
            )
        }
        weatherCard.setPressableBackground(
            fill = palette.surfaceElevated, radiusDp = 16f,
            ripple = palette.accent.withAlphaLocal(28),
            strokeColor = palette.divider, strokeWidthDp = 1f
        )
        vehicleCard.setPressableBackground(
            fill = palette.surfaceElevated, radiusDp = 16f,
            ripple = palette.accent.withAlphaLocal(28),
            strokeColor = palette.divider, strokeWidthDp = 1f
        )
    }

    fun bindWeather(state: WeatherUiState, metric: Boolean) {
        val palette = currentPalette ?: return
        val snapshot = state.snapshot
        if (snapshot == null) {
            weatherTemp.text = "--°"
            weatherIcon.setImageResource(R.drawable.ic_cloud)
            weatherIcon.setColorFilter(palette.textSecondary)
            weatherCondition.text = when {
                !state.configured -> "Add a weather location in Settings"
                state.loading -> "Updating weather…"
                state.error != null -> state.error
                else -> "Weather unavailable"
            }
            weatherMeta.text = "Open-Meteo · no cached data"
            return
        }
        weatherTemp.text = snapshot.temperature(metric)
        weatherIcon.setImageResource(iconFor(snapshot.kind))
        weatherIcon.setColorFilter(
            if (snapshot.kind == WeatherKind.STORM) palette.warning else palette.cyan
        )
        weatherCondition.text = buildString {
            append(snapshot.condition)
            if (snapshot.city.isNotBlank()) append(" · ").append(snapshot.city)
        }
        val time = SimpleDateFormat("HH:mm", Locale.getDefault())
            .format(Date(snapshot.fetchedAtMillis))
        weatherMeta.text = when {
            state.error != null && state.isCached -> "Cached ${time} · ${state.error}"
            state.error != null -> "Update failed · cached ${time}"
            state.isCached -> "Cached ${time} · Open-Meteo"
            else -> "Updated ${time} · Open-Meteo"
        }
    }

    fun bindConnectivity(state: ConnectivityState) {
        val palette = currentPalette ?: return
        wifiLabel.text = when {
            state.wifiConnected -> "Wi-Fi"
            state.wifiEnabled -> "Wi-Fi on"
            else -> "Wi-Fi off"
        }
        wifiIcon.setColorFilter(
            if (state.wifiConnected) palette.success else palette.textSecondary
        )
        btLabel.text = when {
            state.bluetoothAudioDevice != null -> "BT audio"
            state.bluetoothEnabled -> "BT on"
            else -> "BT off"
        }
        btIcon.setColorFilter(
            if (state.bluetoothAudioDevice != null) palette.success else palette.textSecondary
        )
        gpsLabel.text = when {
            !state.gpsEnabled -> "GPS off"
            else -> "GPS on"
        }
        gpsIcon.setColorFilter(
            if (state.gpsEnabled) palette.success else palette.warning
        )
        networkLabel.text = state.transportLabel
        networkIcon.setColorFilter(
            when {
                state.internetValidated -> palette.success
                state.networkConnected -> palette.warning
                else -> palette.textSecondary
            }
        )
    }

    fun bindVehicle(gps: GpsState, metric: Boolean) {
        val palette = currentPalette ?: return
        val speed = gps.speedKph?.let { if (metric) it else it * 0.621371f }
        speedValue.text = speed?.let { Math.round(it).toString() } ?: "--"
        speedUnit.text = if (metric) "km/h" else "mph"
        speedSource.text = when {
            !gps.permissionGranted -> "GPS PERMISSION REQUIRED"
            !gps.providerEnabled -> "GPS DISABLED"
            gps.fixStale -> "GPS STALE · NO LIVE SPEED"
            gps.speedKph == null && gps.hasFix -> "GPS FIX · NO SPEED"
            !gps.hasFix -> "WAITING FOR GPS"
            else -> "GPS SPEED"
        }
        speedSource.setTextColor(
            if (gps.speedKph != null) palette.cyan else palette.warning
        )
        tripValue.text = if (metric) {
            formatDistanceKm(gps.tripDistanceKm)
        } else {
            String.format(Locale.US, "%.1f mi", gps.tripDistanceKm * 0.621371)
        }
        tripTime.text = "Trip ${formatDuration(gps.tripDurationSeconds * 1000L)}"
    }

    fun bindDock(apps: List<InstalledApp>, iconProvider: (String) -> Bitmap?) {
        dock.bind(apps, iconProvider)
    }

    fun setDockCallbacks(
        onLaunch: (InstalledApp) -> Unit,
        onLongPress: (InstalledApp) -> Unit,
        onOpenApps: () -> Unit
    ) {
        dock.onLaunch = onLaunch
        dock.onLongPress = onLongPress
        dock.onOpenApps = onOpenApps
    }

    private var currentPalette: VoltPalette? = null

    private fun iconFor(kind: WeatherKind): Int = when (kind) {
        WeatherKind.CLEAR -> R.drawable.ic_sun
        WeatherKind.STORM -> R.drawable.ic_warning
        WeatherKind.UNKNOWN, WeatherKind.FOG, WeatherKind.RAIN,
        WeatherKind.SNOW, WeatherKind.CLOUDY, WeatherKind.PARTLY_CLOUDY -> R.drawable.ic_cloud
    }

    private fun Int.withAlphaLocal(alpha: Int): Int = (this and 0x00FFFFFF) or (alpha shl 24)
}
