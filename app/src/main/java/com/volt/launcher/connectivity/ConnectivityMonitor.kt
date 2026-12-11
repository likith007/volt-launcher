package com.volt.launcher.connectivity

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class ConnectivityState(
    val wifiEnabled: Boolean = false,
    val wifiConnected: Boolean = false,
    val bluetoothEnabled: Boolean = false,
    val bluetoothAudioDevice: String? = null,
    val bluetoothPairedCount: Int = 0,
    val gpsEnabled: Boolean = false,
    val mobileConnected: Boolean = false,
    val ethernetConnected: Boolean = false,
    val networkConnected: Boolean = false,
    val internetValidated: Boolean = false,
    val transportLabel: String = "No network"
)

/**
 * Observes genuine system connectivity. It never requests location to read an SSID
 * and never reports a transport as connected unless the framework confirms it.
 */
class ConnectivityMonitor(private val context: Context) {
    private val _state = MutableStateFlow(ConnectivityState())
    val state: StateFlow<ConnectivityState> = _state.asStateFlow()

    private val bluetoothManager =
        context.getSystemService(BluetoothManager::class.java)
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter
    private val profileProxies = mutableMapOf<Int, BluetoothProfile>()

    private val profileListener = object : BluetoothProfile.ServiceListener {
        override fun onServiceConnected(profile: Int, proxy: BluetoothProfile?) {
            if (proxy != null) {
                profileProxies[profile] = proxy
            }
            refresh()
        }

        override fun onServiceDisconnected(profile: Int) {
            profileProxies.remove(profile)
            refresh()
        }
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refresh()
        }
    }

    init {
        refresh()
        val filter = IntentFilter().apply {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction(ConnectivityManager.CONNECTIVITY_ACTION)
            addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
        }
        runCatching {
            ContextCompat.registerReceiver(
                context.applicationContext, receiver, filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
        // Profile proxies give genuine connected audio devices without claiming
        // that merely paired devices are connected.
        runCatching {
            bluetoothAdapter?.getProfileProxy(
                context, profileListener, BluetoothProfile.HEADSET
            )
            bluetoothAdapter?.getProfileProxy(
                context, profileListener, BluetoothProfile.A2DP
            )
        }
    }

    @SuppressLint("MissingPermission")
    fun refresh() {
        val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
        val capabilities = connectivityManager?.let { manager ->
            runCatching {
                manager.getNetworkCapabilities(manager.activeNetwork)
            }.getOrNull()
        }
        val wifiManager = context.applicationContext.getSystemService(WifiManager::class.java)
        val locationManager = context.getSystemService(LocationManager::class.java)

        val audioDevices = profileProxies.values.flatMap { profile ->
            runCatching { profile.connectedDevices }.getOrDefault(emptyList())
        }.mapNotNull { device ->
            runCatching { device.name ?: device.address }.getOrNull()
        }.distinct()

        val transport = when {
            capabilities == null -> "No network"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "Wi-Fi"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "Mobile data"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "Ethernet"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> "VPN"
            else -> "Other"
        }

        _state.value = ConnectivityState(
            wifiEnabled = runCatching { wifiManager?.isWifiEnabled == true }.getOrDefault(false),
            wifiConnected = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
            bluetoothEnabled = runCatching { bluetoothAdapter?.isEnabled == true }.getOrDefault(false),
            bluetoothAudioDevice = audioDevices.firstOrNull(),
            bluetoothPairedCount = runCatching {
                bluetoothAdapter?.bondedDevices?.size ?: 0
            }.getOrDefault(0),
            gpsEnabled = runCatching {
                locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true
            }.getOrDefault(false),
            mobileConnected = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true,
            ethernetConnected = capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true,
            networkConnected = capabilities != null,
            internetValidated = capabilities?.hasCapability(
                NetworkCapabilities.NET_CAPABILITY_VALIDATED
            ) == true,
            transportLabel = transport
        )
    }

    fun openWifiSettings() {
        runCatching {
            context.startActivity(Intent(android.provider.Settings.ACTION_WIFI_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            })
        }
    }

    fun openBluetoothSettings() {
        runCatching {
            context.startActivity(Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            })
        }
    }

    fun openLocationSettings() {
        runCatching {
            context.startActivity(Intent(android.provider.Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            })
        }
    }
}
