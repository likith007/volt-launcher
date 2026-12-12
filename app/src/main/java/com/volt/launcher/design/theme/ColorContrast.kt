package com.volt.launcher.design.theme

import kotlin.math.pow

/**
 * WCAG 2.1 relative-luminance contrast. Used by the Theme Studio to warn about
 * unreadable custom accents instead of silently shipping low-contrast text.
 *
 * Deliberately free of android.graphics.Color so the maths stays unit-testable on
 * the JVM without Android stubs.
 */
object ColorContrast {
    private const val BLACK = 0xFF000000.toInt()
    private const val WHITE = 0xFFFFFFFF.toInt()

    fun relativeLuminance(color: Int): Double {
        fun channel(shift: Int): Double {
            val v = ((color ushr shift) and 0xFF) / 255.0
            return if (v <= 0.03928) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    /** Contrast ratio in the range 1.0..21.0. */
    fun ratio(foreground: Int, background: Int): Double {
        val a = relativeLuminance(foreground)
        val b = relativeLuminance(background)
        val lighter = maxOf(a, b)
        val darker = minOf(a, b)
        return (lighter + 0.05) / (darker + 0.05)
    }

    fun isReadable(
        foreground: Int,
        background: Int,
        minimumRatio: Double = 4.5
    ): Boolean = ratio(foreground, background) >= minimumRatio

    /** Picks black or white text for an arbitrary accent/surface fill. */
    fun bestTextColor(background: Int): Int =
        if (isReadable(BLACK, background, 4.5)) BLACK else WHITE

    fun format(ratio: Double): String =
        String.format(java.util.Locale.US, "%.1f:1", ratio)
}
