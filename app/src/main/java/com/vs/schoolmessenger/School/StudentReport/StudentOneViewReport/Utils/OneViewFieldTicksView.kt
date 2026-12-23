package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/** One tick per profile field: tall blue ones for the filled fields, short grey ones for the rest. */
class OneViewFieldTicksView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    View(context, attrs) {

    private val density = resources.displayMetrics.density
    private val filledColor = ContextCompat.getColor(context, R.color.sc_primary_strong)
    private val emptyColor = ContextCompat.getColor(context, R.color.one_view_track)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private var filled = 0
    private var total = 0

    fun setCounts(filledFields: Int, totalFields: Int) {
        filled = filledFields
        total = totalFields
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        if (total <= 0) return
        val step = width.toFloat() / total
        val tick = step * 0.62f
        val corner = 1.2f * density
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        for (i in 0 until total) {
            val isFilled = i < filled
            val left = if (rtl) width - i * step - tick else i * step
            paint.color = if (isFilled) filledColor else emptyColor
            canvas.drawRoundRect(left, if (isFilled) 0f else 5 * density, left + tick, height.toFloat(), corner, corner, paint)
        }
    }
}
