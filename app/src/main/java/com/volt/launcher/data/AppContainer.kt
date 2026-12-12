package com.volt.launcher.data

import android.content.Context
import com.volt.launcher.applications.ApplicationsRepository
import com.volt.launcher.connectivity.ConnectivityMonitor
import com.volt.launcher.core.config.SettingsRepository
import com.volt.launcher.dashboard.WeatherRepository
import com.volt.launcher.integration.obd.ObdRepository
import com.volt.launcher.media.MediaRepository
import com.volt.launcher.vehicle.LocationRepository
import com.volt.launcher.vehicle.VehicleProviderRegistry
import com.volt.launcher.vehicle.VehicleProvider

/**
 * Manual dependency container. Small, explicit, and easy to reason about on a
 * constrained automotive device.
 */
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val settingsRepository = SettingsRepository(appContext)
    val applicationsRepository = ApplicationsRepository(appContext)
    val mediaRepository = MediaRepository(appContext, settingsRepository)
    val weatherRepository = WeatherRepository(settingsRepository)
    val locationRepository = LocationRepository(appContext, settingsRepository)
    val connectivityMonitor = ConnectivityMonitor(appContext)
    val obdRepository = ObdRepository(appContext, settingsRepository)

    fun vehicleProvider(): VehicleProvider =
        VehicleProviderRegistry(
            settingsRepository.settings.value,
            locationRepository
        ).current()
}
