package com.vs.schoolmessenger.Utils

import com.vs.schoolmessenger.Utils.AppColors


import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.vs.schoolmessenger.R

class CustomPieChartView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val backgroundPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.GRAY
        style = Paint.Style.STROKE
        strokeWidth = 30f
        strokeCap = Paint.Cap.ROUND
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AppColors.get(R.color.color_ffa726) // Orange Color
        style = Paint.Style.STROKE
        strokeWidth = 30f
        strokeCap = Paint.Cap.ROUND
    }

    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.BLACK
        textSize = 30f
        typeface = ResourcesCompat.getFont(context, R.font.app_font_bold)
        textAlign = Paint.Align.CENTER
    }

    private val rect = RectF()
    private var progress = 0 // Now using Int instead of Float

    fun setProgress(value: Int) {
        progressPaint.color = if (value == 100) {
            ContextCompat.getColor(context, R.color.green)
        } else {
            AppColors.get(R.color.color_ffa726) // default orange
        }

        val animator = ValueAnimator.ofInt(0, value).apply {
            duration = 1500
            interpolator = DecelerateInterpolator()
            addUpdateListener { animation ->
                progress = animation.animatedValue as Int
                invalidate()
            }
        }
        animator.start()
    }


    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val centerX = width / 2f
        val centerY = height / 2f
        val radius = Math.min(centerX, centerY) * 0.8f
        rect.set(
            centerX - radius,
            centerY - radius,
            centerX + radius,
            centerY + radius
        )

        // Draw gray background ring
        canvas.drawArc(rect, 0f, 360f, false, backgroundPaint)

        // Draw progress ring
        val sweepAngle = (progress / 100f) * 360f // keep this as float for arc drawing
        canvas.drawArc(rect, -90f, sweepAngle, false, progressPaint)

        // Draw percentage text in center
        canvas.drawText("$progress%", centerX, centerY + textPaint.textSize / 3, textPaint)
    }
}

