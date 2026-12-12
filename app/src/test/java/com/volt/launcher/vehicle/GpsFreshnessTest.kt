package com.volt.launcher.vehicle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GpsFreshnessTest {

    @Test
    fun `fresh and accurate speed is accepted`() {
        assertEquals(48f, GpsFreshness.sanitizeSpeedKph(48f, 8f, 0L)!!, 0.001f)
    }

    @Test
    fun `stale speed is never presented as live`() {
        assertNull(
            GpsFreshness.sanitizeSpeedKph(
                48f, 8f, GpsFreshness.MAX_FIX_AGE_MS + 1L
            )
        )
        assertNull(GpsFreshness.sanitizeSpeedKph(48f, 8f, null))
    }

    @Test
    fun `inaccurate and implausible speed is rejected`() {
        assertNull(
            GpsFreshness.sanitizeSpeedKph(
                40f, GpsFreshness.MAX_SPEED_ACCURACY_M + 1f, 0L
            )
        )
        assertNull(GpsFreshness.sanitizeSpeedKph(400f, 5f, 0L))
        assertNull(GpsFreshness.sanitizeSpeedKph(-1f, 5f, 0L))
        assertNull(GpsFreshness.sanitizeSpeedKph(Float.NaN, 5f, 0L))
    }

    @Test
    fun `heading is normalised and stale heading is dropped`() {
        assertEquals(350f, GpsFreshness.sanitizeHeadingDegrees(-10f, 5f, 0L)!!, 0.001f)
        assertEquals(10f, GpsFreshness.sanitizeHeadingDegrees(370f, 5f, 0L)!!, 0.001f)
        assertNull(
            GpsFreshness.sanitizeHeadingDegrees(
                90f, 5f, GpsFreshness.MAX_FIX_AGE_MS + 1L
            )
        )
    }

    @Test
    fun `wild speed jumps are rejected`() {
        assertTrue(GpsFreshness.isPlausibleSpeedChange(50f, 55f, 2.0))
        assertFalse(GpsFreshness.isPlausibleSpeedChange(0f, 300f, 1.0))
        assertTrue(GpsFreshness.isPlausibleSpeedChange(null, 300f, 1.0))
    }
}
