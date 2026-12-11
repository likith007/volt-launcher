package com.volt.launcher.design.theme

import com.volt.launcher.core.config.AppSettings
import com.volt.launcher.core.config.AppearanceMode
import com.volt.launcher.core.config.DrivingMode
import com.volt.launcher.core.config.ThemeId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ThemeResolverTest {

    private fun calendarAt(hour: Int, minute: Int = 0): Calendar =
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

    @Test
    fun `default midnight theme is dark`() {
        val palette = ThemeResolver.resolve(AppSettings())
        assertEquals(ThemeId.MIDNIGHT_EV, palette.id)
        assertFalse(palette.isLight)
        assertEquals(0xFF080D18.toInt(), palette.background)
    }

    @Test
    fun `automatic appearance follows the clock`() {
        val settings = AppSettings(appearanceMode = AppearanceMode.AUTO)
        val day = ThemeResolver.resolve(settings, calendarAt(12))
        val night = ThemeResolver.resolve(settings, calendarAt(23))
        assertTrue(day.isLight)
        assertFalse(night.isLight)
        assertNotEquals(day.background, night.background)
    }

    @Test
    fun `explicit light mode wins for non fixed themes`() {
        val palette = ThemeResolver.resolve(
            AppSettings(themeId = ThemeId.ELECTRIC_CYAN, appearanceMode = AppearanceMode.LIGHT)
        )
        assertTrue(palette.isLight)
        assertEquals(ThemeId.ELECTRIC_CYAN, palette.id)
    }

    @Test
    fun `night vision and daylight ignore appearance mode`() {
        val nightVision = ThemeResolver.resolve(
            AppSettings(themeId = ThemeId.NIGHT_VISION, appearanceMode = AppearanceMode.LIGHT)
        )
        assertFalse(nightVision.isLight)

        val daylight = ThemeResolver.resolve(
            AppSettings(themeId = ThemeId.DAYLIGHT, appearanceMode = AppearanceMode.DARK)
        )
        assertTrue(daylight.isLight)
    }

    @Test
    fun `night driving mode dims without changing the theme identity`() {
        val normal = ThemeResolver.resolve(AppSettings(drivingMode = DrivingMode.PARK))
        val night = ThemeResolver.resolve(AppSettings(drivingMode = DrivingMode.NIGHT))
        assertEquals(normal.id, night.id)
        assertNotEquals(normal.background, night.background)
    }

    @Test
    fun `custom accent keeps the exact requested accent`() {
        val accent = 0xFF38D99B.toInt()
        val palette = ThemeResolver.resolve(
            AppSettings(themeId = ThemeId.CUSTOM, customAccent = accent)
        )
        assertEquals(ThemeId.CUSTOM, palette.id)
        assertEquals(accent, palette.accent)
        assertTrue(palette.accentSoft != palette.accent)
    }

    @Test
    fun `every catalogue palette exposes readable contrast roles`() {
        ThemeId.entries.forEach { theme ->
            val palette = ThemeCatalog.base(theme, 0xFF22D3EE.toInt())
            assertNotEquals(palette.text, palette.background)
            assertNotEquals(palette.text, palette.surface)
            assertNotEquals(palette.textSecondary, palette.text)
        }
    }
}
