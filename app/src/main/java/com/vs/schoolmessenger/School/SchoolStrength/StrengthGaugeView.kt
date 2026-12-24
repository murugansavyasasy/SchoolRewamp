package com.vs.schoolmessenger.School.SchoolStrength

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/** Half circle split between staffs and students, with a mark at 50%; an empty track without data. */
class StrengthGaugeView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private val ringWidth = resources.getDimension(R.dimen.twenty_two)
    private val markLength = resources.getDimension(R.dimen.thirty_six)
    private val aboveRing = resources.getDimension(R.dimen.eight)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = ringWidth
    }
    private val mark = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.sc_ink)
        strokeWidth = resources.getDimension(R.dimen.one_point_five)
    }
    private var staff = 0
    private var students = 0
    private var staffColor = 0
    private var studentColor = 0

    fun setStrength(staff: Int, students: Int, style: StrengthStyle) {
        this.staff = staff
        this.students = students
        staffColor = style.staff
        studentColor = style.student
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(width, (width / 2 + aboveRing).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val total = staff + students
        if (total <= 0) {
            drawArc(canvas, 0f, HALF, ContextCompat.getColor(context, R.color.sc_nav_hairline))
            return
        }
        val split = HALF * staff / total
        val gap = if (staff > 0 && students > 0) GAP / 2 else 0f
        val checkpoint = canvas.save()
        if (layoutDirection == LAYOUT_DIRECTION_RTL) canvas.scale(-1f, 1f, width / 2f, 0f)
        if (staff > 0) drawArc(canvas, 0f, split - gap, staffColor)
        if (students > 0) drawArc(canvas, split + gap, HALF, studentColor)
        canvas.restoreToCount(checkpoint)
        canvas.drawLine(width / 2f, 0f, width / 2f, markLength, mark)
    }

    /** Angles run from the start side (0) to the end side (180). */
    private fun drawArc(canvas: Canvas, from: Float, to: Float, color: Int) {
        val inset = ringWidth / 2
        ring.color = color
        canvas.drawArc(
            inset, aboveRing + inset, width - inset, aboveRing + width - inset,
            HALF + from, (to - from).coerceAtLeast(MIN_SWEEP), false, ring
        )
    }

    private companion object {
        const val HALF = 180f
        const val GAP = 1.6f
        const val MIN_SWEEP = 0.5f
    }
}
