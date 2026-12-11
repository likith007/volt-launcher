package com.volt.launcher.design.components

import android.content.Context
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.DrawableRes
import com.volt.launcher.core.common.dpInt
import com.volt.launcher.core.common.setPressableBackground

/**
 * Small shared builders for the programmatic parts of the cockpit. Everything is
 * built from native views so the launcher stays light on a 32-bit head unit.
 */
fun View.useSelectableItemBackgroundBorderless() {
    val out = TypedValue()
    if (context.theme.resolveAttribute(
            android.R.attr.selectableItemBackgroundBorderless, out, true
        )
    ) {
        setBackgroundResource(out.resourceId)
    }
}

fun Context.iconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    sizeDp: Float = 38f,
    iconPaddingDp: Float = 9f
): ImageButton = ImageButton(this).apply {
    setImageResource(iconRes)
    this.contentDescription = contentDescription
    scaleType = ImageView.ScaleType.FIT_CENTER
    setPadding(
        dpInt(iconPaddingDp), dpInt(iconPaddingDp),
        dpInt(iconPaddingDp), dpInt(iconPaddingDp)
    )
    useSelectableItemBackgroundBorderless()
    layoutParams = LinearLayout.LayoutParams(dpInt(sizeDp), dpInt(sizeDp))
}

fun Context.textAction(
    text: String,
    color: Int,
    sizeSp: Float = 12f,
    minWidthDp: Float? = null
): TextView = TextView(this).apply {
    this.text = text
    setTextColor(color)
    setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
    gravity = Gravity.CENTER
    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    isClickable = true
    isFocusable = true
    minHeight = dpInt(36f)
    setPadding(dpInt(12f), 0, dpInt(12f), 0)
    minWidthDp?.let { minWidth = dpInt(it) }
    useSelectableItemBackgroundBorderless()
}

fun Context.pill(
    text: String,
    textColor: Int,
    fill: Int,
    ripple: Int,
    sizeSp: Float = 10f
): TextView = textAction(text, textColor, sizeSp).apply {
    minHeight = dpInt(28f)
    setPadding(dpInt(12f), 0, dpInt(12f), 0)
    setPressableBackground(fill = fill, radiusDp = 14f, ripple = ripple)
}

fun Context.sectionLabel(text: String): TextView = TextView(this).apply {
    this.text = text.uppercase()
    setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
    letterSpacing = 0.16f
    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    maxLines = 1
}
