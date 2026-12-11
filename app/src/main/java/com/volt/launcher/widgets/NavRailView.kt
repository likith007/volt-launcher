package com.volt.launcher.widgets

import android.content.Context
import android.graphics.Color
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.volt.launcher.core.common.dp
import com.volt.launcher.core.common.dpInt
import com.volt.launcher.core.common.roundedBackground
import com.volt.launcher.core.common.setPressableBackground
import com.volt.launcher.core.navigation.Destination
import com.volt.launcher.design.theme.VoltPalette

/** Vertical navigation rail. Positioned on the left or right for LHD/RHD layouts. */
class NavRailView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private data class Item(
        val container: LinearLayout,
        val icon: ImageView,
        val label: TextView
    )

    private val items = LinkedHashMap<Destination, Item>()
    private var palette: VoltPalette = VoltPalette(
        id = com.volt.launcher.core.config.ThemeId.MIDNIGHT_EV,
        name = "Midnight EV", isLight = false,
        background = 0xFF080D18.toInt(), surface = 0xFF101A2B.toInt(),
        surfaceElevated = 0xFF17243A.toInt(), primary = 0xFF176BCE.toInt(),
        accent = 0xFF258BFF.toInt(), cyan = 0xFF36C8FF.toInt(),
        text = 0xFFF3F7FF.toInt(), textSecondary = 0xFFA6B6CC.toInt(),
        divider = 0xFF26364C.toInt(), success = 0xFF38D99B.toInt(),
        warning = 0xFFFFBD59.toInt(), error = 0xFFFF6176.toInt()
    )
    private var selected: Destination = Destination.HOME

    var onSelect: ((Destination) -> Unit)? = null

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setPadding(0, context.dpInt(6f), 0, context.dpInt(6f))
        Destination.entries.forEach { destination ->
            val item = buildItem(destination)
            items[destination] = item
            addView(item.container)
        }
        updateAppearance()
    }

    private fun buildItem(destination: Destination): Item {
        val container = LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, context.dpInt(60f)).apply {
                topMargin = context.dpInt(2f)
                bottomMargin = context.dpInt(2f)
            }
            isClickable = true
            isFocusable = true
            contentDescription = destination.label
            setOnClickListener { onSelect?.invoke(destination) }
        }
        val icon = ImageView(context).apply {
            setImageResource(destination.iconRes)
            layoutParams = LayoutParams(context.dpInt(22f), context.dpInt(22f))
        }
        val label = TextView(context).apply {
            text = destination.label
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 8.5f)
            gravity = Gravity.CENTER
            maxLines = 1
            letterSpacing = 0.02f
            layoutParams = LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT
            ).apply { topMargin = context.dpInt(3f) }
        }
        container.addView(icon)
        container.addView(label)
        return Item(container, icon, label)
    }

    fun applyPalette(value: VoltPalette) {
        palette = value
        updateAppearance()
    }

    fun setSelected(destination: Destination) {
        selected = destination
        updateAppearance()
    }

    private fun updateAppearance() {
        items.forEach { (destination, item) ->
            val isSelected = destination == selected
            if (isSelected) {
                item.container.background = roundedBackground(
                    fill = palette.accentSoft,
                    radiusPx = context.dp(14f),
                    strokeColor = palette.accent.withAlphaLocal(70),
                    strokeWidthPx = context.dpInt(1f)
                )
            } else {
                item.container.setPressableBackground(
                    fill = Color.TRANSPARENT,
                    radiusDp = 14f,
                    ripple = palette.accent.withAlphaLocal(36)
                )
            }
            item.icon.setColorFilter(if (isSelected) palette.accent else palette.textSecondary)
            item.label.setTextColor(if (isSelected) palette.accent else palette.textSecondary)
        }
    }

    private fun Int.withAlphaLocal(alpha: Int): Int = (this and 0x00FFFFFF) or (alpha shl 24)
}
