package com.vs.schoolmessenger.School.PTM.Utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.vs.schoolmessenger.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/** Small clock in the Start / End fields (design PTM-Form): grey at 10:10 until a time is picked, then the real time. */
class PtmMiniClock @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private var minutes: Int? = null
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    fun setTime(time: String?) {
        minutes = PtmTime.minutes(time)
        invalidate()
    }

    private fun color(id: Int) = ContextCompat.getColor(context, id)

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val k = minOf(width, height) / 36f
        canvas.save()
        canvas.scale(k, k)
        val set = minutes != null
        val m = minutes ?: (10 * 60 + 10)
        fill.color = color(R.color.white)
        canvas.drawCircle(18f, 18f, 16f, fill)
        stroke.color = color(if (set) R.color.sc_primary_strong else R.color.sc_pt_tick_minor)
        stroke.strokeWidth = 2f
        canvas.drawCircle(18f, 18f, 16f, stroke)
        fill.color = color(R.color.sc_pt_dial_minor)
        for (i in 0 until 4) {
            val a = Math.toRadians(i * 90.0)
            canvas.drawCircle(18f + 12f * sin(a).toFloat(), 18f - 12f * cos(a).toFloat(), 1f, fill)
        }
        val hand = color(if (set) R.color.sc_ink else R.color.sc_pt_dial_minor)
        stroke.color = hand
        hand(canvas, (m % 720) / 2.0, 7.5f, 2.4f)
        hand(canvas, (m % 60) * 6.0, 11.5f, 1.7f)
        fill.color = hand
        canvas.drawCircle(18f, 18f, 2f, fill)
        canvas.restore()
    }

    private fun hand(canvas: Canvas, degrees: Double, length: Float, thick: Float) {
        val a = Math.toRadians(degrees)
        stroke.strokeWidth = thick
        canvas.drawLine(18f, 18f, 18f + length * sin(a).toFloat(), 18f - length * cos(a).toFloat(), stroke)
    }
}

/**
 * The time rail beside a list of slots (design PTM-Slots): one piece per row, so together they read as one ruler
 * from the first slot's start to the last slot's end. Whole hours are marked where they fall inside the row.
 * Times are the row's own slot times (API / validation response).
 */
class PtmSlotRail @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private var from: Int? = null
    private var to: Int? = null
    private var first = false
    private var last = false
    private var lineColour = 0
    private var dotColour = 0

    private val dp = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = ResourcesCompat.getFont(context, R.font.anek_latin_bold)
        textSize = resources.getDimension(R.dimen.sc_pt_week_sp)
        color = ContextCompat.getColor(context, R.color.sc_ink_secondary)
        textAlign = Paint.Align.RIGHT
    }
    private val hourLabel = SimpleDateFormat("h a", Locale.getDefault())

    /** [dot] 0 = no dot on this row (only the first and last rows get an end marker). */
    fun setRow(start: String?, end: String?, first: Boolean, last: Boolean, line: Int, dot: Int) {
        from = PtmTime.minutes(start)
        to = PtmTime.minutes(end)
        this.first = first
        this.last = last
        lineColour = ContextCompat.getColor(context, line)
        dotColour = if (dot == 0) 0 else ContextCompat.getColor(context, dot)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        fun x(v: Float) = if (rtl) width - v * dp else v * dp
        val h = height.toFloat()
        val line = x(55.5f)
        val r = 6.5f * dp

        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.BUTT
        paint.strokeWidth = 3f * dp
        paint.color = lineColour
        canvas.drawLine(line, if (first) r else 0f, line, if (last) h - r else h, paint)

        val s = from
        val e = to
        if (s != null && e != null && e > s) {
            var hour = (s + 59) / 60 * 60
            // an hour on a row's end belongs to the next row, except on the last one
            while (hour < e || (last && hour == e)) {
                val y = h * (hour - s) / (e - s)
                val half = text.textSize / 2
                val textY = y.coerceIn(half, h - half)
                paint.strokeWidth = 1.5f * dp
                paint.color = ContextCompat.getColor(context, R.color.sc_pt_dial_major)
                canvas.drawLine(x(45f), y.coerceIn(dp, h - dp), x(53f), y.coerceIn(dp, h - dp), paint)
                val cal = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, hour / 60)
                    set(Calendar.MINUTE, 0)
                }
                text.textAlign = if (rtl) Paint.Align.LEFT else Paint.Align.RIGHT
                canvas.drawText(
                    hourLabel.format(cal.time), x(41f), textY - (text.ascent() + text.descent()) / 2, text
                )
                hour += 60
            }
        }

        if (first) {
            paint.style = Paint.Style.FILL
            paint.color = ContextCompat.getColor(context, R.color.white)
            canvas.drawCircle(line, r, r, paint)
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 3f * dp
            paint.color = lineColour
            canvas.drawCircle(line, r, r - 1.5f * dp, paint)
        }
        if (last) {
            paint.style = Paint.Style.FILL
            paint.color = lineColour
            canvas.drawCircle(line, h - r, r, paint)
        }
        if (dotColour != 0 && !first && !last) {
            paint.style = Paint.Style.FILL
            paint.color = ContextCompat.getColor(context, R.color.white)
            canvas.drawCircle(line, h / 2, 5.5f * dp, paint)
            paint.color = dotColour
            canvas.drawCircle(line, h / 2, 3.8f * dp, paint)
        }
    }
}

/** One block per slot in time order (design PTM-Confirm): filled = [true], dashed outline = [false]. */
class PtmSlotBar @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private var slots: List<Boolean> = emptyList()
    private var fillColour = ContextCompat.getColor(context, R.color.sc_primary_strong)
    private val dp = resources.displayMetrics.density
    private val rect = RectF()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dash = DashPathEffect(floatArrayOf(3f * dp, 2.5f * dp), 0f)

    fun setSlots(list: List<Boolean>, colour: Int = R.color.sc_primary_strong) {
        slots = list
        fillColour = ContextCompat.getColor(context, colour)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (slots.isEmpty()) return
        // many slots: the gap gives way first so every slot keeps a visible block
        val gap = if (slots.size > 30) 1f * dp else 3f * dp
        val w = (width - gap * (slots.size - 1)) / slots.size
        val radius = minOf(6f * dp, w / 2.5f)
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        slots.forEachIndexed { i, on ->
            val at = if (rtl) slots.lastIndex - i else i
            val left = at * (w + gap)
            if (on) {
                paint.style = Paint.Style.FILL
                paint.pathEffect = null
                paint.color = fillColour
                rect.set(left, 0f, left + w, height.toFloat())
            } else {
                val inset = 0.75f * dp
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = 1.5f * dp
                paint.pathEffect = dash
                paint.color = ContextCompat.getColor(context, R.color.sc_pt_dial_minor)
                rect.set(left + inset, inset, left + w - inset, height - inset)
            }
            canvas.drawRoundRect(rect, radius, radius, paint)
        }
    }
}
