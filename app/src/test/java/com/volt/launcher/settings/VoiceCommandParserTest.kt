package com.volt.launcher.settings

import com.volt.launcher.core.config.DrivingMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandParserTest {

    @Test
    fun `transport and screen commands are recognised`() {
        assertEquals(VoiceCommand.Home, VoiceCommandParser.parse("  Go Home "))
        assertEquals(VoiceCommand.PlayPause, VoiceCommandParser.parse("pause"))
        assertEquals(VoiceCommand.Next, VoiceCommandParser.parse("next track"))
        assertEquals(VoiceCommand.Previous, VoiceCommandParser.parse("previous"))
        assertEquals(VoiceCommand.Focus, VoiceCommandParser.parse("focus mode"))
        assertEquals(VoiceCommand.Screensaver, VoiceCommandParser.parse("screensaver"))
        assertEquals(VoiceCommand.ShowMedia, VoiceCommandParser.parse("open media"))
    }

    @Test
    fun `navigation destinations are extracted`() {
        assertEquals(
            VoiceCommand.Navigate("mg road bengaluru"),
            VoiceCommandParser.parse("navigate to MG Road Bengaluru")
        )
        assertEquals(
            VoiceCommand.Navigate("airport"),
            VoiceCommandParser.parse("take me to airport")
        )
    }

    @Test
    fun `navigate home becomes the home command`() {
        assertEquals(VoiceCommand.Home, VoiceCommandParser.parse("navigate home"))
    }

    @Test
    fun `driving modes are parsed`() {
        assertEquals(VoiceCommand.Mode(DrivingMode.DRIVE), VoiceCommandParser.parse("drive mode"))
        assertEquals(VoiceCommand.Mode(DrivingMode.NIGHT), VoiceCommandParser.parse("night"))
        assertEquals(VoiceCommand.Mode(DrivingMode.MINIMAL), VoiceCommandParser.parse("minimal mode"))
    }

    @Test
    fun `app opening keeps the query`() {
        assertEquals(
            VoiceCommand.OpenApp("youtube music"),
            VoiceCommandParser.parse("open app YouTube Music")
        )
    }

    @Test
    fun `unknown and empty input stay unknown`() {
        assertEquals(VoiceCommand.Unknown, VoiceCommandParser.parse(null))
        assertEquals(VoiceCommand.Unknown, VoiceCommandParser.parse("   "))
        assertEquals(VoiceCommand.Unknown, VoiceCommandParser.parse("make me a sandwich"))
    }

    @Test
    fun `whitespace is normalised`() {
        val parsed = VoiceCommandParser.parse("  open    spotify  ")
        assertTrue(parsed is VoiceCommand.OpenApp)
        assertEquals("spotify", (parsed as VoiceCommand.OpenApp).query)
    }
}
