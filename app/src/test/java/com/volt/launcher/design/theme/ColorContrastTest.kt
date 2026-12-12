package com.volt.launcher.design.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorContrastTest {

    @Test
    fun `black on white is the maximum ratio`() {
        assertEquals(21.0, ColorContrast.ratio(0xFF000000.toInt(), 0xFFFFFFFF.toInt()), 0.01)
    }

    @Test
    fun `identical colours have no contrast`() {
        assertEquals(1.0, ColorContrast.ratio(0xFF258BFF.toInt(), 0xFF258BFF.toInt()), 0.001)
    }

    @Test
    fun `readability threshold is enforced`() {
        assertTrue(ColorContrast.isReadable(0xFFFFFFFF.toInt(), 0xFF000000.toInt()))
        assertFalse(ColorContrast.isReadable(0xFF777777.toInt(), 0xFF888888.toInt()))
    }

    @Test
    fun `best text colour flips for light fills`() {
        assertEquals(
            0xFF000000.toInt(),
            ColorContrast.bestTextColor(0xFFFFFFFF.toInt())
        )
        assertEquals(
            0xFFFFFFFF.toInt(),
            ColorContrast.bestTextColor(0xFF000000.toInt())
        )
    }
}
