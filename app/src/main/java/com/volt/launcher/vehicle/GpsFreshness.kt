package com.volt.launcher.vehicle

import kotlin.math.abs

/**
 * Freshness and plausibility rules for GPS-derived telemetry. These are pure so
 * they can be unit tested without a device. The golden rule is that a stale fix
 * must never be presented as live speed or heading.
 */
object GpsFreshness {
    /** A fix older than this is treated as stale and its live values are hidden. */
    const val MAX_FIX_AGE_MS = 15_000L

    /** GPS speed is only trusted when the fix is reasonably accurate. */
    const val MAX_SPEED_ACCURACY_M = 40f

    /** Heading is more sensitive, so it is held to a similar but explicit limit. */
    const val MAX_HEADING_ACCURACY_M = 60f

    /** No road-legal K2501 installation should report more than this. */
    const val MAX_SPEED_KPH = 350f

    /** Reject jumps that would require more than this acceleration. */
    const val MAX_SPEED_CHANGE_KPH_PER_SECOND = 55f

    fun isFresh(ageMillis: Long?): Boolean =
        ageMillis != null && ageMillis in 0..MAX_FIX_AGE_MS

    /**
     * @param rawKph raw GPS speed converted to km/h, or null when absent
     * @param accuracyMeters reported accuracy, or a non-positive value when unknown
     * @param ageMillis age of the fix
     */
    fun sanitizeSpeedKph(rawKph: Float?, accuracyMeters: Float, ageMillis: Long?): Float? {
        if (rawKph == null || !rawKph.isFinite()) return null
        if (!isFresh(ageMillis)) return null
        if (rawKph < 0f || rawKph > MAX_SPEED_KPH) return null
        if (accuracyMeters > 0f && accuracyMeters > MAX_SPEED_ACCURACY_M) return null
        return rawKph
    }

    fun sanitizeHeadingDegrees(rawDegrees: Float?, accuracyMeters: Float, ageMillis: Long?): Float? {
        if (rawDegrees == null || !rawDegrees.isFinite()) return null
        if (!isFresh(ageMillis)) return null
        if (accuracyMeters > 0f && accuracyMeters > MAX_HEADING_ACCURACY_M) return null
        return ((rawDegrees % 360f) + 360f) % 360f
    }

    /**
     * Rejects physically implausible speed jumps. The generous floor avoids
     * discarding genuine readings when two fixes arrive very close together.
     */
    fun isPlausibleSpeedChange(
        previousKph: Float?,
        nextKph: Float,
        elapsedSeconds: Double
    ): Boolean {
        if (previousKph == null) return true
        if (!nextKph.isFinite()) return false
        if (elapsedSeconds <= 0.0) return true
        val allowed = maxOf(20.0, MAX_SPEED_CHANGE_KPH_PER_SECOND * elapsedSeconds)
        return abs(nextKph - previousKph) <= allowed
    }
}
