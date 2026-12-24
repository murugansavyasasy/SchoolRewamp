package com.vs.schoolmessenger.School.DailyCollection

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.util.AttributeSet
import android.view.animation.PathInterpolator
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.view.doOnPreDraw
import com.vs.schoolmessenger.R
import kotlin.math.roundToInt

/** A till receipt: open at the top, where it leaves the printer, and torn in a zigzag at the bottom. */
class ReceiptPaperLayout(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {

    private val toothWidth = resources.getDimension(R.dimen.twenty_one)
    private val toothHeight = resources.getDimension(R.dimen.nine)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ContextCompat.getColor(context, R.color.white) }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.color_cbd6e6)
        style = Paint.Style.STROKE
        strokeWidth = resources.getDimension(R.dimen.one_point_five)
        strokeJoin = Paint.Join.ROUND
    }
    private val paper = Path()

    init {
        setWillNotDraw(false)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val inset = edge.strokeWidth / 2
        val steps = 2 * (w / toothWidth).roundToInt().coerceAtLeast(1)
        val step = (w - 2 * inset) / steps
        val tip = h - inset
        paper.reset()
        paper.moveTo(inset, 0f)
        for (i in 0..steps) paper.lineTo(inset + i * step, if (i % 2 == 0) tip - toothHeight else tip)
        paper.lineTo(w - inset, 0f)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawPath(paper, fill)
        canvas.drawPath(paper, edge)
    }

    /** The paper slides out of the printer. */
    fun print() {
        animate().cancel()
        doOnPreDraw {
            translationY = -height.toFloat()
            animate().translationY(0f)
                .setStartDelay(PRINT_DELAY_MS)
                .setDuration(PRINT_MS)
                .setInterpolator(PathInterpolator(0.3f, 0.7f, 0.2f, 1f))
        }
    }

    override fun onDetachedFromWindow() {
        animate().cancel()
        super.onDetachedFromWindow()
    }

    private companion object {
        const val PRINT_DELAY_MS = 220L
        const val PRINT_MS = 1100L
    }
}
