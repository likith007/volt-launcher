package com.volt.launcher.vehicle

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object GeoMath {
    private const val EARTH_RADIUS_M = 6_371_000.0

    fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        return 2 * EARTH_RADIUS_M * atan2(sqrt(a), sqrt(1 - a.coerceIn(0.0, 1.0)))
    }

    fun metersPerSecondToKph(mps: Float): Float = mps * 3.6f

    fun isValidLatitude(value: Double): Boolean = value in -90.0..90.0

    fun isValidLongitude(value: Double): Boolean = value in -180.0..180.0
}

/**
 * Accumulates a genuine GPS-derived trip. Fixes that are too inaccurate, too close
 * together, or physically implausible are ignored instead of fabricating distance.
 */
class TripTracker(
    private val maxAccuracyMeters: Float = 60f,
    private val minimumSegmentMeters: Double = 3.0,
    private val maxPlausibleSpeedMps: Double = 90.0
) {
    var distanceMeters: Double = 0.0
        private set
    var startedAtMillis: Long = 0L
        private set
    private var lastLat: Double? = null
    private var lastLon: Double? = null
    private var lastFixAtMillis: Long = 0L

    fun restore(distanceMeters: Double, startedAtMillis: Long) {
        this.distanceMeters = distanceMeters.coerceAtLeast(0.0)
        this.startedAtMillis = startedAtMillis.coerceAtLeast(0L)
    }

    fun reset(now: Long = System.currentTimeMillis()) {
        distanceMeters = 0.0
        startedAtMillis = now
        lastLat = null
        lastLon = null
        lastFixAtMillis = 0L
    }

    /** @return true when the trip distance changed. */
    fun addFix(
        lat: Double,
        lon: Double,
        accuracyMeters: Float,
        timestampMillis: Long
    ): Boolean {
        if (!GeoMath.isValidLatitude(lat) || !GeoMath.isValidLongitude(lon)) return false
        if (accuracyMeters <= 0f || accuracyMeters > maxAccuracyMeters) return false
        if (startedAtMillis == 0L) startedAtMillis = timestampMillis

        val previousLat = lastLat
        val previousLon = lastLon
        if (previousLat == null || previousLon == null) {
            lastLat = lat
            lastLon = lon
            lastFixAtMillis = timestampMillis
            return false
        }

        val elapsedSeconds = (timestampMillis - lastFixAtMillis) / 1000.0
        if (elapsedSeconds < 1.0) return false

        val segment = GeoMath.distanceMeters(previousLat, previousLon, lat, lon)
        if (segment < minimumSegmentMeters) {
            lastFixAtMillis = timestampMillis
            return false
        }
        val impliedSpeed = segment / elapsedSeconds
        if (impliedSpeed > maxPlausibleSpeedMps) {
            // GPS jump: resynchronise rather than adding phantom distance.
            lastLat = lat
            lastLon = lon
            lastFixAtMillis = timestampMillis
            return false
        }
        distanceMeters += segment
        lastLat = lat
        lastLon = lon
        lastFixAtMillis = timestampMillis
        return true
    }

    fun durationSeconds(now: Long): Long {
        if (startedAtMillis <= 0L) return 0L
        return ((now - startedAtMillis) / 1000L).coerceAtLeast(0L)
    }
}
