package com.vs.schoolmessenger.School.SchoolStrength

import android.content.res.Resources
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.Shader
import android.graphics.drawable.Drawable
import androidx.core.graphics.ColorUtils
import com.vs.schoolmessenger.R

/** The students part of the upper bar opening down to the full width of the lower bar. */
class StrengthFunnelDrawable(
    resources: Resources,
    private val color: Int,
    private val startOffset: Float,
    private val isRtl: Boolean
) : Drawable() {

    private val dash = resources.getDimension(R.dimen.three)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(this@StrengthFunnelDrawable.color, EDGE_ALPHA)
        style = Paint.Style.STROKE
        strokeWidth = resources.getDimension(R.dimen.one)
        pathEffect = DashPathEffect(floatArrayOf(dash, dash), 0f)
    }

    override fun draw(canvas: Canvas) {
        val right = bounds.width().toFloat()
        val bottom = bounds.height().toFloat()
        val lineInset = edge.strokeWidth / 2
        fill.shader = LinearGradient(
            0f, 0f, 0f, bottom,
            ColorUtils.setAlphaComponent(color, TOP_ALPHA), ColorUtils.setAlphaComponent(color, BOTTOM_ALPHA),
            Shader.TileMode.CLAMP
        )
        val checkpoint = canvas.save()
        if (isRtl) canvas.scale(-1f, 1f, right / 2, 0f)
        canvas.drawPath(line(startOffset to 0f, right to 0f, right to bottom, 0f to bottom), fill)
        canvas.drawPath(line(startOffset to 0f, 0f to bottom), edge)
        canvas.drawPath(line(right - lineInset to 0f, right - lineInset to bottom), edge)
        canvas.restoreToCount(checkpoint)
    }

    private fun line(vararg points: Pair<Float, Float>) = Path().apply {
        points.forEachIndexed { index, (x, y) -> if (index == 0) moveTo(x, y) else lineTo(x, y) }
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val TOP_ALPHA = 46
        const val BOTTOM_ALPHA = 10
        const val EDGE_ALPHA = 115
    }
}
