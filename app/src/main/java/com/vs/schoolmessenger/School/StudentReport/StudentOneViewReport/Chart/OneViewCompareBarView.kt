package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Chart

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/**
 * One "You vs class" bar (design: OneViewExamDetail): light track, the student's % bar, and two
 * 4dp markers for class average (orange) and class highest (green) with a white outline.
 */
class OneViewCompareBarView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private var you: Float? = null
    private var average: Float? = null
    private var highest: Float? = null

    private val density = resources.displayMetrics.density
    private fun dp(v: Float) = v * density

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.one_view_blue_light)
    }
    private val youPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.sc_primary_strong)
    }
    private val avgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.one_view_orange)
    }
    private val highPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.one_view_green)
    }
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.white)
    }

    fun setValues(you: Float?, average: Float?, highest: Float?) {
        this.you = you
        this.average = average
        this.highest = highest
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(MeasureSpec.getSize(widthMeasureSpec), dp(18f).toInt())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val barTop = dp(4f)
        val barBottom = barTop + dp(10f)

        drawRightRounded(canvas, RectF(0f, barTop, w, barBottom), trackPaint)
        you?.let {
            val bw = maxOf(dp(2f), w * it.coerceIn(0f, 100f) / 100f)
            drawRightRounded(canvas, RectF(0f, barTop, bw, barBottom), youPaint)
        }
        average?.let { drawMarker(canvas, w * it.coerceIn(0f, 100f) / 100f, avgPaint) }
        highest?.let { drawMarker(canvas, w * it.coerceIn(0f, 100f) / 100f, highPaint) }
    }

    // 4dp × 18dp marker centred on x, kept inside the view, with a 2dp white outline.
    private fun drawMarker(canvas: Canvas, x: Float, paint: Paint) {
        val half = dp(2f)
        val left = (x - half).coerceIn(0f, width - 2 * half)
        val radius = dp(2f)
        canvas.drawRoundRect(
            RectF(left - dp(2f), 0f, left + 2 * half + dp(2f), height.toFloat()),
            radius + dp(2f), radius + dp(2f), outlinePaint
        )
        canvas.drawRoundRect(RectF(left, 0f, left + 2 * half, height.toFloat()), radius, radius, paint)
    }

    private fun drawRightRounded(canvas: Canvas, rect: RectF, paint: Paint) {
        val r = minOf(dp(4f), rect.width() / 2)
        val path = Path().apply {
            addRoundRect(rect, floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f), Path.Direction.CW)
        }
        canvas.drawPath(path, paint)
    }
}
