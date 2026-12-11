package com.volt.launcher.core.config

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Single source of truth for user configuration. Persisted atomically as one JSON
 * document so backup/restore can reuse the exact same schema.
 */
class SettingsRepository(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("volt_settings", Context.MODE_PRIVATE)

    private val lock = Any()
    private val _settings = MutableStateFlow(
        SettingsCodec.decode(prefs.getString(KEY_SETTINGS, null))
    )

    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun update(transform: (AppSettings) -> AppSettings) {
        synchronized(lock) {
            val next = transform(_settings.value).sanitized()
            _settings.value = next
            prefs.edit().putString(KEY_SETTINGS, SettingsCodec.encode(next)).apply()
        }
    }

    fun replaceAll(next: AppSettings) {
        synchronized(lock) {
            val sanitized = next.sanitized()
            _settings.value = sanitized
            prefs.edit().putString(KEY_SETTINGS, SettingsCodec.encode(sanitized)).apply()
        }
    }

    fun recordLaunch(packageName: String) {
        update { current ->
            val counts = current.launchCounts.toMutableMap()
            counts[packageName] = (counts[packageName] ?: 0) + 1
            val recents = (listOf(packageName) + current.recents)
                .distinct()
                .take(12)
            current.copy(launchCounts = counts, recents = recents)
        }
    }

    fun setWeatherCache(json: String, updatedAt: Long) {
        prefs.edit()
            .putString(KEY_WEATHER_CACHE, json)
            .putLong(KEY_WEATHER_UPDATED, updatedAt)
            .apply()
    }

    fun weatherCache(): Pair<String, Long> = Pair(
        prefs.getString(KEY_WEATHER_CACHE, "") ?: "",
        prefs.getLong(KEY_WEATHER_UPDATED, 0L)
    )

    fun clearWeatherCache() {
        prefs.edit().remove(KEY_WEATHER_CACHE).remove(KEY_WEATHER_UPDATED).apply()
    }

    fun saveTripState(distanceKm: Double, durationSeconds: Long, startedAtMillis: Long) {
        prefs.edit()
            .putLong(KEY_TRIP_KM, java.lang.Double.doubleToRawLongBits(distanceKm))
            .putLong(KEY_TRIP_SECONDS, durationSeconds)
            .putLong(KEY_TRIP_STARTED, startedAtMillis)
            .apply()
    }

    /** @return Triple(distanceKm, startedAtMillis, savedDurationSeconds). */
    fun tripState(): Triple<Double, Long, Long> {
        val km = java.lang.Double.longBitsToDouble(prefs.getLong(KEY_TRIP_KM, 0L))
        val started = prefs.getLong(KEY_TRIP_STARTED, 0L)
        val seconds = prefs.getLong(KEY_TRIP_SECONDS, 0L)
        return Triple(km.takeIf { it.isFinite() } ?: 0.0, started, seconds)
    }

    companion object {
        private const val KEY_SETTINGS = "settings_json_v1"
        private const val KEY_WEATHER_CACHE = "weather_cache_v1"
        private const val KEY_WEATHER_UPDATED = "weather_updated_v1"
        private const val KEY_TRIP_KM = "trip_km_v1"
        private const val KEY_TRIP_SECONDS = "trip_seconds_v1"
        private const val KEY_TRIP_STARTED = "trip_started_v1"
    }
}
