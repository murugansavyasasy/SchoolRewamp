package com.vs.schoolmessenger.School.LessonPlan

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/** One part for each lesson plan, filled when it is completed. Too many to tell apart: one line. */
class LessonPlanTrackView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var completed = 0
    private var total = 0
    private val gap = resources.getDimension(R.dimen.four)
    private val smallestPart = resources.getDimension(R.dimen.six)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun show(completed: Int, total: Int) {
        this.total = total.coerceAtLeast(0)
        this.completed = completed.coerceIn(0, this.total)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (total == 0) return
        if (layoutDirection == LAYOUT_DIRECTION_RTL) canvas.scale(-1f, 1f, width / 2f, 0f)
        val filled = if (completed == total) R.color.sc_success else R.color.sc_primary_strong
        val part = (width - gap * (total - 1)) / total
        if (part < smallestPart) {
            drawPart(canvas, 0f, width.toFloat(), R.color.sc_tile_stroke)
            if (completed > 0) drawPart(canvas, 0f, width * completed / total.toFloat(), filled)
        } else {
            repeat(total) { i ->
                val start = i * (part + gap)
                drawPart(canvas, start, start + part, if (i < completed) filled else R.color.sc_tile_stroke)
            }
        }
    }

    private fun drawPart(canvas: Canvas, start: Float, end: Float, @ColorRes color: Int) {
        paint.color = ContextCompat.getColor(context, color)
        canvas.drawRoundRect(start, 0f, end, height.toFloat(), height / 2f, height / 2f, paint)
    }
}
