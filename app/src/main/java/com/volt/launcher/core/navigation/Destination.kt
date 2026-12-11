package com.volt.launcher.core.navigation

import androidx.annotation.DrawableRes
import com.volt.launcher.R

enum class Destination(@DrawableRes val iconRes: Int, val label: String) {
    HOME(R.drawable.ic_home, "Home"),
    MEDIA(R.drawable.ic_media, "Media"),
    NAVIGATE(R.drawable.ic_navigate, "Navigate"),
    APPS(R.drawable.ic_apps, "Apps"),
    VEHICLE(R.drawable.ic_vehicle, "Vehicle"),
    SETTINGS(R.drawable.ic_settings, "Settings");

    companion object {
        fun fromName(raw: String?): Destination =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: HOME

        fun mediaSelectable(): List<Destination> = entries.toList()
    }
}
