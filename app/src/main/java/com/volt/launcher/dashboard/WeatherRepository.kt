package com.volt.launcher.dashboard

import com.volt.launcher.core.config.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Locale

data class GeoLocation(
    val name: String,
    val admin: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
) {
    fun displayName(): String = listOf(name, admin, country)
        .filter { it.isNotBlank() }
        .joinToString(", ")
}

data class WeatherUiState(
    val snapshot: WeatherSnapshot? = null,
    val loading: Boolean = false,
    val error: String? = null,
    val lastUpdatedMillis: Long = 0L,
    val isCached: Boolean = false,
    val configured: Boolean = false
) {
    fun isStale(now: Long = System.currentTimeMillis()): Boolean =
        lastUpdatedMillis > 0 && now - lastUpdatedMillis > 30 * 60_000L
}

/**
 * Real weather via Open-Meteo (no API key). Offline presentation uses the last
 * successful response and clearly reports when it is cached.
 */
class WeatherRepository(
    private val settingsRepository: SettingsRepository
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _state = MutableStateFlow(WeatherUiState())
    val state: StateFlow<WeatherUiState> = _state.asStateFlow()

    init {
        val settings = settingsRepository.settings.value
        val (cache, updated) = settingsRepository.weatherCache()
        val configured = settings.weatherLat != null && settings.weatherLon != null
        if (cache.isNotBlank()) {
            WeatherParser.parse(cache, settings.weatherCity, updated).onSuccess { snapshot ->
                _state.value = WeatherUiState(
                    snapshot = snapshot,
                    lastUpdatedMillis = updated,
                    isCached = true,
                    configured = configured
                )
            }
        }
        _state.value = _state.value.copy(configured = configured)
        if (configured) refreshIfStale()
    }

    fun refreshIfStale(force: Boolean = false) {
        val settings = settingsRepository.settings.value
        val lat = settings.weatherLat
        val lon = settings.weatherLon
        if (lat == null || lon == null) {
            _state.value = _state.value.copy(
                configured = false,
                error = "No weather location configured"
            )
            return
        }
        if (_state.value.loading) return
        if (!force && _state.value.snapshot != null && !_state.value.isStale()) return
        scope.launch { fetch(lat, lon, settings.weatherCity) }
    }

    fun refresh() {
        val settings = settingsRepository.settings.value
        val lat = settings.weatherLat ?: return
        val lon = settings.weatherLon ?: return
        scope.launch { fetch(lat, lon, settings.weatherCity) }
    }

    fun onLocationChanged(city: String, latitude: Double, longitude: Double) {
        settingsRepository.update {
            it.copy(weatherCity = city, weatherLat = latitude, weatherLon = longitude)
        }
        settingsRepository.clearWeatherCache()
        _state.value = WeatherUiState(configured = true)
        scope.launch { fetch(latitude, longitude, city) }
    }

    suspend fun geocode(query: String): Result<List<GeoLocation>> = withContext(Dispatchers.IO) {
        runCatching {
            require(query.isNotBlank()) { "Enter a city name" }
            val encoded = URLEncoder.encode(query, "UTF-8")
            val url = URL(
                "https://geocoding-api.open-meteo.com/v1/search?name=$encoded" +
                    "&count=5&language=en&format=json"
            )
            val json = httpGet(url)
            val results = JSONObject(json).optJSONArray("results") ?: return@runCatching emptyList()
            (0 until results.length()).mapNotNull { index ->
                val item = results.optJSONObject(index) ?: return@mapNotNull null
                val latitude = item.optDouble("latitude", Double.NaN)
                val longitude = item.optDouble("longitude", Double.NaN)
                if (latitude.isNaN() || longitude.isNaN()) return@mapNotNull null
                GeoLocation(
                    name = item.optString("name"),
                    admin = item.optString("admin1"),
                    country = item.optString("country"),
                    latitude = latitude,
                    longitude = longitude
                )
            }
        }
    }

    private suspend fun fetch(lat: Double, lon: Double, city: String) {
        _state.value = _state.value.copy(loading = true, error = null, configured = true)
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val url = URL(
                    "https://api.open-meteo.com/v1/forecast?latitude=" +
                        String.format(Locale.US, "%.4f", lat) + "&longitude=" +
                        String.format(Locale.US, "%.4f", lon) +
                        "&current_weather=true&timezone=auto"
                )
                val raw = httpGet(url)
                val now = System.currentTimeMillis()
                val parsed = WeatherParser.parse(raw, city, now).getOrThrow()
                settingsRepository.setWeatherCache(raw, now)
                parsed
            }
        }
        result.onSuccess { snapshot ->
            _state.value = WeatherUiState(
                snapshot = snapshot,
                loading = false,
                lastUpdatedMillis = snapshot.fetchedAtMillis,
                isCached = false,
                configured = true,
                error = null
            )
        }.onFailure { error ->
            _state.value = _state.value.copy(
                loading = false,
                configured = true,
                error = error.message ?: "Weather update failed"
            )
        }
    }

    private fun httpGet(url: URL): String {
        val connection = (url.openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 12_000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "VOLT/1.0 (Android; automotive launcher)")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) error("Weather service returned HTTP $code")
            val stream = connection.inputStream
            val text = stream.bufferedReader(Charsets.UTF_8).use { reader ->
                val builder = StringBuilder()
                val buffer = CharArray(4096)
                while (true) {
                    val count = reader.read(buffer)
                    if (count < 0) break
                    builder.append(buffer, 0, count)
                    if (builder.length > 262_144) error("Weather response too large")
                }
                builder.toString()
            }
            return text
        } finally {
            connection.disconnect()
        }
    }
}
