package com.vs.schoolmessenger.School.LSRW.Utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.util.AttributeSet
import android.view.View
import androidx.appcompat.widget.AppCompatSeekBar
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import com.vs.schoolmessenger.R

/**
 * Score slider drawn as a rising sound level: bars up to the score are filled in the skill colour, with a handle
 * under them. It stays a real SeekBar (max 100, 1% steps), so touch, keyboard, TalkBack and RTL work as usual.
 */
class LsrwScoreMeter @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null
) : AppCompatSeekBar(context, attrs) {

    private companion object {
        const val BARS = 25 // 4% each
        const val LOWEST = 0.22f // height of the first bar, the last one is full height
    }

    private val density = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val offColor = ContextCompat.getColor(context, R.color.sc_lw_track)
    private val idleColor = ContextCompat.getColor(context, R.color.sc_lw_muted)

    var skillColor: Int = ContextCompat.getColor(context, R.color.sc_primary_strong)
        set(value) {
            field = value
            invalidate()
        }

    /** false until there is a score: the handle is grey and no bar is filled. */
    var hasScore = false
        set(value) {
            field = value
            invalidate()
        }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        // dragging from 0% must not start the system's back gesture
        ViewCompat.setSystemGestureExclusionRects(this, listOf(Rect(0, 0, width, height)))
    }

    @Synchronized
    override fun onDraw(canvas: Canvas) {
        val start = paddingLeft.toFloat()
        val track = (width - paddingLeft - paddingRight).toFloat()
        if (track <= 0f) return
        val rtl = layoutDirection == View.LAYOUT_DIRECTION_RTL
        val share = if (max > 0) progress / max.toFloat() else 0f
        fun x(at: Float) = start + track * (if (rtl) 1f - at else at)

        val radius = 11f * density
        val handleY = height - paddingBottom - radius
        val base = handleY - radius - 5f * density
        val tallest = base - paddingTop
        val barWidth = track / BARS * 0.58f

        paint.style = Paint.Style.FILL
        for (i in 0 until BARS) {
            val centre = x((i + 0.5f) / BARS)
            val barHeight = tallest * (LOWEST + (1f - LOWEST) * i / (BARS - 1))
            paint.color = if (hasScore && share * BARS > i) skillColor else offColor
            canvas.drawRoundRect(
                centre - barWidth / 2, base - barHeight, centre + barWidth / 2, base,
                barWidth / 2, barWidth / 2, paint
            )
        }

        val color = if (hasScore) skillColor else idleColor
        val handleX = x(share)
        paint.strokeWidth = 3f * density
        paint.strokeCap = Paint.Cap.ROUND
        paint.color = offColor
        canvas.drawLine(x(0f), handleY, x(1f), handleY, paint)
        paint.color = color
        canvas.drawLine(x(0f), handleY, handleX, handleY, paint)
        canvas.drawCircle(handleX, handleY, if (isPressed) radius else radius - density, paint)
        paint.color = Color.WHITE
        canvas.drawCircle(handleX, handleY, radius - 5f * density, paint)
    }
}
