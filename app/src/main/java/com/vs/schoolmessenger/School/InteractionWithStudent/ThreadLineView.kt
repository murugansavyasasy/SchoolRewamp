package com.vs.schoolmessenger.School.InteractionWithStudent

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/** The line from a question down to its reply. Dashed for a private reply. */
class ThreadLineView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private val bend = resources.getDimension(R.dimen.fourteen)
    private val dash = resources.getDimension(R.dimen.four)
    private val path = Path()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = resources.getDimension(R.dimen.one_point_five)
        color = ContextCompat.getColor(context, R.color.sc_art_card_stroke)
    }

    var isDashed = false
        set(value) {
            field = value
            paint.pathEffect = if (value) DashPathEffect(floatArrayOf(dash, dash), 0f) else null
            invalidate()
        }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (layoutDirection == LAYOUT_DIRECTION_RTL) canvas.scale(-1f, 1f, width / 2f, 0f)
        val left = paint.strokeWidth / 2
        val bottom = height - left
        val corner = minOf(bend, bottom, width - left)
        path.reset()
        path.moveTo(left, 0f)
        path.lineTo(left, bottom - corner)
        path.quadTo(left, bottom, left + corner, bottom)
        path.lineTo(width.toFloat(), bottom)
        canvas.drawPath(path, paint)
    }
}
