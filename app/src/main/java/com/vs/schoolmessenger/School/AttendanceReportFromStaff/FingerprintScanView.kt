package com.vs.schoolmessenger.School.AttendanceReportFromStaff

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import android.view.animation.PathInterpolator
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import com.vs.schoolmessenger.R

/** A fingerprint in a scanner frame; [scan] moves the light over it once. */
class FingerprintScanView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private val frameSize = resources.getDimension(R.dimen.thirty)
    private val frameRadius = resources.getDimension(R.dimen.twele)
    private val fingerprint = ContextCompat.getDrawable(context, R.drawable.ic_sc_fingerprint_light)
    private val fingerprintSize = resources.getDimensionPixelSize(R.dimen.hundred_eighteen)
    private val beamInset = resources.getDimension(R.dimen.twele)
    private val beamTop = resources.getDimension(R.dimen.eighteen)
    private val beamHeight = resources.getDimension(R.dimen.three)
    private val glowRadius = resources.getDimension(R.dimen.fourteen)
    private val beamColor = ContextCompat.getColor(context, R.color.PrimaryColor)

    private val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = resources.getDimension(R.dimen.three)
        color = ContextCompat.getColor(context, R.color.sc_primary_strong)
    }
    private val beamPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val corner = Path()
    private val beam = RectF()
    private var progress = 0f

    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = SCAN_MS
        startDelay = SCAN_DELAY_MS
        interpolator = PathInterpolator(0.45f, 0f, 0.35f, 1f)
        addUpdateListener {
            progress = it.animatedValue as Float
            invalidate()
        }
    }

    fun scan() {
        animator.cancel()
        progress = 0f
        animator.start()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val edge = framePaint.strokeWidth / 2
        corner.reset()
        corner.moveTo(edge, frameSize)
        corner.lineTo(edge, edge + frameRadius)
        corner.arcTo(RectF(edge, edge, edge + 2 * frameRadius, edge + 2 * frameRadius), 180f, 90f)
        corner.lineTo(frameSize, edge)

        val left = (w - fingerprintSize) / 2
        val top = (h - fingerprintSize) / 2
        fingerprint?.setBounds(left, top, left + fingerprintSize, top + fingerprintSize)

        val clear = ColorUtils.setAlphaComponent(beamColor, Color.TRANSPARENT)
        beamPaint.shader = LinearGradient(
            beamInset, 0f, w - beamInset, 0f,
            intArrayOf(clear, beamColor, beamColor, clear), floatArrayOf(0f, 0.3f, 0.7f, 1f), Shader.TileMode.CLAMP
        )
        glowPaint.shader = RadialGradient(
            w / 2f, 0f, (w / 2f - beamInset).coerceAtLeast(1f),
            ColorUtils.setAlphaComponent(beamColor, GLOW_ALPHA), clear, Shader.TileMode.CLAMP
        )
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        repeat(CORNERS) {
            canvas.drawPath(corner, framePaint)
            canvas.rotate(360f / CORNERS, width / 2f, height / 2f)
        }
        fingerprint?.draw(canvas)
        drawBeam(canvas)
    }

    private fun drawBeam(canvas: Canvas) {
        val alpha = (minOf(progress, 1 - progress) / FADE_PART).coerceIn(0f, 1f)
        if (alpha == 0f) return
        val travel = height - 2 * beamTop - beamHeight
        val y = beamTop + travel * progress + beamHeight / 2
        glowPaint.alpha = (alpha * 255).toInt()
        beamPaint.alpha = (alpha * 255).toInt()
        val reach = width / 2f - beamInset
        val checkpoint = canvas.save()
        canvas.translate(0f, y)
        beam.set(beamInset, -beamHeight / 2, width - beamInset, beamHeight / 2)
        canvas.drawRoundRect(beam, beamHeight / 2, beamHeight / 2, beamPaint)
        canvas.scale(1f, glowRadius / reach)
        canvas.drawCircle(width / 2f, 0f, reach, glowPaint)
        canvas.restoreToCount(checkpoint)
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    private companion object {
        const val CORNERS = 4
        const val SCAN_MS = 1500L
        const val SCAN_DELAY_MS = 250L
        const val FADE_PART = 0.12f
        const val GLOW_ALPHA = 115
    }
}
