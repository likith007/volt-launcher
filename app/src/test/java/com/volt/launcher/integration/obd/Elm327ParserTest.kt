package com.volt.launcher.integration.obd

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Elm327ParserTest {

    @Test
    fun `rpm is decoded from a valid frame`() {
        val result = Elm327Parser.parseValue("41 0C 1A F8\r\r>", ObdPid.RPM)
        assertEquals(1726.0, result.getOrThrow(), 0.001)
    }

    @Test
    fun `coolant offset is applied`() {
        val result = Elm327Parser.parseValue("41 05 7B", ObdPid.COOLANT)
        assertEquals(83.0, result.getOrThrow(), 0.001)
    }

    @Test
    fun `no data is reported as a failure rather than zero`() {
        val result = Elm327Parser.parseValue("NO DATA\r>", ObdPid.SPEED)
        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull()!!.message!!.contains("No data"))
    }

    @Test
    fun `supported pid bitmask is decoded`() {
        val pids = Elm327Parser.parseSupportedPids("41 00 BE 1F A8 13\r>", 0x00)
        assertTrue("01" in pids)
        assertTrue("0C" in pids)
        assertTrue("0D" in pids)
        assertTrue("02" !in pids)
    }

    @Test
    fun `malformed supported pid response returns an empty set`() {
        assertTrue(Elm327Parser.parseSupportedPids("SEARCHING...\r>", 0x00).isEmpty())
    }

    @Test
    fun `adapter voltage is bounded to a plausible range`() {
        assertEquals(12.6, Elm327Parser.parseAdapterVoltage("12.6V")!!, 0.001)
        assertEquals(13.9, Elm327Parser.parseAdapterVoltage("13.9 V")!!, 0.001)
        assertNull(Elm327Parser.parseAdapterVoltage("4.0V"))
        assertNull(Elm327Parser.parseAdapterVoltage("no voltage"))
    }

    @Test
    fun `diagnostic codes are decoded read only`() {
        val codes = Elm327Parser.parseDiagnosticCodes("43 01 01 33 00 00\r>").getOrThrow()
        assertEquals(listOf("P0133"), codes)
    }

    @Test
    fun `a clean diagnostic response returns no codes`() {
        assertTrue(Elm327Parser.parseDiagnosticCodes("43 00\r>").getOrThrow().isEmpty())
        assertTrue(Elm327Parser.parseDiagnosticCodes("NO DATA\r>").getOrThrow().isEmpty())
    }
}
