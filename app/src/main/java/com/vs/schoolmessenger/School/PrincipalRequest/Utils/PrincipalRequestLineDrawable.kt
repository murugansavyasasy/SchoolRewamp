package com.vs.schoolmessenger.School.PrincipalRequest.Utils

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable

// Vertical line of the Progress timeline: solid (next step done) or dashed (not done yet)
class PrincipalRequestLineDrawable(
    color: Int,
    private val widthPx: Float,
    dashed: Boolean,
    dashPx: Float,
    gapPx: Float
) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = widthPx
        this.color = color
        if (dashed) pathEffect = DashPathEffect(floatArrayOf(dashPx, gapPx), 0f)
    }
    private val path = Path()

    override fun draw(canvas: Canvas) {
        val b = bounds
        val x = b.exactCenterX()
        path.reset()
        path.moveTo(x, b.top.toFloat())
        path.lineTo(x, b.bottom.toFloat())
        canvas.drawPath(path, paint)
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
