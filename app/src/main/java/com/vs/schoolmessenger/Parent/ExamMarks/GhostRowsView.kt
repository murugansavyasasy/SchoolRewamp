package com.vs.schoolmessenger.Parent.ExamMarks

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/** Pale outlines of the rows that will stand here once the school publishes something. */
class GhostRowsView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var isTimetable = true

    private val gutter = resources.getDimension(R.dimen.sixteen)
    private val outline = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = resources.getDimension(R.dimen.one_point_five)
    }
    private val dashes = DashPathEffect(
        floatArrayOf(resources.getDimension(R.dimen.four), resources.getDimension(R.dimen.three)), 0f
    )

    /** One wide button in a row of the timetable, two small ones in a row of the marks. */
    fun show(isTimetable: Boolean) {
        this.isTimetable = isTimetable
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (layoutDirection == LAYOUT_DIRECTION_RTL) canvas.scale(-1f, 1f, width / 2f, 0f)
        val names = if (isTimetable) TIMETABLE_NAMES else MARKS_NAMES
        val rowHeight = resources.getDimension(if (isTimetable) R.dimen.eighty_four else R.dimen.sixty_eight)
        names.forEachIndexed { row, name ->
            drawRow(canvas, row * rowHeight, rowHeight, name, alpha = 1f - row * MOST_FADED / names.lastIndex)
        }
    }

    private fun drawRow(canvas: Canvas, top: Float, rowHeight: Float, name: Float, alpha: Float) {
        val middle = top + rowHeight / 2
        val bottom = top + rowHeight
        val buttonWidth = resources.getDimension(if (isTimetable) R.dimen.one_twenty else R.dimen.fifty_two)
        val gap = resources.getDimension(R.dimen.twele)
        var end = width - gutter

        use(R.color.sc_radio_ring, alpha)
        outline.pathEffect = if (isTimetable) dashes else null
        repeat(if (isTimetable) 1 else 2) {
            drawButton(canvas, end - buttonWidth, middle, end)
            end -= buttonWidth + gap
        }
        outline.pathEffect = null
        canvas.drawLine(gutter, middle, gutter + (end - gutter) * name, middle, outline)
        use(R.color.sc_nav_hairline, alpha)
        canvas.drawLine(gutter, bottom, width - gutter, bottom, outline)
    }

    private fun drawButton(canvas: Canvas, start: Float, middle: Float, end: Float) {
        val half = resources.getDimension(if (isTimetable) R.dimen.fourty_eight else R.dimen.thirty_eight) / 2
        val corner = resources.getDimension(if (isTimetable) R.dimen.eight else R.dimen.six)
        canvas.drawRoundRect(start, middle - half, end, middle + half, corner, corner, outline)
    }

    private fun use(color: Int, alpha: Float) {
        outline.color = ContextCompat.getColor(context, color)
        outline.alpha = (alpha * OPAQUE).toInt()
    }

    private companion object {
        const val OPAQUE = 255
        const val MOST_FADED = 0.75f // of the last row

        // lengths of the names, as a share of the room before the buttons
        val TIMETABLE_NAMES = listOf(0.6f, 0.49f, 0.66f)
        val MARKS_NAMES = listOf(0.62f, 0.48f, 0.78f, 0.56f, 0.7f, 0.44f)
    }
}
