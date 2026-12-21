package com.vs.schoolmessenger.Parent.EventsHolidays

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.PathInterpolator
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.vs.schoolmessenger.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Holidays empty state (design "Principal-Holidays"): a road scene with one tick per day of the shown
 * month (Sundays tall and red, today a yellow dot), "1 Mon" / "31 Mon" / "Today" labels, and a school
 * bus parked at today (start of the month for a future month, end for a past month). Decorative only;
 * the month comes from the calendar ([showMonth]). Drawn on the design's 358 x 168 dp canvas, centred
 * and scaled down on narrow screens.
 */
class HolidayTimelineView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val dp = resources.displayMetrics.density
    private val scene = ContextCompat.getDrawable(context, R.drawable.sc_hol_scene)!!
    private val bus = ContextCompat.getDrawable(context, R.drawable.sc_hol_bus)!!
    private val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 12f * resources.displayMetrics.scaledDensity
        typeface = ResourcesCompat.getFont(context, R.font.anek_latin_semibold)
    }
    private val rect = RectF()

    private var days = 30
    private var sundays = BooleanArray(31)
    private var todayIndex = -1          // 0-based day of today when the shown month is the current one
    private var firstLabel = ""
    private var lastLabel = ""
    private var busX = 0f                // design px
    private var busAnimator: ValueAnimator? = null

    /** [month] is 0-based (Calendar.MONTH). */
    fun showMonth(year: Int, month: Int) {
        val cal = Calendar.getInstance().apply { clear(); set(year, month, 1) }
        days = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        sundays = BooleanArray(31) { i ->
            i < days && cal.apply { set(Calendar.DAY_OF_MONTH, i + 1) }.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
        }
        val now = Calendar.getInstance()
        val isNow = now.get(Calendar.YEAR) == year && now.get(Calendar.MONTH) == month
        val isPast = year < now.get(Calendar.YEAR) || (year == now.get(Calendar.YEAR) && month < now.get(Calendar.MONTH))
        todayIndex = if (isNow) now.get(Calendar.DAY_OF_MONTH) - 1 else -1
        val short = SimpleDateFormat("MMM", Locale.getDefault()).format(cal.time)
        firstLabel = "1 $short"
        lastLabel = "$days $short"

        val target = when {
            isNow -> at(todayIndex + 1) - 84f - 3f
            isPast -> at(days) - 84f
            else -> 0f
        }
        // Design: the bus glides to its spot (720 ms, cubic-bezier(.3,.7,.2,1))
        busAnimator?.cancel()
        busAnimator = ValueAnimator.ofFloat(busX, target).apply {
            duration = 720
            interpolator = PathInterpolator(0.3f, 0.7f, 0.2f, 1f)
            addUpdateListener { busX = it.animatedValue as Float; invalidate() }
            start()
        }
        contentDescription = null
        invalidate()
    }

    // centre of a day's tick in design px (ticks are spread across 330 px starting at 14)
    private fun at(day: Int): Float {
        val step = if (days > 1) (330f - 6f) / (days - 1) else 0f
        return 14f + 3f + (day - 1) * step
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val w = MeasureSpec.getSize(widthMeasureSpec)
        val scale = minOf(1f, w / (CANVAS_W * dp))
        setMeasuredDimension(w, (CANVAS_H * dp * scale).toInt())
    }

    override fun onDetachedFromWindow() {
        busAnimator?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        val scale = minOf(1f, width / (CANVAS_W * dp))
        val u = dp * scale                                   // one design px
        canvas.save()
        canvas.translate((width - CANVAS_W * u) / 2f, 0f)

        scene.setBounds(0, 0, (358 * u).toInt(), (128 * u).toInt())
        scene.draw(canvas)

        val busLeft = busX * u
        bus.setBounds(busLeft.toInt(), (56 * u).toInt(), (busLeft + 86 * u).toInt(), ((56 + 50) * u).toInt())
        bus.draw(canvas)

        // ticks (top-aligned at 124)
        for (i in 0 until days) {
            val cx = at(i + 1) * u
            when {
                i == todayIndex -> {
                    tickPaint.color = GLOW
                    canvas.drawCircle(cx, (124 + 6) * u, 10 * u, tickPaint)
                    tickPaint.color = YELLOW
                    canvas.drawCircle(cx, (124 + 6) * u, 6 * u, tickPaint)
                }
                else -> {
                    val w = if (sundays[i]) 3f else 2f
                    val h = if (sundays[i]) 14f else 8f
                    tickPaint.color = if (sundays[i]) SUNDAY else TICK
                    rect.set(cx - w / 2 * u, 124 * u, cx + w / 2 * u, (124 + h) * u)
                    canvas.drawRoundRect(rect, 2 * u, 2 * u, tickPaint)
                }
            }
        }

        // labels (top 148, 12sp semibold)
        val baseline = 148 * u - labelPaint.ascent()
        labelPaint.color = LABEL
        labelPaint.textAlign = Paint.Align.LEFT
        canvas.drawText(firstLabel, 12 * u, baseline, labelPaint)
        labelPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText(lastLabel, (CANVAS_W - 12) * u, baseline, labelPaint)
        if (todayIndex >= 0) {
            labelPaint.color = INK
            labelPaint.textAlign = Paint.Align.CENTER
            canvas.drawText(context.getString(R.string.sc_msg_today), at(todayIndex + 1) * u, baseline, labelPaint)
        }
        canvas.restore()
    }

    private companion object {
        const val CANVAS_W = 358f
        const val CANVAS_H = 168f
        const val TICK = 0xFFC6D3E5.toInt()
        const val SUNDAY = 0xFFDE7F75.toInt()
        const val YELLOW = 0xFFFFC83D.toInt()
        const val GLOW = 0x47FFC83D                        // rgba(255,200,61,0.28)
        const val LABEL = 0xFF4E5B72.toInt()
        const val INK = 0xFF091C3E.toInt()
    }
}
