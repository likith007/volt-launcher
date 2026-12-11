package com.volt.launcher.vehicle

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TripTrackerTest {

    @Test
    fun `haversine distance is plausible for one degree of latitude`() {
        val distance = GeoMath.distanceMeters(0.0, 0.0, 1.0, 0.0)
        assertEquals(111_195.0, distance, 500.0)
    }

    @Test
    fun `speed conversion is genuine kph`() {
        assertEquals(36f, GeoMath.metersPerSecondToKph(10f), 0.001f)
    }

    @Test
    fun `valid coordinates are enforced`() {
        assertTrue(GeoMath.isValidLatitude(12.9))
        assertTrue(GeoMath.isValidLongitude(77.5))
        assertFalse(GeoMath.isValidLatitude(91.0))
        assertFalse(GeoMath.isValidLongitude(-181.0))
    }

    @Test
    fun `trip adds a plausible segment and starts its timer`() {
        val tracker = TripTracker()
        assertFalse(tracker.addFix(12.9716, 77.5946, 5f, 1_000L))
        assertEquals(1_000L, tracker.startedAtMillis)
        val added = tracker.addFix(12.9726, 77.5946, 5f, 11_000L)
        assertTrue(added)
        assertTrue(tracker.distanceMeters > 100.0)
        assertTrue(tracker.distanceMeters < 125.0)
        assertEquals(10L, tracker.durationSeconds(11_000L))
    }

    @Test
    fun `inaccurate fixes are ignored`() {
        val tracker = TripTracker()
        tracker.addFix(12.9716, 77.5946, 5f, 1_000L)
        assertFalse(tracker.addFix(12.9726, 77.5946, 500f, 11_000L))
        assertEquals(0.0, tracker.distanceMeters, 0.0001)
    }

    @Test
    fun `implausible jumps resynchronise instead of adding distance`() {
        val tracker = TripTracker()
        tracker.addFix(12.9716, 77.5946, 5f, 1_000L)
        assertFalse(tracker.addFix(13.9716, 77.5946, 5f, 2_000L))
        assertEquals(0.0, tracker.distanceMeters, 0.0001)
    }

    @Test
    fun `segments shorter than one second are ignored`() {
        val tracker = TripTracker()
        tracker.addFix(12.9716, 77.5946, 5f, 1_000L)
        assertFalse(tracker.addFix(12.9726, 77.5946, 5f, 1_500L))
        assertEquals(0.0, tracker.distanceMeters, 0.0001)
    }

    @Test
    fun `restore and reset behave deterministically`() {
        val tracker = TripTracker()
        tracker.restore(42.5, 9_000L)
        assertEquals(42.5, tracker.distanceMeters, 0.0001)
        assertEquals(9_000L, tracker.startedAtMillis)
        tracker.reset(now = 20_000L)
        assertEquals(0.0, tracker.distanceMeters, 0.0001)
        assertEquals(20_000L, tracker.startedAtMillis)
    }
}
