package com.volt.launcher.design.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Typeface
import android.util.AttributeSet
import android.view.View
import com.volt.launcher.core.common.dp
import kotlin.math.cos
import kotlin.math.sin

/** GPS-derived heading compass. It does not claim to be a magnetic compass. */
class CompassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val cardinalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    private val needlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
    }
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        letterSpacing = 0.1f
    }
    private val needle = Path()

    var heading: Float? = null
        set(value) { field = value?.let { ((it % 360f) + 360f) % 360f }; invalidate() }

    var ringColor: Int = 0xFF26364C.toInt()
        set(value) { field = value; invalidate() }
    var accentColor: Int = 0xFF258BFF.toInt()
        set(value) { field = value; invalidate() }
    var textColor: Int = 0xFFF3F7FF.toInt()
        set(value) { field = value; invalidate() }
    var secondaryColor: Int = 0xFFA6B6CC.toInt()
        set(value) { field = value; invalidate() }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val radius = minOf(w, h) * 0.42f
        ringPaint.strokeWidth = context.dp(1.5f)
        ringPaint.color = ringColor
        canvas.drawCircle(cx, cy, radius, ringPaint)

        cardinalPaint.textSize = context.dp(9f)
        cardinalPaint.color = secondaryColor
        canvas.drawText("N", cx, cy - radius + context.dp(14f), cardinalPaint)
        canvas.drawText("S", cx, cy + radius - context.dp(6f), cardinalPaint)
        canvas.drawText("E", cx + radius - context.dp(7f), cy + context.dp(3f), cardinalPaint)
        canvas.drawText("W", cx - radius + context.dp(7f), cy + context.dp(3f), cardinalPaint)

        val current = heading
        if (current != null) {
            needle.reset()
            val angle = Math.toRadians(current.toDouble() - 90.0)
            val tipX = cx + cos(angle).toFloat() * radius * 0.62f
            val tipY = cy + sin(angle).toFloat() * radius * 0.62f
            val leftAngle = angle + Math.PI / 2
            val rightAngle = angle - Math.PI / 2
            needle.moveTo(tipX, tipY)
            needle.lineTo(
                cx + cos(leftAngle).toFloat() * context.dp(7f),
                cy + sin(leftAngle).toFloat() * context.dp(7f)
            )
            needle.lineTo(
                cx + cos(rightAngle).toFloat() * context.dp(7f),
                cy + sin(rightAngle).toFloat() * context.dp(7f)
            )
            needle.close()
            needlePaint.color = accentColor
            canvas.drawPath(needle, needlePaint)
            canvas.drawCircle(cx, cy, context.dp(4f), needlePaint)

            textPaint.textSize = minOf(h * 0.17f, context.dp(20f))
            textPaint.color = textColor
            canvas.drawText("${current.toInt()}°", cx, cy - radius * 0.36f, textPaint)
        } else {
            textPaint.textSize = minOf(h * 0.13f, context.dp(15f))
            textPaint.color = secondaryColor
            canvas.drawText("--", cx, cy - radius * 0.3f, textPaint)
        }

        labelPaint.textSize = context.dp(8f)
        labelPaint.color = secondaryColor
        canvas.drawText(if (current == null) "NO GPS HEADING" else "GPS HEADING", cx, h - context.dp(2f), labelPaint)
    }
}
