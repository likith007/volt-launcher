package com.volt.launcher.core.config

import org.json.JSONArray
import org.json.JSONObject

enum class ThemeId(val label: String) {
    MIDNIGHT_EV("Midnight EV"),
    DAYLIGHT("Daylight High-Contrast"),
    NIGHT_VISION("Night Vision"),
    ELECTRIC_CYAN("Electric Cyan"),
    GRAPHITE("Graphite"),
    DEEP_PURPLE("Deep Purple"),
    AURORA("Aurora Green"),
    CUSTOM("Custom Accent");

    companion object {
        fun from(raw: String?): ThemeId =
            entries.firstOrNull { it.name == raw } ?: MIDNIGHT_EV
    }
}

enum class AppearanceMode(val label: String) {
    AUTO("Automatic (time)"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun from(raw: String?): AppearanceMode =
            entries.firstOrNull { it.name == raw } ?: DARK
    }
}

enum class DrivingMode(val label: String, val description: String) {
    PARK("Park", "Full cockpit with every card"),
    DRIVE("Drive", "Hides the information panel to reduce clutter"),
    NIGHT("Night", "Dimmed, low-glare palette"),
    PASSENGER("Passenger", "Full cockpit with an expanded media card"),
    MINIMAL("Minimal", "Clock, media and return control only");

    companion object {
        fun from(raw: String?): DrivingMode =
            entries.firstOrNull { it.name == raw } ?: PARK
    }
}

enum class AppSort(val label: String) {
    ALPHABETICAL("A–Z"),
    USAGE("Most used"),
    RECENT("Recently launched");

    companion object {
        fun from(raw: String?): AppSort =
            entries.firstOrNull { it.name == raw } ?: ALPHABETICAL
    }
}

object WidgetId {
    const val CLOCK = "clock"
    const val MEDIA = "media"
    const val NAVIGATION = "navigation"
    const val VEHICLE = "vehicle"
    const val WEATHER = "weather"
    const val DOCK = "dock"
    const val QUICK_ACTIONS = "quick_actions"
    const val CONNECTIVITY = "connectivity"

    val all: List<String> = listOf(
        CLOCK, MEDIA, NAVIGATION, VEHICLE, WEATHER, DOCK, QUICK_ACTIONS, CONNECTIVITY
    )

    val labels: Map<String, String> = mapOf(
        CLOCK to "Clock and date",
        MEDIA to "Media player",
        NAVIGATION to "Navigation shortcut",
        VEHICLE to "Vehicle / GPS",
        WEATHER to "Weather",
        DOCK to "Application dock",
        QUICK_ACTIONS to "Quick actions",
        CONNECTIVITY to "Connectivity"
    )
}

data class AppSettings(
    val themeId: ThemeId = ThemeId.MIDNIGHT_EV,
    val appearanceMode: AppearanceMode = AppearanceMode.DARK,
    val customAccent: Int = 0xFF258BFF.toInt(),
    val rhd: Boolean = false,
    val drivingMode: DrivingMode = DrivingMode.PARK,
    val focusEnabled: Boolean = false,
    val reduceMotion: Boolean = false,
    val screensaverEnabled: Boolean = true,
    val screensaverTimeoutSec: Int = 120,
    val widgetVisibility: Set<String> = WidgetId.all.toSet(),
    val widgetOrder: List<String> = WidgetId.all,
    val dock: List<String> = emptyList(),
    val favorites: Set<String> = emptySet(),
    val hiddenApps: Set<String> = emptySet(),
    val preferredNav: String? = null,
    val preferredMediaPlayer: String? = null,
    val homeDestination: String = "",
    val metricUnits: Boolean = true,
    val weatherCity: String = "",
    val weatherLat: Double? = null,
    val weatherLon: Double? = null,
    val appSort: AppSort = AppSort.ALPHABETICAL,
    val lastScreen: String = "home",
    val launchCounts: Map<String, Int> = emptyMap(),
    val recents: List<String> = emptyList(),
    val obdDeviceAddress: String = "",
    val obdDeviceName: String = "",
    val obdAutoReconnect: Boolean = true,
    val mockTelemetry: Boolean = false,
    val lastTripKm: Double = 0.0,
    val lastTripSeconds: Long = 0L,
    val lastTripStartedAt: Long = 0L
) {
    fun isWidgetVisible(id: String): Boolean = id in widgetVisibility

    fun orderedVisibleWidgets(): List<String> = widgetOrder.filter { it in widgetVisibility }

    fun sanitized(): AppSettings {
        val (order, visible) = DashboardLayoutPolicy.normalize(
            order = widgetOrder,
            visibility = widgetVisibility,
            known = WidgetId.all
        )
        val uniqueDock = dock.distinct().take(8)
        val uniqueRecents = recents.distinct().take(12)
        val counts = launchCounts.filterValues { it > 0 }
        return copy(
            widgetOrder = order,
            widgetVisibility = visible,
            dock = uniqueDock,
            recents = uniqueRecents,
            launchCounts = counts,
            screensaverTimeoutSec = screensaverTimeoutSec.coerceIn(30, 1800)
        )
    }
}

/**
 * Pure JSON codec for persisted settings. Kept free of Android APIs so it can be
 * unit tested on the JVM and reused by the backup/restore path.
 */
object SettingsCodec {
    private const val SCHEMA = 1

    fun encode(settings: AppSettings): String {
        val o = JSONObject()
        o.put("schema", SCHEMA)
        o.put("theme", settings.themeId.name)
        o.put("appearance", settings.appearanceMode.name)
        o.put("accent", settings.customAccent)
        o.put("rhd", settings.rhd)
        o.put("drivingMode", settings.drivingMode.name)
        o.put("focus", settings.focusEnabled)
        o.put("reduceMotion", settings.reduceMotion)
        o.put("screensaver", settings.screensaverEnabled)
        o.put("screensaverTimeout", settings.screensaverTimeoutSec)
        o.put("widgets", JSONArray(settings.widgetOrder))
        o.put("widgetVisibility", JSONArray(settings.widgetVisibility.toList()))
        o.put("dock", JSONArray(settings.dock))
        o.put("favorites", JSONArray(settings.favorites.toList()))
        o.put("hiddenApps", JSONArray(settings.hiddenApps.toList()))
        settings.preferredNav?.let { o.put("preferredNav", it) }
        settings.preferredMediaPlayer?.let { o.put("preferredMedia", it) }
        o.put("homeDestination", settings.homeDestination)
        o.put("metricUnits", settings.metricUnits)
        o.put("weatherCity", settings.weatherCity)
        settings.weatherLat?.let { o.put("weatherLat", it) }
        settings.weatherLon?.let { o.put("weatherLon", it) }
        o.put("appSort", settings.appSort.name)
        o.put("lastScreen", settings.lastScreen)
        val counts = JSONObject()
        settings.launchCounts.forEach { (k, v) -> counts.put(k, v) }
        o.put("launchCounts", counts)
        o.put("recents", JSONArray(settings.recents))
        o.put("obdAddress", settings.obdDeviceAddress)
        o.put("obdName", settings.obdDeviceName)
        o.put("obdAutoReconnect", settings.obdAutoReconnect)
        o.put("mockTelemetry", settings.mockTelemetry)
        o.put("tripKm", settings.lastTripKm)
        o.put("tripSeconds", settings.lastTripSeconds)
        o.put("tripStartedAt", settings.lastTripStartedAt)
        return o.toString()
    }

    fun decode(raw: String?): AppSettings = runCatching {
        if (raw.isNullOrBlank()) return AppSettings()
        val o = JSONObject(raw)
        if (o.optInt("schema", 0) > SCHEMA) return AppSettings()
        AppSettings(
            themeId = ThemeId.from(o.optString("theme")),
            appearanceMode = AppearanceMode.from(o.optString("appearance")),
            customAccent = o.optInt("accent", 0xFF258BFF.toInt()),
            rhd = o.optBoolean("rhd", false),
            drivingMode = DrivingMode.from(o.optString("drivingMode")),
            focusEnabled = o.optBoolean("focus", false),
            reduceMotion = o.optBoolean("reduceMotion", false),
            screensaverEnabled = o.optBoolean("screensaver", true),
            screensaverTimeoutSec = o.optInt("screensaverTimeout", 120),
            widgetVisibility = o.optJSONArray("widgetVisibility").toStringSet(),
            widgetOrder = o.optJSONArray("widgets")?.toStringList() ?: WidgetId.all,
            dock = o.optJSONArray("dock")?.toStringList() ?: emptyList(),
            favorites = o.optJSONArray("favorites").toStringSet(),
            hiddenApps = o.optJSONArray("hiddenApps").toStringSet(),
            preferredNav = o.optString("preferredNav").takeIf { it.isNotBlank() },
            preferredMediaPlayer = o.optString("preferredMedia").takeIf { it.isNotBlank() },
            homeDestination = o.optString("homeDestination"),
            metricUnits = o.optBoolean("metricUnits", true),
            weatherCity = o.optString("weatherCity"),
            weatherLat = if (o.has("weatherLat")) o.optDouble("weatherLat") else null,
            weatherLon = if (o.has("weatherLon")) o.optDouble("weatherLon") else null,
            appSort = AppSort.from(o.optString("appSort")),
            lastScreen = o.optString("lastScreen", "home"),
            launchCounts = o.optJSONObject("launchCounts").toStringIntMap(),
            recents = o.optJSONArray("recents")?.toStringList() ?: emptyList(),
            obdDeviceAddress = o.optString("obdAddress"),
            obdDeviceName = o.optString("obdName"),
            obdAutoReconnect = o.optBoolean("obdAutoReconnect", true),
            mockTelemetry = o.optBoolean("mockTelemetry", false),
            lastTripKm = o.optDouble("tripKm", 0.0),
            lastTripSeconds = o.optLong("tripSeconds", 0L),
            lastTripStartedAt = o.optLong("tripStartedAt", 0L)
        ).sanitized()
    }.getOrElse { AppSettings() }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return (0 until length()).mapNotNull { i ->
            optString(i, "").takeIf { it.isNotBlank() }
        }
    }

    private fun JSONArray?.toStringSet(): Set<String> = toStringList().toSet()

    private fun JSONObject?.toStringIntMap(): Map<String, Int> {
        if (this == null) return emptyMap()
        val map = HashMap<String, Int>()
        keys().forEach { key ->
            val value = optInt(key, 0)
            if (value > 0) map[key] = value
        }
        return map
    }
}
