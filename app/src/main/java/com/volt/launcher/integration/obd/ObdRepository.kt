package com.volt.launcher.integration.obd

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import com.volt.launcher.core.config.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID

data class ObdDevice(val name: String, val address: String)

enum class ObdStatus {
    DISCONNECTED,
    CONNECTING,
    INITIALIZING,
    DISCOVERING_PIDS,
    CONNECTED,
    RECONNECTING,
    ERROR
}

data class ObdState(
    val status: ObdStatus = ObdStatus.DISCONNECTED,
    val message: String? = null,
    val deviceName: String = "",
    val adapterVersion: String = "",
    val supportedPids: Set<String> = emptySet(),
    val values: Map<String, Double> = emptyMap(),
    val adapterVoltage: Double? = null,
    val diagnosticCodes: List<String> = emptyList(),
    val dtcMessage: String? = null,
    /** Wall-clock time of the last successful PID poll, used to hide stale values. */
    val lastValueAtMillis: Long = 0L,
    /** Number of automatic reconnect attempts already made in this failure cycle. */
    val reconnectAttempt: Int = 0
)

/**
 * Minimal, read-only ELM327 client over Bluetooth SPP. It initialises the adapter,
 * asks which PIDs are genuinely supported, and never clears diagnostic codes.
 */
class Elm327Client {
    private var socket: BluetoothSocket? = null
    private var input: InputStream? = null
    private var output: OutputStream? = null

    val isConnected: Boolean get() = runCatching { socket?.isConnected == true }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    fun connect(address: String, timeoutMs: Int = 10_000): Result<String> = runCatching {
        val adapter = BluetoothAdapter.getDefaultAdapter()
            ?: error("Bluetooth is not available on this device")
        if (!adapter.isEnabled) error("Bluetooth is disabled")
        val device: BluetoothDevice = adapter.getRemoteDevice(address)
        val newSocket = device.createRfcommSocketToServiceRecord(SPP_UUID)
        runCatching { adapter.cancelDiscovery() }
        newSocket.connect()
        socket = newSocket
        input = newSocket.inputStream
        output = newSocket.outputStream
        // Adapter initialisation is deliberately explicit and validated.
        command("ATZ", 5_000)
        command("ATE0")
        command("ATL0")
        command("ATS0")
        command("ATSP0", 5_000)
        command("ATI").ifBlank { "ELM327" }.trim()
    }.onFailure { close() }

    fun readSupportedPids(): Set<String> {
        val result = linkedSetOf<String>()
        var base = 0x00
        repeat(3) {
            val raw = command(String.format(java.util.Locale.US, "01%02X", base))
            val pids = Elm327Parser.parseSupportedPids(raw, base)
            if (pids.isEmpty()) return@repeat
            result.addAll(pids)
            val nextBase = when (base) {
                0x00 -> 0x20
                0x20 -> 0x40
                else -> return@repeat
            }
            if (String.format(java.util.Locale.US, "%02X", nextBase) !in pids) return@repeat
            base = nextBase
        }
        return result
    }

    fun readPid(pid: ObdPid, timeoutMs: Int = 1_800): Result<Double> {
        val raw = command(pid.command, timeoutMs)
        return Elm327Parser.parseValue(raw, pid)
    }

    fun readAdapterVoltage(): Double? = runCatching {
        val raw = command("ATRV", 1_800)
        Elm327Parser.parseAdapterVoltage(raw)
    }.getOrNull()

    fun readDiagnosticCodes(): Result<List<String>> = runCatching {
        val raw = command("03", 4_000)
        Elm327Parser.parseDiagnosticCodes(raw).getOrThrow()
    }

    private fun command(raw: String, timeoutMs: Int = 3_500): String {
        val stream = output ?: error("OBD adapter is not connected")
        val responseStream = input ?: error("OBD adapter is not connected")
        stream.write((raw + "\r").toByteArray(Charsets.US_ASCII))
        stream.flush()
        val builder = StringBuilder()
        val buffer = ByteArray(256)
        val deadline = System.currentTimeMillis() + timeoutMs.toLong()
        while (System.currentTimeMillis() < deadline) {
            if (Thread.currentThread().isInterrupted) error("OBD read cancelled")
            val available = runCatching { responseStream.available() }.getOrDefault(0)
            if (available <= 0) {
                Thread.sleep(20L)
                continue
            }
            val count = runCatching { responseStream.read(buffer) }.getOrDefault(-1)
            if (count <= 0) break
            builder.append(String(buffer, 0, count, Charsets.US_ASCII))
            if (builder.contains(">")) break
            if (builder.length > 8_192) break
        }
        val text = builder.toString()
        if (text.isBlank()) error("Timed out waiting for adapter")
        return text
    }

    fun close() {
        runCatching { input?.close() }
        runCatching { output?.close() }
        runCatching { socket?.close() }
        input = null
        output = null
        socket = null
    }

    companion object {
        val SPP_UUID: UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
    }
}

class ObdRepository(
    private val context: Context,
    private val settingsRepository: SettingsRepository? = null
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val client = Elm327Client()
    private val ioMutex = Mutex()
    private val _state = MutableStateFlow(ObdState())
    val state: StateFlow<ObdState> = _state.asStateFlow()

    private var pollJob: Job? = null
    private var connectJob: Job? = null
    private var lastAddress: String = ""
    private var lastDeviceName: String = ""
    private var reconnectAttempts = 0
    private var userDisconnected = false

    @SuppressLint("MissingPermission")
    fun pairedDevices(): List<ObdDevice> = runCatching {
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
            ?: return emptyList()
        if (!adapter.isEnabled) return emptyList()
        adapter.bondedDevices.orEmpty().map { device ->
            ObdDevice(
                name = device.name?.takeIf { it.isNotBlank() } ?: device.address,
                address = device.address
            )
        }.sortedBy { it.name.lowercase() }
    }.getOrDefault(emptyList())

    fun bluetoothEnabled(): Boolean = runCatching {
        context.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true
    }.getOrDefault(false)

    /** User-initiated connection. Always starts a fresh reconnect cycle. */
    fun connect(address: String, name: String) {
        if (address.isBlank()) {
            _state.value = ObdState(status = ObdStatus.ERROR, message = "No OBD device selected")
            return
        }
        if (ObdConnectionPolicy.isBusy(_state.value.status)) return
        reconnectAttempts = 0
        userDisconnected = false
        lastAddress = address
        lastDeviceName = name
        performConnection(address, name, reconnect = false)
    }

    private fun performConnection(address: String, name: String, reconnect: Boolean) {
        pollJob?.cancel()
        pollJob = null
        connectJob?.cancel()
        _state.value = ObdState(
            status = if (reconnect) ObdStatus.RECONNECTING else ObdStatus.CONNECTING,
            deviceName = name,
            message = if (reconnect) {
                "Reconnecting to $name (${reconnectAttempts}/${ObdConnectionPolicy.MAX_AUTO_RECONNECTS})…"
            } else {
                "Connecting to $name…"
            },
            reconnectAttempt = reconnectAttempts
        )
        connectJob = scope.launch {
            // A watchdog closes the socket if the adapter stalls, which bounds the
            // blocking BluetoothSocket.connect() call that has no timeout of its own.
            val watchdog = launch {
                delay(CONNECT_TIMEOUT_MS)
                runCatching { client.close() }
            }
            val result = withContext(Dispatchers.IO) {
                ioMutex.withLock {
                    runCatching {
                        client.close()
                        _state.value = _state.value.copy(
                            status = ObdStatus.INITIALIZING,
                            message = "Initialising $name…"
                        )
                        val version = client.connect(address).getOrThrow()
                        _state.value = _state.value.copy(
                            status = ObdStatus.DISCOVERING_PIDS,
                            message = "Discovering supported PIDs…"
                        )
                        val supported = client.readSupportedPids()
                        Triple(version, supported, client.isConnected)
                    }
                }
            }
            watchdog.cancel()
            result.onSuccess { (version, supported, stillConnected) ->
                if (!stillConnected) {
                    handleConnectionLoss("The adapter disconnected during setup")
                    return@launch
                }
                reconnectAttempts = 0
                _state.value = ObdState(
                    status = ObdStatus.CONNECTED,
                    deviceName = name,
                    adapterVersion = version,
                    supportedPids = supported,
                    message = if (supported.isEmpty()) {
                        "Adapter connected, but the vehicle reported no supported PIDs"
                    } else {
                        null
                    }
                )
                startPolling()
            }.onFailure { error ->
                client.close()
                if (userDisconnected) return@launch
                if (reconnect || reconnectAttempts > 0) {
                    handleConnectionLoss(error.message ?: "Could not reconnect to the OBD adapter")
                } else {
                    _state.value = ObdState(
                        status = ObdStatus.ERROR,
                        deviceName = name,
                        message = error.message ?: "Could not connect to the OBD adapter"
                    )
                }
            }
        }
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = scope.launch {
            val polled = listOf(
                ObdPid.RPM, ObdPid.SPEED, ObdPid.COOLANT, ObdPid.ENGINE_LOAD,
                ObdPid.THROTTLE, ObdPid.INTAKE, ObdPid.FUEL_LEVEL, ObdPid.MAF
            )
            while (isActive && ObdConnectionPolicy.isConnected(_state.value.status)) {
                val supported = _state.value.supportedPids
                val values = HashMap<String, Double>()
                var responseCount = 0
                for (pid in polled) {
                    val code = pid.command.substring(2)
                    if (supported.isNotEmpty() && code !in supported) continue
                    val result = ioMutex.withLock {
                        withContext(Dispatchers.IO) {
                            runCatching { client.readPid(pid) }.getOrElse { Result.failure(it) }
                        }
                    }
                    result.onSuccess { value ->
                        values[pid.name] = value
                        responseCount++
                    }
                }
                val voltage = ioMutex.withLock {
                    withContext(Dispatchers.IO) { client.readAdapterVoltage() }
                }
                if (responseCount == 0 && supported.isNotEmpty()) {
                    handleConnectionLoss("Adapter stopped responding")
                    break
                }
                val now = System.currentTimeMillis()
                _state.value = _state.value.copy(
                    status = ObdStatus.CONNECTED,
                    values = values,
                    adapterVoltage = voltage,
                    lastValueAtMillis = if (responseCount > 0) now else _state.value.lastValueAtMillis,
                    message = null
                )
                delay(POLL_INTERVAL_MS)
            }
        }
    }

    fun readDiagnosticCodes() {
        if (!ObdConnectionPolicy.isConnected(_state.value.status)) {
            _state.value = _state.value.copy(dtcMessage = "Connect an adapter first")
            return
        }
        scope.launch {
            _state.value = _state.value.copy(dtcMessage = "Reading codes…")
            val result = ioMutex.withLock {
                withContext(Dispatchers.IO) { client.readDiagnosticCodes() }
            }
            result.onSuccess { codes ->
                _state.value = _state.value.copy(
                    diagnosticCodes = codes,
                    dtcMessage = if (codes.isEmpty()) {
                        "No stored diagnostic codes were reported"
                    } else {
                        "${codes.size} stored code(s) — read only, never cleared automatically"
                    }
                )
            }.onFailure { error ->
                _state.value = _state.value.copy(
                    dtcMessage = error.message ?: "Could not read diagnostic codes"
                )
            }
        }
    }

    fun disconnect() {
        userDisconnected = true
        reconnectAttempts = 0
        pollJob?.cancel()
        pollJob = null
        connectJob?.cancel()
        connectJob = null
        // Closing directly aborts a blocking BluetoothSocket.connect() without
        // waiting for the I/O mutex, which is still owned by the cancelled job.
        scope.launch {
            withContext(Dispatchers.IO) { client.close() }
            _state.value = ObdState(status = ObdStatus.DISCONNECTED)
        }
    }

    private fun handleConnectionLoss(message: String) {
        pollJob?.cancel()
        pollJob = null
        runCatching { client.close() }
        if (userDisconnected) return
        if (ObdConnectionPolicy.canAutoReconnect(
                attemptsAlreadyMade = reconnectAttempts,
                enabled = autoReconnectEnabled(),
                hasAddress = lastAddress.isNotBlank()
            )
        ) {
            reconnectAttempts++
            val attempt = reconnectAttempts
            _state.value = _state.value.copy(
                status = ObdStatus.RECONNECTING,
                message = "$message — reconnecting ($attempt/${ObdConnectionPolicy.MAX_AUTO_RECONNECTS})…",
                values = emptyMap(),
                lastValueAtMillis = 0L,
                reconnectAttempt = attempt
            )
            scope.launch {
                delay(ObdConnectionPolicy.backoffMillis(attempt))
                if (!userDisconnected) {
                    performConnection(lastAddress, lastDeviceName, reconnect = true)
                }
            }
        } else {
            _state.value = _state.value.copy(
                status = ObdStatus.ERROR,
                message = "$message. Tap Connect to retry.",
                values = emptyMap(),
                lastValueAtMillis = 0L,
                reconnectAttempt = reconnectAttempts
            )
        }
    }

    private fun autoReconnectEnabled(): Boolean =
        settingsRepository?.settings?.value?.obdAutoReconnect ?: true

    fun close() {
        userDisconnected = true
        pollJob?.cancel()
        pollJob = null
        connectJob?.cancel()
        connectJob = null
        client.close()
    }

    companion object {
        private const val CONNECT_TIMEOUT_MS = 25_000L
        private const val POLL_INTERVAL_MS = 1_200L
    }
}
