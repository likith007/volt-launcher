package com.volt.launcher.design.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import com.volt.launcher.core.common.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Static GPS speed gauge. No continuous animation: invalidate happens only when
 * a new speed reading arrives.
 */
class SpeedGaugeView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
    }
    private val unitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.12f
    }
    private val arcRect = RectF()

    var speedKph: Float? = null
        set(value) { field = value?.coerceIn(0f, maxSpeed); invalidate() }
    var maxSpeed: Float = 200f
    var unitLabel: String = "km/h"
    var sourceLabel: String = "GPS SPEED"

    var trackColor: Int = 0xFF26364C.toInt()
        set(value) { field = value; invalidate() }
    var accentColor: Int = 0xFF258BFF.toInt()
        set(value) { field = value; invalidate() }
    var textColor: Int = 0xFFF3F7FF.toInt()
        set(value) { field = value; invalidate() }
    var secondaryColor: Int = 0xFFA6B6CC.toInt()
        set(value) { field = value; invalidate() }
    var warningColor: Int = 0xFFFFBD59.toInt()
        set(value) { field = value; invalidate() }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        val stroke = context.dp(11f)
        val radius = minOf(w, h) * 0.4f - stroke / 2f
        val cx = w / 2f
        val cy = h * 0.52f
        arcRect.set(cx - radius, cy - radius, cx + radius, cy + radius)

        trackPaint.strokeWidth = stroke
        trackPaint.color = trackColor
        canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE, false, trackPaint)

        val value = speedKph
        val fraction = (value ?: 0f) / maxSpeed
        progressPaint.strokeWidth = stroke
        progressPaint.color = if (value == null) trackColor else accentColor
        if (value != null && fraction > 0f) {
            canvas.drawArc(arcRect, START_ANGLE, SWEEP_ANGLE * fraction, false, progressPaint)
        }

        // Ticks every 40 km/h.
        tickPaint.strokeWidth = context.dp(1.5f)
        tickPaint.color = trackColor
        val tickRadiusOuter = radius + stroke * 0.9f
        val tickRadiusInner = radius + stroke * 0.35f
        for (i in 0..5) {
            val angle = Math.toRadians((START_ANGLE + SWEEP_ANGLE * (i / 5f)).toDouble())
            val sx = cx + cos(angle).toFloat() * tickRadiusInner
            val sy = cy + sin(angle).toFloat() * tickRadiusInner
            val ex = cx + cos(angle).toFloat() * tickRadiusOuter
            val ey = cy + sin(angle).toFloat() * tickRadiusOuter
            canvas.drawLine(sx, sy, ex, ey, tickPaint)
        }

        valuePaint.textSize = minOf(h * 0.25f, w * 0.2f)
        valuePaint.color = if (value == null) secondaryColor else textColor
        val speedText = value?.toInt()?.toString() ?: "--"
        canvas.drawText(speedText, cx, cy + valuePaint.textSize * 0.28f, valuePaint)

        unitPaint.textSize = context.dp(12f)
        unitPaint.color = secondaryColor
        canvas.drawText(unitLabel, cx, cy + valuePaint.textSize * 0.28f + context.dp(20f), unitPaint)

        labelPaint.textSize = context.dp(9f)
        labelPaint.color = if (value == null) warningColor else secondaryColor
        canvas.drawText(
            if (value == null) "NO VALID GPS SPEED" else sourceLabel,
            cx, cy + radius + context.dp(6f), labelPaint
        )
    }

    companion object {
        private const val START_ANGLE = 150f
        private const val SWEEP_ANGLE = 240f
    }
}
