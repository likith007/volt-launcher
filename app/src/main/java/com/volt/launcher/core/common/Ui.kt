package com.volt.launcher.core.common

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.View
import android.widget.TextView
import java.util.Locale

fun Context.dp(value: Float): Float = TypedValue.applyDimension(
    TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics
)

fun Context.dpInt(value: Float): Int = dp(value).toInt()

fun Context.spToPx(value: Float): Float = TypedValue.applyDimension(
    TypedValue.COMPLEX_UNIT_SP, value, resources.displayMetrics
)

fun Int.withAlpha(alpha: Int): Int = Color.argb(
    alpha.coerceIn(0, 255),
    Color.red(this),
    Color.green(this),
    Color.blue(this)
)

fun Int.blendWith(other: Int, ratio: Float): Int {
    val r = ratio.coerceIn(0f, 1f)
    return Color.rgb(
        (Color.red(this) * (1f - r) + Color.red(other) * r).toInt(),
        (Color.green(this) * (1f - r) + Color.green(other) * r).toInt(),
        (Color.blue(this) * (1f - r) + Color.blue(other) * r).toInt()
    )
}

fun Int.shade(factor: Float): Int {
    val f = factor.coerceIn(-1f, 1f)
    return if (f < 0f) blendWith(Color.BLACK, -f) else blendWith(Color.WHITE, f)
}

fun roundedBackground(
    fill: Int,
    radiusPx: Float,
    strokeColor: Int? = null,
    strokeWidthPx: Int = 0
): GradientDrawable = GradientDrawable().apply {
    shape = GradientDrawable.RECTANGLE
    cornerRadius = radiusPx
    setColor(fill)
    if (strokeColor != null && strokeWidthPx > 0) setStroke(strokeWidthPx, strokeColor)
}

fun rippleBackground(
    fill: Int,
    radiusPx: Float,
    rippleColor: Int,
    strokeColor: Int? = null,
    strokeWidthPx: Int = 0
): RippleDrawable {
    val content = roundedBackground(fill, radiusPx, strokeColor, strokeWidthPx)
    return RippleDrawable(ColorStateList.valueOf(rippleColor), content, null)
}

fun View.setRoundedBackground(
    fill: Int,
    radiusDp: Float,
    strokeColor: Int? = null,
    strokeWidthDp: Float = 0f
) {
    val radius = context.dp(radiusDp)
    background = roundedBackground(
        fill = fill,
        radiusPx = radius,
        strokeColor = strokeColor,
        strokeWidthPx = if (strokeWidthDp > 0f) context.dpInt(strokeWidthDp) else 0
    )
}

fun View.setPressableBackground(
    fill: Int,
    radiusDp: Float,
    ripple: Int,
    strokeColor: Int? = null,
    strokeWidthDp: Float = 0f
) {
    val radius = context.dp(radiusDp)
    background = rippleBackground(
        fill = fill,
        radiusPx = radius,
        rippleColor = ripple,
        strokeColor = strokeColor,
        strokeWidthPx = if (strokeWidthDp > 0f) context.dpInt(strokeWidthDp) else 0
    )
}

fun TextView.applyTextStyle(sizeSp: Float, color: Int, bold: Boolean = false) {
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
    setTextColor(color)
    if (bold) {
        setTypeface(typeface, android.graphics.Typeface.BOLD)
    }
}

fun formatDuration(millis: Long): String {
    if (millis <= 0L) return "--:--"
    val totalSeconds = millis / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    return if (minutes >= 60) {
        String.format(Locale.US, "%d:%02d:%02d", minutes / 60, minutes % 60, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

fun formatDistanceKm(km: Double): String =
    if (km < 1.0) String.format(Locale.US, "%.0f m", km * 1000.0)
    else String.format(Locale.US, "%.1f km", km)

fun Int.contrastingTextColor(): Int {
    val luminance = (0.299 * Color.red(this) + 0.587 * Color.green(this) + 0.114 * Color.blue(this)) / 255.0
    return if (luminance > 0.6) Color.BLACK else Color.WHITE
}
