package com.volt.launcher.integration.obd

import java.util.Locale

enum class ObdPid(
    val command: String,
    val label: String,
    val unit: String,
    val byteCount: Int
) {
    ENGINE_LOAD("0104", "Engine load", "%", 1),
    COOLANT("0105", "Coolant", "°C", 1),
    RPM("010C", "Engine RPM", "rpm", 2),
    SPEED("010D", "Vehicle speed", "km/h", 1),
    INTAKE("010F", "Intake air", "°C", 1),
    MAF("0110", "Mass air flow", "g/s", 2),
    THROTTLE("0111", "Throttle", "%", 1),
    FUEL_LEVEL("012F", "Fuel level", "%", 1);

    fun decode(bytes: IntArray): Result<Double> = runCatching {
        require(bytes.size >= byteCount) { "Expected $byteCount bytes, got ${bytes.size}" }
        when (this) {
            ENGINE_LOAD -> bytes[0] * 100.0 / 255.0
            COOLANT -> bytes[0] - 40.0
            RPM -> ((bytes[0] * 256) + bytes[1]) / 4.0
            SPEED -> bytes[0].toDouble()
            INTAKE -> bytes[0] - 40.0
            MAF -> ((bytes[0] * 256) + bytes[1]) / 100.0
            THROTTLE -> bytes[0] * 100.0 / 255.0
            FUEL_LEVEL -> bytes[0] * 100.0 / 255.0
        }
    }

    companion object {
        fun fromCommand(command: String): ObdPid? =
            entries.firstOrNull { it.command.equals(command, ignoreCase = true) }
    }
}

/**
 * Parses ELM327 text output. The client configures the adapter with echo off,
 * headers off and spaces off; parser validation still rejects malformed frames.
 */
object Elm327Parser {
    private val hexFrame = Regex("^[0-9A-F]+$")

    fun lines(raw: String): List<String> = raw
        .replace("\r", "\n")
        .split('\n')
        .map { it.trim() }
        .filter { it.isNotEmpty() && it != ">" }

    private fun frames(raw: String): List<String> = lines(raw)
        .map { it.replace(" ", "").replace(":", "").trim().uppercase(Locale.US) }
        .filter { it.length % 2 == 0 && hexFrame.matches(it) }

    /**
     * Extracts payload bytes for a mode/PID response, e.g. "41 0C 1A F8" for 010C.
     */
    fun payloadBytes(raw: String, mode: Int, pid: Int, expectedBytes: Int): Result<IntArray> =
        runCatching {
            val prefix = String.format(Locale.US, "%02X%02X", mode, pid)
            for (frame in frames(raw)) {
                if (frame.length < prefix.length + 2 || !frame.startsWith(prefix)) continue
                val payload = frame.substring(prefix.length)
                val bytes = payload.chunked(2).map { it.toInt(16) }.toIntArray()
                if (bytes.size < expectedBytes) continue
                return@runCatching bytes.copyOf(expectedBytes)
            }
            val text = raw.uppercase(Locale.US)
            error(
                when {
                    "NO DATA" in text || "NODATA" in text -> "No data from vehicle for this PID"
                    "UNABLE TO CONNECT" in text -> "Adapter could not connect to the vehicle bus"
                    "CAN ERROR" in text -> "CAN bus error"
                    "BUS INIT" in text -> "Bus initialisation incomplete"
                    "?" in text -> "Adapter rejected the command"
                    else -> "Malformed or empty response"
                }
            )
        }

    fun parseValue(raw: String, pid: ObdPid): Result<Double> =
        payloadBytes(raw, 0x41, pid.command.substring(2).toInt(16), pid.byteCount)
            .mapCatching { pid.decode(it).getOrThrow() }

    /** Parses the 4-byte supported-PID bitmask returned for 0100/0120/0140. */
    fun parseSupportedPids(raw: String, basePid: Int): Set<String> {
        val bytes = payloadBytes(raw, 0x41, basePid, 4).getOrNull() ?: return emptySet()
        val result = linkedSetOf<String>()
        for (byteIndex in 0 until 4) {
            for (bit in 0 until 8) {
                if (bytes[byteIndex] and (0x80 shr bit) != 0) {
                    val pid = basePid + byteIndex * 8 + bit + 1
                    result.add(String.format(Locale.US, "%02X", pid))
                }
            }
        }
        return result
    }

    /** Adapter-supplied voltage (ATRV). This is not a battery management reading. */
    fun parseAdapterVoltage(raw: String): Double? {
        val match = Regex("(\\d{1,2}\\.\\d{1,2})\\s*V?", RegexOption.IGNORE_CASE)
            .find(raw.removePrefix(">"))
            ?: return null
        val value = match.groupValues[1].toDoubleOrNull() ?: return null
        return value.takeIf { it in 5.0..20.0 }
    }

    /** Read-only DTC parsing. Returns an empty list for a clean "NO DATA"/43 00 response. */
    fun parseDiagnosticCodes(raw: String): Result<List<String>> = runCatching {
        val text = raw.uppercase(Locale.US)
        if ("NO DATA" in text || "NODATA" in text) return@runCatching emptyList()
        val frame = frames(raw).firstOrNull { it.startsWith("43") }
            ?: error(
                when {
                    "CAN ERROR" in text -> "CAN bus error while reading codes"
                    "?" in text -> "Adapter rejected the DTC request"
                    else -> "Malformed DTC response"
                }
            )
        val payload = frame.substring(2)
        if (payload.length < 2) return@runCatching emptyList()
        val bytes = payload.chunked(2).map { it.toInt(16) }
        val count = bytes.firstOrNull()?.coerceAtMost((bytes.size - 1) / 2) ?: 0
        if (count == 0) return@runCatching emptyList()
        val codes = mutableListOf<String>()
        for (i in 0 until count) {
            val high = bytes.getOrNull(1 + i * 2) ?: break
            val low = bytes.getOrNull(2 + i * 2) ?: break
            val system = when ((high shr 6) and 0x03) {
                0 -> 'P'
                1 -> 'C'
                2 -> 'B'
                else -> 'U'
            }
            val code = String.format(
                Locale.US, "%c%01X%01X%02X", system,
                (high shr 4) and 0x03, high and 0x0F, low
            )
            codes.add(code)
        }
        codes
    }
}
