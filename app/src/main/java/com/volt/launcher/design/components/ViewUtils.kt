package com.volt.launcher.design.components

import android.graphics.Outline
import android.view.View
import android.view.ViewOutlineProvider
import com.volt.launcher.core.common.dp

fun View.applyRoundedClip(radiusDp: Float, clip: Boolean = true) {
    outlineProvider = object : ViewOutlineProvider() {
        override fun getOutline(view: View, outline: Outline) {
            outline.setRoundRect(0, 0, view.width, view.height, view.context.dp(radiusDp))
        }
    }
    clipToOutline = clip
}
