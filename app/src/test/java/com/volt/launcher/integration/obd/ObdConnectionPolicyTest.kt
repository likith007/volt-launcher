package com.volt.launcher.integration.obd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ObdConnectionPolicyTest {

    @Test
    fun `busy states block a second connection attempt`() {
        assertTrue(ObdConnectionPolicy.isBusy(ObdStatus.CONNECTING))
        assertTrue(ObdConnectionPolicy.isBusy(ObdStatus.INITIALIZING))
        assertTrue(ObdConnectionPolicy.isBusy(ObdStatus.DISCOVERING_PIDS))
        assertTrue(ObdConnectionPolicy.isBusy(ObdStatus.RECONNECTING))
        assertFalse(ObdConnectionPolicy.isBusy(ObdStatus.CONNECTED))
        assertFalse(ObdConnectionPolicy.isBusy(ObdStatus.ERROR))
        assertFalse(ObdConnectionPolicy.isBusy(ObdStatus.DISCONNECTED))
    }

    @Test
    fun `automatic reconnect is bounded and respects the setting`() {
        assertTrue(ObdConnectionPolicy.canAutoReconnect(0, enabled = true, hasAddress = true))
        assertTrue(ObdConnectionPolicy.canAutoReconnect(1, enabled = true, hasAddress = true))
        assertFalse(ObdConnectionPolicy.canAutoReconnect(2, enabled = true, hasAddress = true))
        assertFalse(ObdConnectionPolicy.canAutoReconnect(0, enabled = false, hasAddress = true))
        assertFalse(ObdConnectionPolicy.canAutoReconnect(0, enabled = true, hasAddress = false))
    }

    @Test
    fun `backoff grows but stays bounded`() {
        assertEquals(2_000L, ObdConnectionPolicy.backoffMillis(1))
        assertEquals(4_000L, ObdConnectionPolicy.backoffMillis(2))
        assertEquals(10_000L, ObdConnectionPolicy.backoffMillis(20))
        assertEquals(2_000L, ObdConnectionPolicy.backoffMillis(0))
    }

    @Test
    fun `stale adapter values expire`() {
        val now = 1_000_000L
        assertTrue(ObdConnectionPolicy.isValueFresh(now - 1_000L, now))
        assertFalse(ObdConnectionPolicy.isValueFresh(now - 60_000L, now))
        assertFalse(ObdConnectionPolicy.isValueFresh(0L, now))
        assertFalse(ObdConnectionPolicy.isValueFresh(null, now))
    }
}
