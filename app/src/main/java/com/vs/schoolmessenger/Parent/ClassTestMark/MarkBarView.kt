package com.vs.schoolmessenger.Parent.ClassTestMark

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.animation.PathInterpolator
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/** Marks as a bar from zero to the maximum. The dark line is the minimum mark; more parts stand side by side. */
class MarkBarView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    /** [share] is the filled part, from 0 to 1. */
    class Part(val share: Float, @ColorRes val color: Int)

    private var parts = emptyList<Part>()
    private var minimum: Float? = null
    private var grown = 1f

    private val barHeight = resources.getDimension(R.dimen.eight)
    private val gap = resources.getDimension(R.dimen.three)
    private val lineWidth = resources.getDimension(R.dimen.two)
    private val lineInset = resources.getDimension(R.dimen.two)
    private val lineOutline = resources.getDimension(R.dimen.one_point_five)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    private val growth = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = GROW_MS
        interpolator = PathInterpolator(0.2f, 0.7f, 0.2f, 1f)
        addUpdateListener {
            grown = it.animatedValue as Float
            invalidate()
        }
    }

    fun show(parts: List<Part>, minimum: Float? = null) {
        this.parts = parts
        this.minimum = minimum
        growth.start()
    }

    override fun onDetachedFromWindow() {
        growth.end()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (parts.isEmpty()) return
        if (layoutDirection == LAYOUT_DIRECTION_RTL) canvas.scale(-1f, 1f, width / 2f, 0f)
        val partWidth = (width - gap * (parts.size - 1)) / parts.size
        parts.forEachIndexed { index, part ->
            val start = index * (partWidth + gap)
            drawBar(canvas, start, partWidth, R.color.sc_nav_hairline)
            drawBar(canvas, start, partWidth * part.share.coerceIn(0f, 1f) * grown, part.color)
        }
        minimum?.let { drawMinimum(canvas, width * it.coerceIn(0f, 1f)) }
    }

    private fun drawBar(canvas: Canvas, start: Float, length: Float, @ColorRes color: Int) {
        if (length <= 0f) return
        val top = (height - barHeight) / 2
        paint.color = ContextCompat.getColor(context, color)
        canvas.drawRoundRect(start, top, start + length, top + barHeight, barHeight / 2, barHeight / 2, paint)
    }

    private fun drawMinimum(canvas: Canvas, center: Float) {
        val start = (center - lineWidth / 2).coerceIn(0f, width - lineWidth)
        val top = lineInset
        val bottom = height - lineInset
        paint.color = ContextCompat.getColor(context, R.color.white)
        canvas.drawRect(start - lineOutline, top - lineOutline, start + lineWidth + lineOutline, bottom + lineOutline, paint)
        paint.color = ContextCompat.getColor(context, R.color.sc_ink)
        canvas.drawRoundRect(start, top, start + lineWidth, bottom, lineWidth / 2, lineWidth / 2, paint)
    }

    private companion object {
        const val GROW_MS = 620L
    }
}
