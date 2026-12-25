package com.vs.schoolmessenger.School.ApproveStaffLeaveRequest

import android.animation.Keyframe
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.vs.schoolmessenger.R

/**
 * No staff leave requests: an empty letter tray with its label, and an approval stamp that comes down on its pad.
 * Drawn in the units of the design (390 x 356), scaled to the width of the page.
 */
class LeaveTrayView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private val tray = art(R.drawable.art_leave_tray)
    private val stamp = art(R.drawable.art_leave_stamp)
    private val label = context.getString(R.string.sc_leave_tray_label)
    private val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.LINEAR_TEXT_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.white)
        typeface = ResourcesCompat.getFont(context, R.font.app_font_bold)
        textSize = LABEL_SIZE
        // a longer language gets smaller letters, so the label stays on the front of the tray
        textSize *= (LABEL_ROOM / measureText(label)).coerceAtMost(1f)
    }
    private val alongTheFront = Matrix().apply {
        setValues(floatArrayOf(0.866f, 0f, LABEL_X, 0.5f, 1f, LABEL_Y, 0f, 0f, 1f))
    }
    private val maxArtWidth = resources.getDimension(R.dimen.four_fifty_six)

    private var stampLift = STAMP_START
    private val stampDown = ValueAnimator.ofPropertyValuesHolder(
        PropertyValuesHolder.ofKeyframe(
            "lift",
            Keyframe.ofFloat(0f, STAMP_START),
            keyframe(0.55f, 0f), keyframe(0.7f, STAMP_BOUNCE), keyframe(1f, 0f)
        )
    ).apply {
        duration = STAMP_MILLIS
        startDelay = STAMP_DELAY_MILLIS
        interpolator = LinearInterpolator() // each step has its own easing
        addUpdateListener {
            stampLift = it.animatedValue as Float
            invalidate()
        }
    }

    private fun keyframe(at: Float, lift: Float) =
        Keyframe.ofFloat(at, lift).apply { interpolator = PathInterpolator(0.4f, 0f, 0.3f, 1f) }

    private fun art(id: Int) = AppCompatResources.getDrawable(context, id)
        ?.apply { setBounds(ART_LEFT, 0, ART_LEFT + ART_WIDTH, DESIGN_HEIGHT) }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        setMeasuredDimension(width, (DESIGN_HEIGHT * scale(width)).toInt())
    }

    private fun scale(width: Int) = minOf(width.toFloat(), maxArtWidth) / DESIGN_WIDTH

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val scale = scale(width)
        canvas.save()
        canvas.translate((width - DESIGN_WIDTH * scale) / 2, 0f)
        canvas.scale(scale, scale)
        tray?.draw(canvas)
        canvas.save()
        canvas.concat(alongTheFront)
        canvas.drawText(label, 0f, 0f, labelPaint)
        canvas.restore()
        canvas.translate(0f, stampLift)
        stamp?.draw(canvas)
        canvas.restore()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        stampDown.start()
    }

    override fun onDetachedFromWindow() {
        stampDown.cancel()
        super.onDetachedFromWindow()
    }

    private companion object {
        const val DESIGN_WIDTH = 390
        const val DESIGN_HEIGHT = 356

        // the floor under the tray is wider than the page
        const val ART_LEFT = -12
        const val ART_WIDTH = 492

        const val LABEL_X = 89f
        const val LABEL_Y = 162.4f
        const val LABEL_SIZE = 10.5f
        const val LABEL_ROOM = 146f

        const val STAMP_START = -34f
        const val STAMP_BOUNCE = -3f
        const val STAMP_MILLIS = 700L
        const val STAMP_DELAY_MILLIS = 350L
    }
}
