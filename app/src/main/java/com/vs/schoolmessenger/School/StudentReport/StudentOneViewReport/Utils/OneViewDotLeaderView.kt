package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/** Row of dots that joins a label to its value on the Profile page. */
class OneViewDotLeaderView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) :
    View(context, attrs) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.sr_spoke)
    }

    override fun onDraw(canvas: Canvas) {
        val dot = height / 2f
        var x = dot
        while (x <= width - dot) {
            canvas.drawCircle(x, dot, dot, paint)
            x += height * 2
        }
    }
}
