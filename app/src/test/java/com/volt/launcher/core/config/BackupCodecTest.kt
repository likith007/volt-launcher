package com.volt.launcher.core.config

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    @Test
    fun `export and parse round trip settings`() {
        val original = AppSettings(
            themeId = ThemeId.GRAPHITE,
            rhd = true,
            dock = listOf("com.example.one"),
            preferredNav = "com.waze",
            metricUnits = false,
            weatherCity = "Pune",
            weatherLat = 18.52,
            weatherLon = 73.85,
            mockTelemetry = true
        )
        val raw = BackupCodec.export(original, "1.0.0", 42L)
        val parsed = BackupCodec.parse(raw).getOrThrow()

        assertEquals(ThemeId.GRAPHITE, parsed.themeId)
        assertTrue(parsed.rhd)
        assertEquals(listOf("com.example.one"), parsed.dock)
        assertEquals("com.waze", parsed.preferredNav)
        assertFalse(parsed.metricUnits)
        assertEquals(18.52, parsed.weatherLat!!, 0.001)
        assertEquals("1.0.0", JSONObject(raw).optString("appVersion"))
        assertEquals(42L, JSONObject(raw).optLong("exportedAt"))
        // Debug-only telemetry is never portable.
        assertFalse(parsed.mockTelemetry)
        assertFalse(JSONObject(raw).getJSONObject("settings").optBoolean("mockTelemetry", true))
    }

    @Test
    fun `foreign file is rejected`() {
        val result = BackupCodec.parse("{\"format\":\"something-else\"}")
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()!!.message!!.contains("Not a VOLT backup"))
    }

    @Test
    fun `newer schema is rejected`() {
        val raw = JSONObject()
            .put("format", BackupCodec.FORMAT)
            .put("schema", BackupCodec.CURRENT_SCHEMA + 1)
            .put("settings", JSONObject())
            .toString()
        val result = BackupCodec.parse(raw)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()!!.message!!.contains("newer VOLT"))
    }

    @Test
    fun `empty and missing settings are rejected`() {
        assertTrue(BackupCodec.parse("").isFailure)
        assertTrue(
            BackupCodec.parse(
                JSONObject()
                    .put("format", BackupCodec.FORMAT)
                    .put("schema", 1)
                    .toString()
            ).isFailure
        )
    }
}
