package com.vs.schoolmessenger.School.SchoolStrength

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import android.view.animation.PathInterpolator
import androidx.core.content.ContextCompat
import androidx.core.view.doOnPreDraw
import com.vs.schoolmessenger.R

/** One rounded bar split by counts, in reading direction; an empty track when every count is 0. */
class StrengthBarView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    data class Part(val count: Int, val color: Int)

    private val gap = resources.getDimension(R.dimen.three)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val shape = Path()
    private var parts = emptyList<Part>()

    fun setParts(vararg all: Part) {
        parts = all.filter { it.count > 0 }
        invalidate()
    }

    /** Where the part of [color] starts, measured from the start side; null when it has nothing to show. */
    fun startOf(color: Int): Float? {
        val index = parts.indexOfFirst { it.color == color }
        if (index < 0) return null
        return parts.take(index).sumOf { (widthOf(it) + gap).toDouble() }.toFloat()
    }

    private fun widthOf(part: Part): Float {
        val room = width - gap * (parts.size - 1)
        return room * part.count / parts.sumOf { it.count }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (parts.isEmpty()) {
            drawPart(canvas, 0f, width.toFloat(), ContextCompat.getColor(context, R.color.sc_nav_hairline), true, true)
            return
        }
        if (layoutDirection == LAYOUT_DIRECTION_RTL) canvas.scale(-1f, 1f, width / 2f, 0f)
        var start = 0f
        parts.forEachIndexed { index, part ->
            val end = start + widthOf(part)
            drawPart(canvas, start, end, part.color, index == 0, index == parts.lastIndex)
            start = end + gap
        }
    }

    private fun drawPart(canvas: Canvas, start: Float, end: Float, color: Int, isFirst: Boolean, isLast: Boolean) {
        val round = height / 2f
        val first = if (isFirst) round else 0f
        val last = if (isLast) round else 0f
        shape.reset()
        shape.addRoundRect(
            start, 0f, end, height.toFloat(),
            floatArrayOf(first, first, last, last, last, last, first, first), Path.Direction.CW
        )
        paint.color = color
        canvas.drawPath(shape, paint)
    }

    /** The bar grows from its start side. */
    fun grow() {
        animate().cancel()
        scaleX = 0f
        doOnPreDraw {
            pivotX = if (layoutDirection == LAYOUT_DIRECTION_RTL) width.toFloat() else 0f
            animate().scaleX(1f).setDuration(GROW_MS).setInterpolator(PathInterpolator(0.2f, 0.8f, 0.2f, 1f))
        }
    }

    override fun onDetachedFromWindow() {
        animate().cancel()
        super.onDetachedFromWindow()
    }

    private companion object {
        const val GROW_MS = 700L
    }
}
