package com.volt.launcher.integration.obd

/**
 * Bounded reconnect policy for the OBD adapter. Keeping this pure makes the
 * failure behaviour testable and prevents the accidental infinite reconnect loop
 * that a naive implementation can create.
 */
object ObdConnectionPolicy {
    const val MAX_AUTO_RECONNECTS = 2
    const val MAX_ADAPTER_VALUE_AGE_MS = 12_000L

    fun isBusy(status: ObdStatus): Boolean = when (status) {
        ObdStatus.CONNECTING,
        ObdStatus.INITIALIZING,
        ObdStatus.DISCOVERING_PIDS,
        ObdStatus.RECONNECTING -> true
        ObdStatus.DISCONNECTED,
        ObdStatus.CONNECTED,
        ObdStatus.ERROR -> false
    }

    fun isConnected(status: ObdStatus): Boolean = status == ObdStatus.CONNECTED

    fun canAutoReconnect(
        attemptsAlreadyMade: Int,
        enabled: Boolean,
        hasAddress: Boolean
    ): Boolean = enabled && hasAddress && attemptsAlreadyMade < MAX_AUTO_RECONNECTS

    /** 2s, 4s: deliberately short but bounded. */
    fun backoffMillis(attemptNumber: Int): Long =
        (2_000L * attemptNumber.coerceAtLeast(1)).coerceAtMost(10_000L)

    fun isValueFresh(lastUpdatedMillis: Long?, nowMillis: Long): Boolean {
        if (lastUpdatedMillis == null || lastUpdatedMillis <= 0L) return false
        val age = nowMillis - lastUpdatedMillis
        return age in 0..MAX_ADAPTER_VALUE_AGE_MS
    }
}
