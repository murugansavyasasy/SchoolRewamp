package com.vs.schoolmessenger.School.FeePendingReport

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import com.vs.schoolmessenger.R
import kotlin.math.roundToInt

/**
 * Share of the total pending fee, drawn with the objects of the empty page: a money jar per fee category, a drawer
 * per class. It is as full as its share, and its label carries the percentage.
 */
class FeePendingShareView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = colorOf(R.color.sc_ink)
        textAlign = Paint.Align.CENTER
        typeface = ResourcesCompat.getFont(context, R.font.app_font_bold)
    }
    private val box = RectF()
    private val glass = Path()

    private var isDrawer = false
    private var accent = 0
    private var level = 0f
    private var shareText = ""
    private var animator: ValueAnimator? = null

    /** [percent] is null when the share is not known: the jar or drawer stays empty, with a blank label. */
    fun show(isDrawer: Boolean, position: Int, percent: Float?) {
        this.isDrawer = isDrawer
        accent = colorOf(if (isDrawer) R.color.sc_art_amber else LIDS[position % LIDS.size])
        shareText = when {
            percent == null -> ""
            percent > 0f && percent < 1f -> context.getString(R.string.sc_fp_below_one_percent)
            // As text, so the digits match the amounts of the API in every language
            else -> context.getString(R.string.sc_fp_percent, percent.roundToInt().toString())
        }
        contentDescription = if (percent == null) null else context.getString(R.string.sc_fp_share_cd, shareText)
        fillTo(if (percent == null || percent == 0f) 0f else (percent / 100f).coerceIn(SMALLEST_LEVEL, 1f))
    }

    private fun fillTo(target: Float) {
        animator?.cancel()
        animator = ValueAnimator.ofFloat(0f, target).apply {
            duration = FILL_MS
            interpolator = DecelerateInterpolator()
            addUpdateListener {
                level = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    override fun onDetachedFromWindow() {
        animator?.end()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val scale = minOf(width / ART_WIDTH, height / ART_HEIGHT)
        canvas.save()
        canvas.scale(scale, scale)
        if (isDrawer) drawDrawer(canvas) else drawJar(canvas)
        canvas.restore()
    }

    private fun drawJar(canvas: Canvas) {
        box.set(1f, 12f, 59f, 71f)
        drawBox(canvas, 10f, R.color.sc_art_glass)
        glass.reset()
        glass.addRoundRect(box, 10f, 10f, Path.Direction.CW)
        canvas.save()
        canvas.clipPath(glass)
        drawMoney(canvas, bottom = box.bottom, room = box.height())
        canvas.restore()
        setStroke(R.color.white, 4f)
        canvas.drawLine(9f, 22f, 9f, 61f, stroke)
        setStroke(R.color.sc_art_line, 1.6f)
        canvas.drawPath(glass, stroke)

        fill.color = accent
        canvas.drawRoundRect(8f, 0f, 52f, 12f, 4f, 4f, fill)
        fill.color = ColorUtils.setAlphaComponent(colorOf(R.color.white), LID_SHINE_ALPHA)
        canvas.drawRoundRect(23f, 2f, 37f, 5f, 1.5f, 1.5f, fill)
        drawLabel(canvas, centerY = 43f)
    }

    private fun drawDrawer(canvas: Canvas) {
        box.set(4f, 0f, 56f, 71f)
        drawBox(canvas, 8f, R.color.sc_primary_strong)
        box.set(8f, 4f, 52f, 67f)
        drawBox(canvas, 5f, R.color.sc_row_open)
        drawMoney(canvas, bottom = DRAWER_TOP, room = DRAWER_TOP - box.top)

        box.set(1f, DRAWER_TOP, 59f, 65f)
        drawBox(canvas, 5f, R.color.white)
        setStroke(R.color.sr_spoke, 1.5f)
        canvas.drawRoundRect(box, 5f, 5f, stroke)
        box.set(21f, 58.5f, 39f, 61.5f)
        drawBox(canvas, 1.5f, R.color.sc_ink_disabled)
        drawLabel(canvas, centerY = 47f)
    }

    /** A soft fill with a solid surface line, [level] of [room] high, as wide as [box]. */
    private fun drawMoney(canvas: Canvas, bottom: Float, room: Float) {
        if (level <= 0f) return
        val surface = bottom - room * level
        fill.color = ColorUtils.setAlphaComponent(accent, FILL_ALPHA)
        canvas.drawRect(box.left, surface, box.right, bottom, fill)
        fill.color = accent
        canvas.drawRect(box.left, surface, box.right, minOf(surface + 2f, bottom), fill)
    }

    private fun drawLabel(canvas: Canvas, centerY: Float) {
        box.set(9f, centerY - 9f, 51f, centerY + 9f)
        drawBox(canvas, 4f, R.color.white)
        setStroke(R.color.sr_spoke, 1.2f)
        canvas.drawRoundRect(box, 4f, 4f, stroke)
        if (shareText.isEmpty()) {
            setStroke(R.color.sc_msg_notch_dash, 2.6f)
            for (dash in 0..3) canvas.drawLine(16f + dash * 8f, centerY, 20f + dash * 8f, centerY, stroke)
            return
        }
        label.textSize = LABEL_SIZE
        val needed = label.measureText(shareText)
        val room = box.width() - 6f
        if (needed > room) label.textSize *= room / needed
        canvas.drawText(shareText, box.centerX(), centerY - (label.ascent() + label.descent()) / 2, label)
    }

    private fun drawBox(canvas: Canvas, radius: Float, colorId: Int) {
        fill.color = colorOf(colorId)
        canvas.drawRoundRect(box, radius, radius, fill)
    }

    private fun setStroke(colorId: Int, width: Float) {
        stroke.color = colorOf(colorId)
        stroke.strokeWidth = width
    }

    private fun colorOf(id: Int) = ContextCompat.getColor(context, id)

    private companion object {
        /** Lid colours of the jars in the design, repeated for more categories. */
        val LIDS = intArrayOf(R.color.sc_primary_strong, R.color.sc_art_amber, R.color.sc_success)

        // Every size used in drawing is in this 60 x 72 space, scaled to the view
        const val ART_WIDTH = 60f
        const val ART_HEIGHT = 72f
        const val DRAWER_TOP = 35f
        const val LABEL_SIZE = 13f
        const val SMALLEST_LEVEL = 0.05f
        const val FILL_ALPHA = 90
        const val LID_SHINE_ALPHA = 191
        const val FILL_MS = 600L
    }
}
