package com.volt.launcher.vehicle

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.volt.launcher.core.config.SettingsRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class GpsState(
    val permissionGranted: Boolean = false,
    val providerEnabled: Boolean = false,
    val hasFix: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val speedKph: Float? = null,
    val headingDegrees: Float? = null,
    val accuracyMeters: Float? = null,
    val fixAgeMillis: Long? = null,
    val satellitesNote: String = "",
    val tripDistanceKm: Double = 0.0,
    val tripDurationSeconds: Long = 0L,
    val error: String? = null
) {
    val hasSpeed: Boolean get() = speedKph != null
    val hasHeading: Boolean get() = headingDegrees != null
}

/**
 * Genuine GPS-only vehicle telemetry. Every displayed value is labelled as GPS.
 * A zero-speed GPS reading is never interpreted as "parked".
 */
class LocationRepository(
    private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    private val locationManager = context.getSystemService(LocationManager::class.java)
    private val tracker = TripTracker()
    private var listener: LocationListener? = null
    private var lastPersistAt = 0L
    private var lastFixAt = 0L

    private val _state = MutableStateFlow(GpsState())
    val state: StateFlow<GpsState> = _state.asStateFlow()

    init {
        val stored = settingsRepository.tripState()
        tracker.restore(stored.first, stored.second)
        _state.value = _state.value.copy(
            permissionGranted = hasPermission(),
            providerEnabled = isProviderEnabled(),
            tripDistanceKm = tracker.distanceMeters / 1000.0,
            tripDurationSeconds = stored.third
        )
    }

    fun hasPermission(): Boolean = ContextCompat.checkSelfPermission(
        context, Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    fun isProviderEnabled(): Boolean = runCatching {
        locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true
    }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    fun start() {
        if (!hasPermission()) {
            _state.value = _state.value.copy(
                permissionGranted = false,
                providerEnabled = isProviderEnabled(),
                hasFix = false,
                error = "Location permission has not been granted"
            )
            return
        }
        if (listener != null) return
        if (!isProviderEnabled()) {
            _state.value = _state.value.copy(
                permissionGranted = true,
                providerEnabled = false,
                hasFix = false,
                error = "GPS is disabled in system settings"
            )
            return
        }
        val newListener = object : LocationListener {
            override fun onLocationChanged(location: Location) = handleLocation(location)
            override fun onProviderEnabled(provider: String) {
                _state.value = _state.value.copy(providerEnabled = true, error = null)
            }

            override fun onProviderDisabled(provider: String) {
                _state.value = _state.value.copy(
                    providerEnabled = false,
                    hasFix = false,
                    error = "GPS provider was disabled"
                )
            }

            @Deprecated("Deprecated in API 29")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
        }
        runCatching {
            locationManager?.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                1000L,
                1f,
                newListener,
                Looper.getMainLooper()
            )
            listener = newListener
            _state.value = _state.value.copy(permissionGranted = true, providerEnabled = true)
            val lastKnown = locationManager?.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            if (lastKnown != null && System.currentTimeMillis() - lastKnown.time < 5 * 60_000L) {
                handleLocation(lastKnown)
            }
        }.onFailure {
            listener = null
            _state.value = _state.value.copy(
                permissionGranted = true,
                error = it.message ?: "Could not start GPS updates"
            )
        }
    }

    fun stop() {
        listener?.let { locationManager?.removeUpdates(it) }
        listener = null
        persistTrip()
    }

    fun resetTrip() {
        tracker.reset()
        lastPersistAt = 0L
        settingsRepository.saveTripState(0.0, 0L, 0L)
        _state.value = _state.value.copy(tripDistanceKm = 0.0, tripDurationSeconds = 0L)
    }

    fun tripSnapshot(): Triple<Double, Long, Long> = Triple(
        tracker.distanceMeters / 1000.0,
        System.currentTimeMillis(),
        tracker.startedAtMillis
    )

    private fun handleLocation(location: Location) {
        val now = System.currentTimeMillis()
        val age = now - location.time
        val accuracy = if (location.hasAccuracy()) location.accuracy else -1f
        val speedValid = location.hasSpeed() &&
            location.speed >= 0f &&
            location.speed <= 100f &&
            (accuracy <= 0f || accuracy <= 100f)
        val speedKph = if (speedValid) {
            GeoMath.metersPerSecondToKph(location.speed).takeIf { it <= 400f }
        } else {
            null
        }
        val heading = if (location.hasBearing()) {
            ((location.bearing % 360f) + 360f) % 360f
        } else {
            null
        }
        val changed = accuracy > 0f && tracker.addFix(
            location.latitude, location.longitude, accuracy, location.time
        )
        if (changed && now - lastPersistAt > 15_000L) {
            persistTrip()
            lastPersistAt = now
        }
        lastFixAt = location.time
        _state.value = GpsState(
            permissionGranted = hasPermission(),
            providerEnabled = isProviderEnabled(),
            hasFix = true,
            latitude = location.latitude,
            longitude = location.longitude,
            speedKph = speedKph,
            headingDegrees = heading,
            accuracyMeters = accuracy.takeIf { it > 0f },
            fixAgeMillis = age.coerceAtLeast(0L),
            satellitesNote = if (accuracy > 0f) "Accuracy ±${accuracy.toInt()} m" else "",
            tripDistanceKm = tracker.distanceMeters / 1000.0,
            tripDurationSeconds = if (tracker.startedAtMillis > 0L) {
                ((now - tracker.startedAtMillis) / 1000L).coerceAtLeast(0L)
            } else {
                0L
            },
            error = if (age > 30_000L) "Last GPS fix is stale (${age / 1000}s old)" else null
        )
    }

    private fun persistTrip() {
        if (tracker.distanceMeters <= 0.0 && tracker.startedAtMillis == 0L) return
        settingsRepository.saveTripState(
            tracker.distanceMeters / 1000.0,
            if (tracker.startedAtMillis > 0L) {
                ((System.currentTimeMillis() - tracker.startedAtMillis) / 1000L)
                    .coerceAtLeast(0L)
            } else {
                0L
            },
            tracker.startedAtMillis
        )
    }
}
