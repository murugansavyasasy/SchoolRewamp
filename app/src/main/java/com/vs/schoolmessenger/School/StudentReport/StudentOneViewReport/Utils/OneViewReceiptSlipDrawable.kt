package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R
import kotlin.math.roundToInt

/** White receipt paper: round corners on top, a torn zigzag edge at the bottom. */
class OneViewReceiptSlipDrawable(context: Context) : Drawable() {

    private val density = context.resources.displayMetrics.density
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.white)
    }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.2f * density
        strokeJoin = Paint.Join.ROUND
        color = ContextCompat.getColor(context, R.color.one_view_border)
    }
    private val path = Path()

    override fun onBoundsChange(bounds: android.graphics.Rect) {
        val half = edge.strokeWidth / 2f
        val left = bounds.left + half
        val top = bounds.top + half
        val right = bounds.right - half
        val bottom = bounds.bottom - half
        val corner = 16 * density
        val base = bottom - 8 * density
        val teeth = ((right - left) / (9 * density)).roundToInt().coerceAtLeast(1)
        val tooth = (right - left) / teeth
        path.reset()
        path.moveTo(left, base)
        path.lineTo(left, top + corner)
        path.arcTo(RectF(left, top, left + 2 * corner, top + 2 * corner), 180f, 90f)
        path.arcTo(RectF(right - 2 * corner, top, right, top + 2 * corner), 270f, 90f)
        path.lineTo(right, base)
        for (i in 0 until teeth) {
            path.lineTo(right - (i + 0.5f) * tooth, bottom)
            path.lineTo(right - (i + 1) * tooth, base)
        }
        path.close()
    }

    override fun draw(canvas: Canvas) {
        canvas.drawPath(path, fill)
        canvas.drawPath(path, edge)
    }

    override fun setAlpha(alpha: Int) {
        fill.alpha = alpha
        edge.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        fill.colorFilter = colorFilter
        edge.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
