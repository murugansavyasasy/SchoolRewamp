package com.vs.schoolmessenger.School.AbsenteesReport

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import com.vs.schoolmessenger.R

/**
 * One tile per student of a section: absent students in red with their initials, the others grey. A small class
 * fills one row; a bigger one gets smaller tiles on more rows.
 */
class AbsenteesSeatsView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private val gap = resources.getDimension(R.dimen.five)
    private val absentPaint = paint(R.color.sc_danger)
    private val presentPaint = paint(R.color.color_eef2f8)
    private val textPaint = paint(R.color.white).apply {
        textAlign = Paint.Align.CENTER
        typeface = ResourcesCompat.getFont(context, R.font.app_font_bold)
    }

    private var total = 0
    private var absent = 0
    private var initials: List<String> = emptyList()
    private var columns = 1

    private fun paint(colorId: Int) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, colorId) }

    /** Hidden when the class size is not known, or too big for a readable picture. */
    fun setSeats(total: Int, absent: Int) {
        this.total = total
        this.absent = absent
        initials = emptyList()
        isVisible = total in maxOf(absent, 1)..MAX_SEATS
        requestLayout()
        invalidate()
    }

    fun setInitials(initials: List<String>) {
        this.initials = initials
        invalidate()
    }

    private fun fitting(width: Int, tile: Int) =
        ((width + gap) / (resources.getDimension(tile) + gap)).toInt().coerceAtLeast(1)

    private val isOneRow get() = columns == total
    private val tileHeight get() = resources.getDimension(if (isOneRow) R.dimen.fourty_two else R.dimen.thirty_two)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        columns = if (total <= fitting(width, R.dimen.thirty_six)) total.coerceAtLeast(1)
        else fitting(width, R.dimen.thirty)
        val rows = (total + columns - 1) / columns
        setMeasuredDimension(width, (rows * (tileHeight + gap) - gap).toInt().coerceAtLeast(0))
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val tileWidth = (width + gap) / columns - gap
        val radius = resources.getDimension(if (isOneRow) R.dimen.eleven else R.dimen.eight)
        val isRtl = layoutDirection == LAYOUT_DIRECTION_RTL
        for (seat in 0 until total) {
            val column = seat % columns
            val left = (if (isRtl) columns - 1 - column else column) * (tileWidth + gap)
            val top = seat / columns * (tileHeight + gap)
            val isAbsent = seat < absent
            canvas.drawRoundRect(
                left, top, left + tileWidth, top + tileHeight, radius, radius,
                if (isAbsent) absentPaint else presentPaint
            )
            val text = initials.getOrNull(seat)
            if (isAbsent && text != null) drawInitials(canvas, text, left + tileWidth / 2, top + tileHeight / 2, tileWidth)
        }
    }

    private fun drawInitials(canvas: Canvas, text: String, centerX: Float, centerY: Float, tileWidth: Float) {
        textPaint.textSize = resources.getDimension(if (isOneRow) R.dimen.thirteen_sp else R.dimen.eleven_sp)
        // A large font size or wide letters still stay inside the tile
        val room = tileWidth - gap
        val needed = textPaint.measureText(text)
        if (needed > room) textPaint.textSize *= room / needed
        canvas.drawText(text, centerX, centerY - (textPaint.ascent() + textPaint.descent()) / 2, textPaint)
    }

    private companion object {
        const val MAX_SEATS = 100
    }
}
