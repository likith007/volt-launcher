package com.volt.launcher.dashboard

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherParserTest {

    private val sample = """
        {
          "latitude": 12.97,
          "longitude": 77.59,
          "current_weather": {
            "temperature": 27.4,
            "windspeed": 11.2,
            "weathercode": 2,
            "time": "2026-12-11T12:00"
          }
        }
    """.trimIndent()

    @Test
    fun `current weather is parsed from an Open Meteo response`() {
        val snapshot = WeatherParser.parse(sample, "Bengaluru", 99L).getOrThrow()
        assertEquals("Bengaluru", snapshot.city)
        assertEquals(27.4, snapshot.temperatureC, 0.001)
        assertEquals(11.2, snapshot.windKph, 0.001)
        assertEquals(WeatherKind.PARTLY_CLOUDY, snapshot.kind)
        assertEquals("Partly cloudy", snapshot.condition)
        assertEquals("2026-12-11T12:00", snapshot.observedAt)
        assertEquals(99L, snapshot.fetchedAtMillis)
    }

    @Test
    fun `metric and imperial temperatures are derived honestly`() {
        val snapshot = WeatherParser.parse(sample, "Bengaluru", 99L).getOrThrow()
        assertEquals("27°C", snapshot.temperature(true))
        assertEquals("81°F", snapshot.temperature(false))
    }

    @Test
    fun `a response without current weather fails`() {
        assertTrue(WeatherParser.parse("{}", "", 0L).isFailure)
        assertTrue(
            WeatherParser.parse("{\"current_weather\":{}}", "", 0L).isFailure
        )
    }

    @Test
    fun `missing city falls back to a neutral label`() {
        val snapshot = WeatherParser.parse(sample, "", 99L).getOrThrow()
        assertEquals("Manual location", snapshot.city)
    }

    @Test
    fun `weather codes map to the documented kinds`() {
        assertEquals(WeatherKind.CLEAR, WeatherCodes.kind(0))
        assertEquals(WeatherKind.CLOUDY, WeatherCodes.kind(3))
        assertEquals(WeatherKind.FOG, WeatherCodes.kind(45))
        assertEquals(WeatherKind.RAIN, WeatherCodes.kind(63))
        assertEquals(WeatherKind.SNOW, WeatherCodes.kind(75))
        assertEquals(WeatherKind.STORM, WeatherCodes.kind(95))
        assertEquals(WeatherKind.UNKNOWN, WeatherCodes.kind(1234))
    }
}
