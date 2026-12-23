package com.vs.schoolmessenger.School.LSRW.Utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/** Line-drawn face next to the score: its mouth bends from sad (0%) over straight (50%) to a smile (100%). */
class LsrwScoreFace @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val mouth = Path()
    private var line = ContextCompat.getColor(context, R.color.sc_lw_muted)
    private var fill = ContextCompat.getColor(context, R.color.sc_lw_track)
    private var score = 50

    fun show(score: Int, lineColor: Int, fillColor: Int) {
        this.score = score.coerceIn(0, 100)
        line = lineColor
        fill = fillColor
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val size = minOf(width, height).toFloat()
        val cx = width / 2f
        val cy = height / 2f
        paint.style = Paint.Style.FILL
        paint.color = fill
        canvas.drawCircle(cx, cy, size / 2, paint)

        paint.color = line
        canvas.drawCircle(cx - size * 0.16f, cy - size * 0.1f, size * 0.05f, paint)
        canvas.drawCircle(cx + size * 0.16f, cy - size * 0.1f, size * 0.05f, paint)

        val bend = (score - 50) / 50f // -1 sad .. 1 smile
        val mouthY = cy + size * (0.17f - 0.05f * bend)
        mouth.rewind()
        mouth.moveTo(cx - size * 0.2f, mouthY)
        mouth.quadTo(cx, mouthY + size * 0.26f * bend, cx + size * 0.2f, mouthY)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = size * 0.065f
        canvas.drawPath(mouth, paint)
    }
}
