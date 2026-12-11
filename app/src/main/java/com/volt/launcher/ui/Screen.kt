package com.volt.launcher.ui

import android.view.View
import com.volt.launcher.MainActivity
import com.volt.launcher.applications.InstalledApp
import com.volt.launcher.connectivity.ConnectivityState
import com.volt.launcher.core.config.AppSettings
import com.volt.launcher.dashboard.WeatherUiState
import com.volt.launcher.data.AppContainer
import com.volt.launcher.design.theme.ThemeApplier
import com.volt.launcher.design.theme.VoltPalette
import com.volt.launcher.integration.obd.ObdState
import com.volt.launcher.media.MediaUiState
import com.volt.launcher.vehicle.GpsState

/** Base screen hosted by the cockpit shell. Screens are created lazily and cached. */
abstract class Screen(
    protected val host: MainActivity,
    protected val container: AppContainer,
    layoutRes: Int
) {
    val root: View = host.layoutInflater.inflate(layoutRes, host.contentFrame, false)

    open fun applyPalette(palette: VoltPalette) {
        ThemeApplier.recolorText(root, palette)
    }

    open fun onSettings(settings: AppSettings) = Unit
    open fun onMedia(state: MediaUiState) = Unit
    open fun onApps(apps: List<InstalledApp>) = Unit
    open fun onConnectivity(state: ConnectivityState) = Unit
    open fun onGps(state: GpsState) = Unit
    open fun onWeather(state: WeatherUiState) = Unit
    open fun onObd(state: ObdState) = Unit
    open fun onResume() = Unit
    open fun onPause() = Unit
}
