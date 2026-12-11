package com.volt.launcher.design.components

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.text.format.DateFormat
import android.util.AttributeSet
import android.view.View
import com.volt.launcher.core.common.dp
import com.volt.launcher.core.common.dpInt
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Canvas clock. It redraws at minute boundaries only, which keeps an always-on
 * cockpit display cheap on a Mali-G31.
 */
class ClockView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val handler = Handler(Looper.getMainLooper())
    private val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
    }
    private val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        textAlign = Paint.Align.CENTER
        letterSpacing = 0.05f
    }
    private val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    var timeColor: Int = 0xFFF3F7FF.toInt()
        set(value) { field = value; invalidate() }
    var dateColor: Int = 0xFFA6B6CC.toInt()
        set(value) { field = value; invalidate() }
    var accentColor: Int = 0xFF36C8FF.toInt()
        set(value) { field = value; invalidate() }

    var compact: Boolean = false
        set(value) { field = value; requestLayout(); invalidate() }

    var showDate: Boolean = true
        set(value) { field = value; requestLayout(); invalidate() }

    private var lastMinute = -1
    private val calendar = Calendar.getInstance()

    private val tick = object : Runnable {
        override fun run() {
            val now = Calendar.getInstance()
            if (now.get(Calendar.MINUTE) != lastMinute) {
                lastMinute = now.get(Calendar.MINUTE)
                invalidate()
            }
            scheduleNext()
        }
    }

    private fun scheduleNext() {
        val now = Calendar.getInstance()
        val delay = (60L - now.get(Calendar.SECOND)) * 1000L + 100L -
            now.get(Calendar.MILLISECOND)
        handler.postDelayed(tick, delay.coerceAtLeast(500L))
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.removeCallbacks(tick)
        lastMinute = -1
        scheduleNext()
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(tick)
        super.onDetachedFromWindow()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility == VISIBLE && isAttachedToWindow) {
            scheduleNext()
        } else {
            handler.removeCallbacks(tick)
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = if (MeasureSpec.getMode(widthMeasureSpec) == MeasureSpec.UNSPECIFIED) {
            context.dpInt(200f)
        } else {
            MeasureSpec.getSize(widthMeasureSpec)
        }
        val height = if (MeasureSpec.getMode(heightMeasureSpec) == MeasureSpec.UNSPECIFIED) {
            context.dpInt(if (compact) 34f else 108f)
        } else {
            MeasureSpec.getSize(heightMeasureSpec)
        }
        setMeasuredDimension(width, height)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val now = Date()
        calendar.time = now
        val use24 = DateFormat.is24HourFormat(context)
        val timePattern = if (use24) "HH:mm" else "h:mm"
        val timeText = SimpleDateFormat(timePattern, Locale.getDefault()).format(now)
        val dateText = SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now)

        val width = width.toFloat()
        val height = height.toFloat()
        if (compact) {
            timePaint.textSize = height * 0.64f
            timePaint.color = timeColor
            val baseline = height * 0.72f
            canvas.drawText(timeText, width / 2f, baseline, timePaint)
            return
        }

        val dateReserve = if (showDate) height * 0.28f else 0f
        val timeSize = minOf(height - dateReserve, width * 0.42f)
        timePaint.textSize = timeSize
        timePaint.color = timeColor
        val timeBaseline = (height - dateReserve) * 0.78f
        canvas.drawText(timeText, width / 2f, timeBaseline, timePaint)

        if (showDate) {
            datePaint.textSize = minOf(height * 0.14f, context.dp(13f))
            datePaint.color = dateColor
            canvas.drawText(dateText, width / 2f, height - height * 0.08f, datePaint)
        }

        accentPaint.color = accentColor
        canvas.drawCircle(width / 2f, 2f * context.dp(1f), context.dp(1.6f), accentPaint)
    }
}
