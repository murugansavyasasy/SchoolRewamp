package com.vs.schoolmessenger.Parent.BusTracking

import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/** The line of a route beside one stop: full where the bus has been, dashed where it still goes. */
class RouteLineView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    private var stop = RouteStop.FIRST
    private val middleOfStop = resources.getDimension(R.dimen.fourteen)
    private val line = Path() // a dashed drawLine is a full line below Android 9
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val dashes = DashPathEffect(
        floatArrayOf(resources.getDimension(R.dimen.six), resources.getDimension(R.dimen.four)), 0f
    )

    fun show(stop: RouteStop) {
        this.stop = stop
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (!stop.isFirst) drawPart(canvas, 0f, middleOfStop, stop.isReached)
        if (!stop.isLast) drawPart(canvas, middleOfStop, height.toFloat(), stop.isNextReached)
    }

    private fun drawPart(canvas: Canvas, top: Float, bottom: Float, isDone: Boolean) {
        paint.strokeWidth = width.toFloat()
        paint.color = ContextCompat.getColor(context, if (isDone) R.color.sc_success else R.color.sc_art_line)
        paint.pathEffect = if (isDone) null else dashes
        line.rewind()
        line.moveTo(width / 2f, top)
        line.lineTo(width / 2f, bottom)
        canvas.drawPath(line, paint)
    }
}
