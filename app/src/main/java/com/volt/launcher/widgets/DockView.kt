package com.volt.launcher.widgets

import android.content.Context
import android.graphics.Bitmap
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.volt.launcher.R
import com.volt.launcher.applications.InstalledApp
import com.volt.launcher.core.common.dpInt
import com.volt.launcher.core.common.setPressableBackground
import com.volt.launcher.design.components.useSelectableItemBackgroundBorderless
import com.volt.launcher.design.theme.VoltPalette

/** Five-slot application dock inside the info panel. */
class DockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : LinearLayout(context, attrs, defStyleAttr) {

    private var palette: VoltPalette? = null
    private var apps: List<InstalledApp> = emptyList()
    private var iconProvider: ((String) -> Bitmap?)? = null

    var onLaunch: ((InstalledApp) -> Unit)? = null
    var onLongPress: ((InstalledApp) -> Unit)? = null
    var onOpenApps: (() -> Unit)? = null

    init {
        orientation = HORIZONTAL
        gravity = Gravity.CENTER
    }

    fun bind(
        items: List<InstalledApp>,
        icons: (String) -> Bitmap?
    ) {
        apps = items.take(5)
        iconProvider = icons
        rebuild()
    }

    fun applyPalette(value: VoltPalette) {
        palette = value
        rebuild()
    }

    private fun rebuild() {
        val currentPalette = palette ?: return
        removeAllViews()
        if (apps.isEmpty()) {
            addView(buildPlaceholder(currentPalette), LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
            return
        }
        apps.forEach { app ->
            val item = LinearLayout(context).apply {
                orientation = VERTICAL
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                contentDescription = app.label
                setPressableBackground(
                    fill = 0x00000000, radiusDp = 12f,
                    ripple = currentPalette.accent.withAlphaLocal(40)
                )
                setOnClickListener { onLaunch?.invoke(app) }
                setOnLongClickListener {
                    onLongPress?.invoke(app)
                    true
                }
            }
            val icon = ImageView(context).apply {
                scaleType = ImageView.ScaleType.FIT_CENTER
                val bitmap = iconProvider?.invoke(app.packageName)
                if (bitmap != null) {
                    setImageBitmap(bitmap)
                } else {
                    setImageResource(R.drawable.ic_apps)
                    setColorFilter(currentPalette.textSecondary)
                }
                layoutParams = LayoutParams(context.dpInt(36f), context.dpInt(36f))
            }
            val label = TextView(context).apply {
                text = app.label
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 9f)
                setTextColor(currentPalette.textSecondary)
                gravity = Gravity.CENTER
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                layoutParams = LayoutParams(
                    LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT
                ).apply { topMargin = context.dpInt(3f) }
            }
            item.addView(icon)
            item.addView(label)
            addView(item, LayoutParams(0, LayoutParams.MATCH_PARENT, 1f))
        }
    }

    private fun buildPlaceholder(currentPalette: VoltPalette): View =
        LinearLayout(context).apply {
            orientation = VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            contentDescription = "Open all applications"
            useSelectableItemBackgroundBorderless()
            setOnClickListener { onOpenApps?.invoke() }
            val icon = ImageView(context).apply {
                setImageResource(R.drawable.ic_apps)
                setColorFilter(currentPalette.accent)
                layoutParams = LayoutParams(context.dpInt(32f), context.dpInt(32f))
            }
            val label = TextView(context).apply {
                text = "All apps"
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                setTextColor(currentPalette.accent)
                gravity = Gravity.CENTER
                layoutParams = LayoutParams(
                    LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT
                ).apply { topMargin = context.dpInt(4f) }
            }
            addView(icon)
            addView(label)
        }

    private fun Int.withAlphaLocal(alpha: Int): Int = (this and 0x00FFFFFF) or (alpha shl 24)
}
