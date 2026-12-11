package com.volt.launcher.dashboard

import org.json.JSONObject

enum class WeatherKind { CLEAR, PARTLY_CLOUDY, CLOUDY, FOG, RAIN, SNOW, STORM, UNKNOWN }

data class WeatherSnapshot(
    val city: String,
    val temperatureC: Double,
    val windKph: Double,
    val code: Int,
    val kind: WeatherKind,
    val condition: String,
    val observedAt: String,
    val fetchedAtMillis: Long
) {
    fun temperature(metric: Boolean): String = if (metric) {
        "${Math.round(temperatureC)}°C"
    } else {
        "${Math.round(temperatureC * 9.0 / 5.0 + 32.0)}°F"
    }
}

object WeatherCodes {
    /** WMO weather interpretation codes used by Open-Meteo. */
    fun kind(code: Int): WeatherKind = when (code) {
        0, 1 -> WeatherKind.CLEAR
        2 -> WeatherKind.PARTLY_CLOUDY
        3 -> WeatherKind.CLOUDY
        45, 48 -> WeatherKind.FOG
        51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82 -> WeatherKind.RAIN
        71, 73, 75, 77, 85, 86 -> WeatherKind.SNOW
        95, 96, 99 -> WeatherKind.STORM
        else -> WeatherKind.UNKNOWN
    }

    fun label(code: Int): String = when (kind(code)) {
        WeatherKind.CLEAR -> "Clear"
        WeatherKind.PARTLY_CLOUDY -> "Partly cloudy"
        WeatherKind.CLOUDY -> "Cloudy"
        WeatherKind.FOG -> "Fog"
        WeatherKind.RAIN -> "Rain"
        WeatherKind.SNOW -> "Snow"
        WeatherKind.STORM -> "Thunderstorm"
        WeatherKind.UNKNOWN -> "Unknown conditions"
    }
}

object WeatherParser {
    fun parse(raw: String, city: String, fetchedAtMillis: Long): Result<WeatherSnapshot> = runCatching {
        val root = JSONObject(raw)
        val current = root.optJSONObject("current_weather")
            ?: error("Response does not contain current_weather")
        val temperature = current.optDouble("temperature", Double.NaN)
        if (temperature.isNaN()) error("Missing temperature")
        val code = current.optInt("weathercode", -1)
        val wind = current.optDouble("windspeed", 0.0)
        val observed = current.optString("time", "")
        WeatherSnapshot(
            city = city.ifBlank { "Manual location" },
            temperatureC = temperature,
            windKph = wind,
            code = code,
            kind = WeatherCodes.kind(code),
            condition = WeatherCodes.label(code),
            observedAt = observed,
            fetchedAtMillis = fetchedAtMillis
        )
    }
}
