package com.volt.launcher.settings

import com.volt.launcher.core.config.DrivingMode

sealed class VoiceCommand {
    data class OpenApp(val query: String) : VoiceCommand()
    data class Navigate(val destination: String) : VoiceCommand()
    data object Home : VoiceCommand()
    data object PlayPause : VoiceCommand()
    data object Next : VoiceCommand()
    data object Previous : VoiceCommand()
    data object Focus : VoiceCommand()
    data object Screensaver : VoiceCommand()
    data object ShowMedia : VoiceCommand()
    data class Mode(val mode: DrivingMode) : VoiceCommand()
    data object Unknown : VoiceCommand()
}

object VoiceCommandParser {
    fun parse(raw: String?): VoiceCommand {
        val text = raw?.trim()?.lowercase()?.replace(Regex("\\s+"), " ") ?: return VoiceCommand.Unknown
        if (text.isBlank()) return VoiceCommand.Unknown

        when (text) {
            "home", "go home", "show home", "open home", "dashboard", "go to home" ->
                return VoiceCommand.Home
            "play", "pause", "resume", "play pause", "toggle playback" ->
                return VoiceCommand.PlayPause
            "next", "next track", "skip", "skip track" -> return VoiceCommand.Next
            "previous", "previous track", "last track", "go back a track" -> return VoiceCommand.Previous
            "focus", "focus mode", "drive focus" -> return VoiceCommand.Focus
            "screensaver", "screen saver", "clock" -> return VoiceCommand.Screensaver
            "media", "open media", "music", "show media" -> return VoiceCommand.ShowMedia
        }

        if (text.startsWith("drive mode") || text == "drive") return VoiceCommand.Mode(DrivingMode.DRIVE)
        if (text.startsWith("park mode") || text == "park") return VoiceCommand.Mode(DrivingMode.PARK)
        if (text.startsWith("night mode") || text == "night") return VoiceCommand.Mode(DrivingMode.NIGHT)
        if (text.startsWith("passenger")) return VoiceCommand.Mode(DrivingMode.PASSENGER)
        if (text.startsWith("minimal")) return VoiceCommand.Mode(DrivingMode.MINIMAL)

        val prefixes = listOf(
            "navigate to ", "directions to ", "take me to ", "route to ", "navigate "
        )
        prefixes.forEach { prefix ->
            if (text.startsWith(prefix)) {
                val destination = text.removePrefix(prefix).trim()
                if (destination.isNotBlank() && destination != "home") {
                    return VoiceCommand.Navigate(destination)
                }
                if (destination == "home") return VoiceCommand.Home
            }
        }

        listOf("open app ", "open ", "launch ", "start ").forEach { prefix ->
            if (text.startsWith(prefix)) {
                val query = text.removePrefix(prefix).trim()
                if (query.isNotBlank()) return VoiceCommand.OpenApp(query)
            }
        }

        return VoiceCommand.Unknown
    }
}
