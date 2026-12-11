package com.volt.launcher.vehicle

import android.os.Build
import com.volt.launcher.BuildConfig
import com.volt.launcher.core.common.Capability
import com.volt.launcher.core.common.Signal
import com.volt.launcher.core.config.AppSettings

data class VehicleSpeed(val kph: Double, val source: String)

interface VehicleProvider {
    val providerName: String
    fun capabilities(): List<Capability>
    fun speedKph(): Signal<VehicleSpeed>
    fun illumination(): Signal<Boolean>
    fun reverseGear(): Signal<Boolean>
    fun ignition(): Signal<Boolean>
    fun fuelLevelPercent(): Signal<Double>
    fun canBusStatus(): Signal<String>
}

/** Default provider: only genuine Android APIs. Speed is explicitly GPS-derived. */
class StandardAndroidVehicleProvider(
    private val locationRepository: LocationRepository
) : VehicleProvider {
    override val providerName: String = "Standard Android"

    override fun capabilities(): List<Capability> = listOf(
        Capability(
            "gps_speed", "GPS speed", true, "LocationManager.GPS_PROVIDER",
            "Speed is shown only when the GPS fix reports a valid speed"
        ),
        Capability(
            "illumination", "Headlight / illumination", false, "No verified Android API",
            "No standard Android API exposes the headlight state"
        ),
        Capability(
            "reverse", "Reverse gear", false, "No verified Android API",
            "Stock reverse-camera behaviour is preserved"
        ),
        Capability(
            "ignition", "Ignition state", false, "No verified Android API",
            "Stock sleep/wake behaviour is preserved"
        ),
        Capability(
            "can", "CAN bus", false, "No verified vendor interface",
            "See docs/K2501_INTEGRATION.md"
        )
    )

    override fun speedKph(): Signal<VehicleSpeed> {
        val gps = locationRepository.state.value
        if (!gps.permissionGranted) {
            return Signal.PermissionRequired(
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                "Location permission is required for GPS speed"
            )
        }
        val speed = gps.speedKph
            ?: return Signal.Unavailable("No valid GPS speed in the current fix")
        return Signal.Available(VehicleSpeed(speed.toDouble(), "GPS"))
    }

    override fun illumination(): Signal<Boolean> =
        Signal.Unavailable("No verified illumination signal is available")

    override fun reverseGear(): Signal<Boolean> =
        Signal.Unavailable("No verified reverse-gear signal; stock camera priority preserved")

    override fun ignition(): Signal<Boolean> =
        Signal.Unavailable("No verified ignition signal; stock sleep/wake is preserved")

    override fun fuelLevelPercent(): Signal<Double> =
        Signal.Unavailable("Fuel level requires a verified vehicle interface")

    override fun canBusStatus(): Signal<String> =
        Signal.Unavailable("No verified CAN interface")
}

data class K2501Detection(
    val detected: Boolean,
    val evidence: String
)

object K2501Detector {
    fun detect(): K2501Detection {
        val manufacturer = Build.MANUFACTURER.orEmpty()
        val device = Build.DEVICE.orEmpty()
        val hardware = Build.HARDWARE.orEmpty()
        val board = Build.BOARD.orEmpty()
        val model = Build.MODEL.orEmpty()
        val evidence = "manufacturer=$manufacturer device=$device board=$board " +
            "hardware=$hardware model=$model"
        val detected = manufacturer.contains("allwinner", true) ||
            device.contains("mercury", true) ||
            hardware.contains("sun50", true) ||
            board.contains("exdroid", true)
        return K2501Detection(detected, evidence)
    }
}

/**
 * Vendor provider placeholder. Detection is real; every vendor signal remains
 * explicitly unsupported until an interface is verified from device evidence.
 * GPS speed is delegated to the standard provider so the cockpit still works.
 */
class K2501VendorVehicleProvider(
    private val standard: StandardAndroidVehicleProvider,
    private val detection: K2501Detection
) : VehicleProvider {
    override val providerName: String =
        if (detection.detected) "K2501 vendor (unverified) + GPS" else "Standard Android"

    override fun capabilities(): List<Capability> =
        standard.capabilities().map { capability ->
            if (capability.id in setOf("illumination", "reverse", "ignition", "can")) {
                capability.copy(
                    source = "K2501 vendor — not verified",
                    detail = if (detection.detected) {
                        "K2501-class hardware detected, but no public vendor API has been verified. " +
                            "Feature remains disabled. See docs/K2501_INTEGRATION.md"
                    } else {
                        "K2501 hardware was not detected"
                    }
                )
            } else {
                capability
            }
        }

    override fun speedKph(): Signal<VehicleSpeed> = standard.speedKph()
    override fun illumination(): Signal<Boolean> =
        Signal.Unavailable("K2501 illumination interface not verified — manual theme control only")
    override fun reverseGear(): Signal<Boolean> =
        Signal.Unavailable("K2501 reverse signal not verified — stock camera priority preserved")
    override fun ignition(): Signal<Boolean> =
        Signal.Unavailable("K2501 ignition interface not verified — stock sleep/wake preserved")
    override fun fuelLevelPercent(): Signal<Double> =
        Signal.Unavailable("No verified fuel-level interface")
    override fun canBusStatus(): Signal<String> =
        Signal.Unavailable("No verified CAN interface on this build")
}

/** Debug-only fixture. It can never run in a release build. */
class MockVehicleProvider : VehicleProvider {
    override val providerName: String = "MOCK (debug only)"
    override fun capabilities(): List<Capability> = listOf(
        Capability("mock", "Mock telemetry", true, "debug fixture", "Not real vehicle data")
    )

    override fun speedKph(): Signal<VehicleSpeed> = Signal.Available(VehicleSpeed(0.0, "MOCK"))
    override fun illumination(): Signal<Boolean> = Signal.Available(false)
    override fun reverseGear(): Signal<Boolean> = Signal.Available(false)
    override fun ignition(): Signal<Boolean> = Signal.Available(true)
    override fun fuelLevelPercent(): Signal<Double> = Signal.Available(50.0)
    override fun canBusStatus(): Signal<String> = Signal.Available("MOCK — not a real CAN bus")
}

class VehicleProviderRegistry(
    private val settings: AppSettings,
    private val locationRepository: LocationRepository
) {
    fun current(): VehicleProvider {
        val standard = StandardAndroidVehicleProvider(locationRepository)
        if (BuildConfig.DEBUG && settings.mockTelemetry) return MockVehicleProvider()
        val detection = K2501Detector.detect()
        return if (detection.detected) {
            K2501VendorVehicleProvider(standard, detection)
        } else {
            standard
        }
    }
}
