package com.volt.launcher.core.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCodecTest {

    @Test
    fun `round trip preserves user configuration`() {
        val original = AppSettings(
            themeId = ThemeId.DEEP_PURPLE,
            appearanceMode = AppearanceMode.LIGHT,
            customAccent = 0xFF22D3EE.toInt(),
            rhd = true,
            drivingMode = DrivingMode.NIGHT,
            focusEnabled = true,
            reduceMotion = true,
            screensaverEnabled = false,
            screensaverTimeoutSec = 300,
            dock = listOf("com.a", "com.b"),
            favorites = setOf("com.a"),
            hiddenApps = setOf("com.hidden"),
            preferredNav = "com.google.android.apps.maps",
            preferredMediaPlayer = "com.spotify.music",
            homeDestination = "12 Example Street",
            metricUnits = false,
            weatherCity = "Bengaluru",
            weatherLat = 12.9716,
            weatherLon = 77.5946,
            appSort = AppSort.RECENT,
            lastScreen = "media",
            launchCounts = mapOf("com.a" to 4),
            recents = listOf("com.a", "com.b"),
            obdDeviceAddress = "AA:BB:CC:DD:EE:FF",
            obdDeviceName = "OBDII",
            obdAutoReconnect = false,
            lastTripKm = 12.5,
            lastTripSeconds = 600,
            lastTripStartedAt = 123456L
        )
        val restored = SettingsCodec.decode(SettingsCodec.encode(original))

        assertEquals(original.themeId, restored.themeId)
        assertEquals(original.appearanceMode, restored.appearanceMode)
        assertEquals(original.customAccent, restored.customAccent)
        assertTrue(restored.rhd)
        assertEquals(DrivingMode.NIGHT, restored.drivingMode)
        assertTrue(restored.focusEnabled)
        assertTrue(restored.reduceMotion)
        assertFalse(restored.screensaverEnabled)
        assertEquals(300, restored.screensaverTimeoutSec)
        assertEquals(listOf("com.a", "com.b"), restored.dock)
        assertEquals(setOf("com.a"), restored.favorites)
        assertEquals(setOf("com.hidden"), restored.hiddenApps)
        assertEquals("com.google.android.apps.maps", restored.preferredNav)
        assertEquals("com.spotify.music", restored.preferredMediaPlayer)
        assertEquals("12 Example Street", restored.homeDestination)
        assertFalse(restored.metricUnits)
        assertEquals("Bengaluru", restored.weatherCity)
        assertEquals(12.9716, restored.weatherLat!!, 0.0001)
        assertEquals(AppSort.RECENT, restored.appSort)
        assertEquals("media", restored.lastScreen)
        assertEquals(4, restored.launchCounts["com.a"])
        assertEquals(listOf("com.a", "com.b"), restored.recents)
        assertEquals("AA:BB:CC:DD:EE:FF", restored.obdDeviceAddress)
        assertFalse(restored.obdAutoReconnect)
        assertEquals(12.5, restored.lastTripKm, 0.0001)
        assertEquals(600L, restored.lastTripSeconds)
        assertEquals(123456L, restored.lastTripStartedAt)
    }

    @Test
    fun `sanitized settings repair duplicates and out of range values`() {
        val dirty = AppSettings(
            widgetOrder = listOf(WidgetId.MEDIA, WidgetId.MEDIA, "unknown"),
            widgetVisibility = setOf(WidgetId.MEDIA),
            dock = List(12) { "com.app$it" },
            screensaverTimeoutSec = 5
        ).sanitized()

        assertEquals(WidgetId.MEDIA, dirty.widgetOrder.first())
        assertEquals(dirty.widgetOrder.distinct(), dirty.widgetOrder)
        assertEquals(WidgetId.all.toSet(), dirty.widgetOrder.toSet())
        assertTrue("unknown" !in dirty.widgetOrder)
        assertEquals(8, dirty.dock.size)
        assertEquals(8, dirty.dock.distinct().size)
        assertEquals(30, dirty.screensaverTimeoutSec)
    }

    @Test
    fun `empty widget visibility falls back to every widget`() {
        val sanitized = AppSettings(widgetVisibility = emptySet()).sanitized()
        assertEquals(WidgetId.all.toSet(), sanitized.widgetVisibility)
    }

    @Test
    fun `malformed and unknown values decode safely`() {
        assertEquals(AppSettings(), SettingsCodec.decode(null))
        assertEquals(AppSettings(), SettingsCodec.decode("not-json"))
        assertEquals(ThemeId.MIDNIGHT_EV, SettingsCodec.decode("{\"theme\":\"NOPE\"}").themeId)
        assertEquals(
            AppearanceMode.DARK,
            SettingsCodec.decode("{\"appearance\":\"NOPE\"}").appearanceMode
        )
    }

    @Test
    fun `ordered widgets only includes visible entries`() {
        val settings = AppSettings(
            widgetOrder = listOf(WidgetId.MEDIA, WidgetId.CLOCK, WidgetId.WEATHER),
            widgetVisibility = setOf(WidgetId.CLOCK, WidgetId.WEATHER)
        )
        assertEquals(listOf(WidgetId.CLOCK, WidgetId.WEATHER), settings.orderedVisibleWidgets())
    }
}
