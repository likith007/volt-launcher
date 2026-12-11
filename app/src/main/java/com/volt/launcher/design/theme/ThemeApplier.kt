package com.volt.launcher.design.theme

import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.TextView
import com.volt.launcher.core.config.ThemeId

/**
 * Recolours fixed XML colours by semantic role. Every palette in the catalog is
 * indexed, so switching between any two themes remaps labels that were declared
 * with static colours without needing an id on every TextView.
 */
object ThemeApplier {
    private data class Role(val resolve: (VoltPalette) -> Int)

    private val roles: List<Role> = listOf(
        Role { it.text },
        Role { it.textSecondary },
        Role { it.cyan },
        Role { it.accent },
        Role { it.primary },
        Role { it.warning },
        Role { it.error },
        Role { it.success }
    )

    private val lookup: Map<Int, Role> by lazy {
        val map = HashMap<Int, Role>()
        ThemeId.entries.forEach { theme ->
            val palette = ThemeCatalog.base(theme, 0xFF258BFF.toInt())
            roles.forEach { role -> map.putIfAbsent(role.resolve(palette), role) }
        }
        map
    }

    fun recolorText(root: View, palette: VoltPalette) {
        walk(root) { view ->
            when (view) {
                is EditText -> {
                    view.setTextColor(palette.text)
                    view.setHintTextColor(palette.textSecondary)
                }

                is TextView -> {
                    val current = view.textColors?.defaultColor ?: return@walk
                    val role = lookup[current] ?: return@walk
                    view.setTextColor(role.resolve(palette))
                }
            }
        }
    }

    private fun walk(view: View, action: (View) -> Unit) {
        action(view)
        if (view is ViewGroup) {
            for (index in 0 until view.childCount) {
                walk(view.getChildAt(index), action)
            }
        }
    }
}
