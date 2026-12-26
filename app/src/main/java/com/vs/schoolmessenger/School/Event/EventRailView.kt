package com.vs.schoolmessenger.School.Event

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.annotation.ColorRes
import androidx.annotation.DimenRes
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/** The way from today (open ring) to the event (filled ring), with one dot for each day in between. */
class EventRailView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var days = 1
    private val ring = px(R.dimen.nine)
    private val ringWidth = px(R.dimen.three)
    private val dot = px(R.dimen.three)
    private val line = paint(R.color.sc_tile_stroke).apply { strokeWidth = px(R.dimen.two) }
    private val dots = paint(R.color.sc_radio_ring)
    private val brand = paint(R.color.sc_primary_strong)
    private val white = paint(R.color.white)

    fun show(days: Int) {
        this.days = days.coerceAtLeast(1)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (layoutDirection == LAYOUT_DIRECTION_RTL) canvas.scale(-1f, 1f, width / 2f, 0f)
        val middle = height / 2f
        val way = width - 2 * ring
        canvas.drawLine(ring, middle, width - ring, middle, line)
        // far away: a dot for each week or month, whichever still fits
        STEPS.firstOrNull { way * it / days >= dot * MIN_GAP }?.let { step ->
            for (day in step until days step step) canvas.drawCircle(ring + way * day / days, middle, dot, dots)
        }
        canvas.drawCircle(ring, middle, ring, brand)
        canvas.drawCircle(ring, middle, ring - ringWidth, white)
        canvas.drawCircle(width - ring, middle, ring, brand)
        canvas.drawCircle(width - ring, middle, ringWidth, white)
    }

    private fun paint(@ColorRes color: Int) =
        Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = ContextCompat.getColor(context, color) }

    private fun px(@DimenRes id: Int) = resources.getDimension(id)

    private companion object {
        val STEPS = listOf(1, 7, 30)
        const val MIN_GAP = 4
    }
}
