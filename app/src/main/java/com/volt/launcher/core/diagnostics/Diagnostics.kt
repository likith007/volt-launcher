package com.volt.launcher.core.diagnostics

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.volt.launcher.BuildConfig
import com.volt.launcher.connectivity.ConnectivityState
import com.volt.launcher.core.common.Capability
import com.volt.launcher.core.config.AppSettings
import com.volt.launcher.integration.obd.ObdState
import com.volt.launcher.media.MediaUiState
import com.volt.launcher.vehicle.GpsState
import java.util.Locale
import kotlin.math.roundToInt

data class DiagnosticEntry(
    val section: String,
    val label: String,
    val value: String
)

object Diagnostics {
    fun collect(
        context: Context,
        settings: AppSettings,
        appCount: Int,
        gps: GpsState,
        media: MediaUiState,
        obd: ObdState,
        capabilities: List<Capability>,
        notificationAccess: Boolean,
        themeName: String
    ): List<DiagnosticEntry> {
        val entries = mutableListOf<DiagnosticEntry>()
        fun add(section: String, label: String, value: String) {
            entries.add(DiagnosticEntry(section, label, value))
        }

        val metrics = context.resources.displayMetrics
        val densityDpi = metrics.densityDpi
        val widthDp = (metrics.widthPixels * 160f / densityDpi).roundToInt()
        val heightDp = (metrics.heightPixels * 160f / densityDpi).roundToInt()
        val diagonal = runCatching {
            val widthInches = metrics.widthPixels / metrics.xdpi
            val heightInches = metrics.heightPixels / metrics.ydpi
            Math.hypot(widthInches.toDouble(), heightInches.toDouble())
        }.getOrDefault(0.0)

        add("Application", "Package", context.packageName)
        add("Application", "Version", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
        add("Application", "Build type", BuildConfig.BUILD_TYPE)
        add("Application", "Target SDK", context.applicationInfo.targetSdkVersion.toString())
        add("Application", "Theme", themeName)

        add("Device", "Manufacturer", Build.MANUFACTURER.orEmpty())
        add("Device", "Model", Build.MODEL.orEmpty())
        add("Device", "Device / board", "${Build.DEVICE.orEmpty()} / ${Build.BOARD.orEmpty()}")
        add("Device", "Hardware", Build.HARDWARE.orEmpty())
        add("Device", "Build ID", Build.DISPLAY.orEmpty())
        add("Device", "Android", "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        add("Device", "Kernel", System.getProperty("os.version").orEmpty())
        add("Device", "ABIs", Build.SUPPORTED_ABIS.joinToString(", "))
        add("Device", "Java VM", System.getProperty("java.vm.version").orEmpty())
        add("Device", "Locale", Locale.getDefault().toLanguageTag())

        add(
            "Display", "Resolution",
            "${metrics.widthPixels} × ${metrics.heightPixels} px"
        )
        add("Display", "Density", "$densityDpi dpi (${String.format(Locale.US, "%.2f", metrics.density)}×)")
        add("Display", "Size (dp)", "$widthDp × $heightDp dp")
        add(
            "Display", "Diagonal",
            if (diagonal > 0) String.format(Locale.US, "%.1f in (reported)", diagonal) else "unavailable"
        )
        add("Display", "Refresh rate", "read at runtime by the activity")

        add("Storage", "Data free", formatBytes(freeBytes(Environment.getDataDirectory().path)))
        add("Storage", "Data total", formatBytes(totalBytes(Environment.getDataDirectory().path)))

        add("Permissions", "Fine location", permission(context, android.Manifest.permission.ACCESS_FINE_LOCATION))
        add("Permissions", "Notification access", if (notificationAccess) "granted" else "not granted")

        add("Services", "Installed apps discovered", appCount.toString())
        add(
            "Services", "Media",
            when {
                !media.permissionGranted -> "notification access required"
                media.hasSession -> "${media.appLabel}: ${media.title}"
                else -> "no active session"
            }
        )
        add(
            "Services", "GPS",
            when {
                !gps.permissionGranted -> "permission required"
                !gps.providerEnabled -> "provider disabled"
                gps.fixStale -> "fix stale"
                gps.hasFix -> "fix, ±${gps.accuracyMeters?.roundToInt() ?: 0} m"
                else -> "waiting for fix"
            }
        )
        add("Services", "OBD-II", "${obd.status} ${obd.message.orEmpty()}".trim())
        add("Services", "Connectivity", connectivitySummary(context))

        entries.add(DiagnosticEntry("Capabilities", "Provider", "see vehicle screen"))
        capabilities.forEach { capability ->
            add(
                "Capabilities",
                capability.label,
                if (capability.supported) "supported — ${capability.source}"
                else "unavailable — ${capability.detail}"
            )
        }
        return entries
    }

    fun asText(entries: List<DiagnosticEntry>): String = buildString {
        appendLine("VOLT diagnostics")
        var currentSection = ""
        entries.forEach { entry ->
            if (entry.section != currentSection) {
                currentSection = entry.section
                appendLine()
                appendLine("[${entry.section}]")
            }
            appendLine("${entry.label}: ${entry.value}")
        }
    }

    private fun permission(context: Context, permission: String): String =
        if (context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) {
            "granted"
        } else {
            "not granted"
        }

    private fun connectivitySummary(context: Context): String {
        val cm = context.getSystemService(android.net.ConnectivityManager::class.java)
        val capabilities = cm?.let { manager ->
            runCatching { manager.getNetworkCapabilities(manager.activeNetwork) }.getOrNull()
        } ?: return "no network"
        return when {
            capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_CELLULAR) -> "mobile"
            capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_ETHERNET) -> "ethernet"
            capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "other transport"
        }
    }

    private fun freeBytes(path: String): Long = runCatching {
        StatFs(path).availableBytes
    }.getOrDefault(0L)

    private fun totalBytes(path: String): Long = runCatching {
        StatFs(path).totalBytes
    }.getOrDefault(0L)

    private fun formatBytes(bytes: Long): String {
        if (bytes <= 0) return "unavailable"
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
        return String.format(Locale.US, "%.1f GB", gb)
    }
}
