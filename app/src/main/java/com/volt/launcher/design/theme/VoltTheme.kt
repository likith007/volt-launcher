package com.volt.launcher.design.theme

import com.volt.launcher.core.common.blendWith
import com.volt.launcher.core.common.shade
import com.volt.launcher.core.config.AppSettings
import com.volt.launcher.core.config.AppearanceMode
import com.volt.launcher.core.config.DrivingMode
import com.volt.launcher.core.config.ThemeId
import java.util.Calendar

data class VoltPalette(
    val id: ThemeId,
    val name: String,
    val isLight: Boolean,
    val background: Int,
    val surface: Int,
    val surfaceElevated: Int,
    val primary: Int,
    val accent: Int,
    val cyan: Int,
    val text: Int,
    val textSecondary: Int,
    val divider: Int,
    val success: Int,
    val warning: Int,
    val error: Int
) {
    val accentSoft: Int get() = accent.blendWith(background, 0.78f)
    val accentGlow: Int get() = accent.blendWith(background, 0.55f)
    val surfaceSoft: Int get() = surface.blendWith(background, 0.35f)

    fun dim(factor: Float): VoltPalette = copy(
        background = background.shade(-factor),
        surface = surface.shade(-factor),
        surfaceElevated = surfaceElevated.shade(-factor),
        text = text.shade(-factor * 0.5f),
        textSecondary = textSecondary.shade(-factor * 0.5f)
    )
}

object ThemeCatalog {
    fun base(theme: ThemeId, customAccent: Int): VoltPalette = when (theme) {
        ThemeId.MIDNIGHT_EV -> VoltPalette(
            id = theme, name = theme.label, isLight = false,
            background = 0xFF080D18.toInt(),
            surface = 0xFF101A2B.toInt(),
            surfaceElevated = 0xFF17243A.toInt(),
            primary = 0xFF176BCE.toInt(),
            accent = 0xFF258BFF.toInt(),
            cyan = 0xFF36C8FF.toInt(),
            text = 0xFFF3F7FF.toInt(),
            textSecondary = 0xFFA6B6CC.toInt(),
            divider = 0xFF26364C.toInt(),
            success = 0xFF38D99B.toInt(),
            warning = 0xFFFFBD59.toInt(),
            error = 0xFFFF6176.toInt()
        )

        ThemeId.DAYLIGHT -> VoltPalette(
            id = theme, name = theme.label, isLight = true,
            background = 0xFFEDF2F7.toInt(),
            surface = 0xFFFFFFFF.toInt(),
            surfaceElevated = 0xFFF7FAFC.toInt(),
            primary = 0xFF176BCE.toInt(),
            accent = 0xFF176BCE.toInt(),
            cyan = 0xFF0E7490.toInt(),
            text = 0xFF101826.toInt(),
            textSecondary = 0xFF4A5A70.toInt(),
            divider = 0xFFD6E0EA.toInt(),
            success = 0xFF15803D.toInt(),
            warning = 0xFFB45309.toInt(),
            error = 0xFFDC2626.toInt()
        )

        ThemeId.NIGHT_VISION -> VoltPalette(
            id = theme, name = theme.label, isLight = false,
            background = 0xFF070606.toInt(),
            surface = 0xFF100D0A.toInt(),
            surfaceElevated = 0xFF1A1410.toInt(),
            primary = 0xFFC97A1E.toInt(),
            accent = 0xFFFFB74D.toInt(),
            cyan = 0xFFFF8A65.toInt(),
            text = 0xFFF5E8D0.toInt(),
            textSecondary = 0xFFB8A589.toInt(),
            divider = 0xFF33281D.toInt(),
            success = 0xFF8FBF6A.toInt(),
            warning = 0xFFFFBD59.toInt(),
            error = 0xFFFF7B72.toInt()
        )

        ThemeId.ELECTRIC_CYAN -> VoltPalette(
            id = theme, name = theme.label, isLight = false,
            background = 0xFF041318.toInt(),
            surface = 0xFF082028.toInt(),
            surfaceElevated = 0xFF0C2E38.toInt(),
            primary = 0xFF0891B2.toInt(),
            accent = 0xFF22D3EE.toInt(),
            cyan = 0xFF67E8F9.toInt(),
            text = 0xFFECFEFF.toInt(),
            textSecondary = 0xFF9FC9D2.toInt(),
            divider = 0xFF16414C.toInt(),
            success = 0xFF34D399.toInt(),
            warning = 0xFFFBBF24.toInt(),
            error = 0xFFFB7185.toInt()
        )

        ThemeId.GRAPHITE -> VoltPalette(
            id = theme, name = theme.label, isLight = false,
            background = 0xFF0E1013.toInt(),
            surface = 0xFF191D22.toInt(),
            surfaceElevated = 0xFF232A31.toInt(),
            primary = 0xFF68788C.toInt(),
            accent = 0xFFB8C4D4.toInt(),
            cyan = 0xFF8FA6BF.toInt(),
            text = 0xFFF2F5F8.toInt(),
            textSecondary = 0xFF9BA7B4.toInt(),
            divider = 0xFF2D353E.toInt(),
            success = 0xFF5FBF8F.toInt(),
            warning = 0xFFE0A85C.toInt(),
            error = 0xFFE06B78.toInt()
        )

        ThemeId.DEEP_PURPLE -> VoltPalette(
            id = theme, name = theme.label, isLight = false,
            background = 0xFF0B0714.toInt(),
            surface = 0xFF170F27.toInt(),
            surfaceElevated = 0xFF221636.toInt(),
            primary = 0xFF6D3FD1.toInt(),
            accent = 0xFF9D6BFF.toInt(),
            cyan = 0xFFC7A6FF.toInt(),
            text = 0xFFF6F1FF.toInt(),
            textSecondary = 0xFFB2A3CC.toInt(),
            divider = 0xFF33264A.toInt(),
            success = 0xFF5FD9A5.toInt(),
            warning = 0xFFFFC46B.toInt(),
            error = 0xFFFF6E8B.toInt()
        )

        ThemeId.AURORA -> VoltPalette(
            id = theme, name = theme.label, isLight = false,
            background = 0xFF06100D.toInt(),
            surface = 0xFF0B1A16.toInt(),
            surfaceElevated = 0xFF10261F.toInt(),
            primary = 0xFF0E8F70.toInt(),
            accent = 0xFF2EE6A8.toInt(),
            cyan = 0xFF7FFFD4.toInt(),
            text = 0xFFEFFFF9.toInt(),
            textSecondary = 0xFF9FC4B8.toInt(),
            divider = 0xFF1E3B32.toInt(),
            success = 0xFF34D399.toInt(),
            warning = 0xFFFBBF24.toInt(),
            error = 0xFFFB7185.toInt()
        )

        ThemeId.CUSTOM -> {
            val accent = customAccent
            base(ThemeId.MIDNIGHT_EV, customAccent).copy(
                id = ThemeId.CUSTOM,
                name = ThemeId.CUSTOM.label,
                primary = accent.shade(-0.18f),
                accent = accent,
                cyan = accent.blendWith(0xFFFFFFFF.toInt(), 0.35f)
            )
        }
    }

    fun lightVariant(palette: VoltPalette): VoltPalette {
        if (palette.id == ThemeId.DAYLIGHT) return palette
        return palette.copy(
            isLight = true,
            background = 0xFFEDF2F7.toInt(),
            surface = 0xFFFFFFFF.toInt(),
            surfaceElevated = 0xFFF7FAFC.toInt(),
            text = 0xFF101826.toInt(),
            textSecondary = 0xFF4A5A70.toInt(),
            divider = 0xFFD6E0EA.toInt(),
            success = 0xFF15803D.toInt(),
            warning = 0xFFB45309.toInt(),
            error = 0xFFDC2626.toInt()
        )
    }
}

object ThemeResolver {
    /** Night Vision and Daylight are explicit themes; other themes follow the mode. */
    fun resolve(settings: AppSettings, calendar: Calendar = Calendar.getInstance()): VoltPalette {
        val base = ThemeCatalog.base(settings.themeId, settings.customAccent)
        val palette = when (settings.themeId) {
            ThemeId.DAYLIGHT -> base
            ThemeId.NIGHT_VISION -> base
            else -> {
                val light = when (settings.appearanceMode) {
                    AppearanceMode.LIGHT -> true
                    AppearanceMode.DARK -> false
                    AppearanceMode.AUTO -> {
                        val hour = calendar.get(Calendar.HOUR_OF_DAY)
                        val minute = calendar.get(Calendar.MINUTE)
                        hour in 7..17 || (hour == 18 && minute < 30)
                    }
                }
                if (light) ThemeCatalog.lightVariant(base) else base
            }
        }
        return if (settings.drivingMode == DrivingMode.NIGHT) palette.dim(0.22f) else palette
    }
}
