package com.vs.schoolmessenger.School.AbsenteesMarking

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Drawable
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/**
 * Redesign (roster summary card): one 24dp "seat" per student, in the order present, on duty, absent, wrapping onto
 * more rows and aligned to the end like the design's flex-wrap row (gap 6dp). Present = green fill with a white
 * check, on duty = #FFF4D6 fill with a 1.5dp #E7C471 ring and a briefcase, absent = white with a 1.5dp #E2A39C ring
 * and a red x. The counts come from AbsenteesStudentMark.isCountAttendance() (the same counts as the tiles).
 * Decorative only: the count tiles carry the numbers for accessibility.
 */
class AttendanceSeatsView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density
    private val seat = 24 * density
    private val gap = 6 * density
    private val ring = 1.5f * density

    private var present = 0
    private var onDuty = 0
    private var absent = 0
    private val total get() = present + onDuty + absent

    private val presentFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.sc_success)
    }
    private val odFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.sc_whats_new_bg)
    }
    private val absentFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.white)
    }
    private val odRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = ring
        color = ContextCompat.getColor(context, R.color.sc_atr_seat_od_ring)
    }
    private val absentRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = ring
        color = ContextCompat.getColor(context, R.color.sc_atr_seat_absent_ring)
    }

    private val checkIcon: Drawable? = ContextCompat.getDrawable(context, R.drawable.ic_sc_check_bold_white)?.mutate()
    private val briefcaseIcon: Drawable? = ContextCompat.getDrawable(context, R.drawable.ic_sc_at_briefcase)?.mutate()
    private val crossIcon: Drawable? = ContextCompat.getDrawable(context, R.drawable.ic_sc_x_bold)?.mutate()?.apply {
        setTint(ContextCompat.getColor(context, R.color.sc_danger))
    }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    /** Updates the seats; counts as shown in the Present / On Duty / Absent tiles. */
    fun setCounts(present: Int, onDuty: Int, absent: Int) {
        if (this.present == present && this.onDuty == onDuty && this.absent == absent) return
        val rowsBefore = rowsFor(width)
        this.present = present.coerceAtLeast(0)
        this.onDuty = onDuty.coerceAtLeast(0)
        this.absent = absent.coerceAtLeast(0)
        if (width == 0 || rowsFor(width) != rowsBefore) requestLayout()
        invalidate()
    }

    private fun perRow(width: Int): Int {
        val usable = width - paddingStart - paddingEnd
        return ((usable + gap) / (seat + gap)).toInt().coerceAtLeast(1)
    }

    private fun rowsFor(width: Int): Int {
        if (total == 0 || width <= 0) return 0
        val per = perRow(width)
        return (total + per - 1) / per
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val rows = rowsFor(width)
        val height = if (rows == 0) 0 else (rows * seat + (rows - 1) * gap).toInt() + paddingTop + paddingBottom
        setMeasuredDimension(width, resolveSize(height, heightMeasureSpec))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (total == 0) return
        val per = perRow(width)
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        val radius = seat / 2f
        for (i in 0 until total) {
            val row = i / per
            val col = i % per
            val inRow = minOf(per, total - row * per)
            // end-aligned row: in LTR the row ends at the right edge, in RTL at the left edge
            val rowWidth = inRow * seat + (inRow - 1) * gap
            val startOffset = col * (seat + gap)
            val left = if (rtl) paddingStart + rowWidth - startOffset - seat
            else width - paddingEnd - rowWidth + startOffset
            val top = paddingTop + row * (seat + gap)
            val cx = left + radius
            val cy = top + radius
            when {
                i < present -> {
                    canvas.drawCircle(cx, cy, radius, presentFill)
                    drawIcon(canvas, checkIcon, cx, cy, 13)
                }
                i < present + onDuty -> {
                    canvas.drawCircle(cx, cy, radius, odFill)
                    canvas.drawCircle(cx, cy, radius - ring / 2f, odRing)
                    drawIcon(canvas, briefcaseIcon, cx, cy, 13)
                }
                else -> {
                    canvas.drawCircle(cx, cy, radius, absentFill)
                    canvas.drawCircle(cx, cy, radius - ring / 2f, absentRing)
                    drawIcon(canvas, crossIcon, cx, cy, 12)
                }
            }
        }
    }

    private fun drawIcon(canvas: Canvas, icon: Drawable?, cx: Float, cy: Float, sizeDp: Int) {
        icon ?: return
        val half = (sizeDp * density / 2f).toInt()
        icon.setBounds((cx - half).toInt(), (cy - half).toInt(), (cx + half).toInt(), (cy + half).toInt())
        icon.draw(canvas)
    }
}
