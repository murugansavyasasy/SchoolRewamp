package com.vs.schoolmessenger.School.MarkYourAttendance

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.AttributeSet
import android.view.View
import android.view.animation.PathInterpolator
import androidx.annotation.ColorRes
import androidx.core.animation.doOnEnd
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.withTranslation
import com.vs.schoolmessenger.R
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The school inside its boundary, and [You] inside or outside it. It is a drawing, not a real map: only "inside" and
 * "outside" are true. All positions are in the units of the design (390 x 320).
 */
class BoundaryMapView(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    enum class You(@ColorRes val color: Int, val x: Float, val y: Float, val labelX: Float, val labelTop: Float) {
        OUTSIDE(R.color.sc_danger, 330f, 58f, 326f, 76f),
        INSIDE(R.color.sc_success, 244f, 186f, 244f, 206f)
    }

    /** Text on the edge of the boundary. */
    var boundaryLabel: String = context.getString(R.string.sc_pa_boundary)
        set(value) {
            if (field == value) return
            field = value
            makePills()
            invalidate()
        }

    private val brand = ContextCompat.getColor(context, R.color.sc_primary_strong)
    private val white = ContextCompat.getColor(context, R.color.white)
    private val streets = ContextCompat.getDrawable(context, R.drawable.art_boundary_map)
    private val pin = ContextCompat.getDrawable(context, R.drawable.art_school_pin)
    private val area = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ColorUtils.setAlphaComponent(ContextCompat.getColor(context, R.color.PrimaryColor), AREA_ALPHA)
    }
    private val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = brand
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pillBack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = white
        // Android draws this shadow from version 9; before that the white pill stands on its own
        setShadowLayer(
            resources.getDimension(R.dimen.six), 0f, resources.getDimension(R.dimen.three),
            ColorUtils.setAlphaComponent(ContextCompat.getColor(context, R.color.sc_ink), SHADOW_ALPHA)
        )
    }
    private val pillSpace = resources.getDimension(R.dimen.ten)
    private val pillHeight = resources.getDimension(R.dimen.twenty_six)
    private val pillMargin = resources.getDimension(R.dimen.eight)
    private val pillBox = RectF()

    private var scale = 1f
    private var startX = 0f
    private var startY = 0f
    private var you: You? = null
    private var isFinding = false
    private var boundaryPill: StaticLayout? = null
    private var youPill: StaticLayout? = null
    private var pulse: Float? = null
    private var animator: ValueAnimator? = null

    /** [isFinding] sends a ring from the school to its boundary until the next call. */
    fun show(you: You?, isFinding: Boolean = false) {
        this.you = you
        this.isFinding = isFinding
        makePills()
        startPulse()
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        // on a short screen the map gives way, so the Punch button below it stays in view
        val tallest = (resources.displayMetrics.heightPixels * SCREEN_SHARE).roundToInt().coerceIn(
            resources.getDimensionPixelSize(R.dimen.two_hundred), resources.getDimensionPixelSize(R.dimen.three_sixty)
        )
        val height = min((width * MAP_HEIGHT / MAP_WIDTH).roundToInt(), tallest)
        setMeasuredDimension(width, resolveSize(height, heightMeasureSpec))
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        scale = min(w / MAP_WIDTH, h / MAP_HEIGHT)
        startX = (w - MAP_WIDTH * scale) / 2
        startY = (h - MAP_HEIGHT * scale) / 2
        // on a wide screen the streets fill the whole width, the school keeps its size in the middle
        val cover = max(w / MAP_WIDTH, h / MAP_HEIGHT)
        val streetsWidth = ceil(MAP_WIDTH * cover).toInt()
        val streetsHeight = ceil(MAP_HEIGHT * cover).toInt()
        val streetsLeft = (w - streetsWidth) / 2
        val streetsTop = (h - streetsHeight) / 2
        streets?.setBounds(streetsLeft, streetsTop, streetsLeft + streetsWidth, streetsTop + streetsHeight)
        pin?.setBounds(
            x(PIN_X).roundToInt(), y(PIN_Y).roundToInt(),
            x(PIN_X + PIN_WIDTH).roundToInt(), y(PIN_Y + PIN_HEIGHT).roundToInt()
        )
        edge.strokeWidth = EDGE_WIDTH * scale
        edge.pathEffect = DashPathEffect(floatArrayOf(DASH * scale, DASH_GAP * scale), 0f)
        makePills()
    }

    override fun onDraw(canvas: Canvas) {
        streets?.draw(canvas)
        canvas.drawCircle(x(SCHOOL_X), y(SCHOOL_Y), BOUNDARY * scale, area)
        canvas.drawCircle(x(SCHOOL_X), y(SCHOOL_Y), BOUNDARY * scale, edge)
        val ring = pulse
        if (isFinding && ring != null) {
            fill.color = faded(brand, ring)
            canvas.drawCircle(x(SCHOOL_X), y(SCHOOL_Y), BOUNDARY * ring * scale, fill)
        }
        pin?.draw(canvas)
        boundaryPill?.let { drawPill(canvas, it, SCHOOL_X, BOUNDARY_LABEL_TOP) }
        you?.let { drawYou(canvas, it, ring) }
    }

    private fun drawYou(canvas: Canvas, you: You, ring: Float?) {
        val color = ContextCompat.getColor(context, you.color)
        val size = if (ring == null) 1f else PULSE_FROM + (PULSE_TO - PULSE_FROM) * ring
        fill.color = faded(color, ring ?: 0f)
        canvas.drawCircle(x(you.x), y(you.y), YOU_PULSE * size * scale, fill)
        fill.color = white
        canvas.drawCircle(x(you.x), y(you.y), YOU_EDGE * scale, fill)
        fill.color = color
        canvas.drawCircle(x(you.x), y(you.y), YOU_DOT * scale, fill)
        youPill?.let { drawPill(canvas, it, you.labelX, you.labelTop) }
    }

    /** A white label around [centerX], moved inwards where it would leave the map. */
    private fun drawPill(canvas: Canvas, text: StaticLayout, centerX: Float, labelTop: Float) {
        val pillWidth = text.width + 2 * pillSpace
        val pillTall = max(pillHeight, text.height + pillSpace)
        val left = (x(centerX) - pillWidth / 2).coerceIn(pillMargin, max(pillMargin, width - pillMargin - pillWidth))
        val top = min(y(labelTop), height - pillMargin - pillTall)
        pillBox.set(left, top, left + pillWidth, top + pillTall)
        canvas.drawRoundRect(pillBox, pillHeight / 2, pillHeight / 2, pillBack)
        canvas.withTranslation(left + pillSpace, top + (pillTall - text.height) / 2) { text.draw(this) }
    }

    /** Called again as soon as the width is known. */
    private fun makePills() {
        if (width == 0) return
        boundaryPill = pillText(boundaryLabel, brand)
        youPill = you?.let { pillText(context.getString(R.string.you), ContextCompat.getColor(context, it.color)) }
    }

    private fun pillText(text: String, color: Int): StaticLayout {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = resources.getDimension(R.dimen.twele_point_five_sp)
            typeface = ResourcesCompat.getFont(context, R.font.app_font_bold)
        }
        val widest = width - 2 * (pillMargin + pillSpace)
        val textWidth = ceil(min(Layout.getDesiredWidth(text, paint), widest)).toInt()
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, textWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setIncludePad(false)
            .build()
    }

    private fun startPulse() {
        stopPulse()
        if (you == null && !isFinding) return
        animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = PULSE_MILLIS
            repeatCount = if (isFinding) ValueAnimator.INFINITE else YOU_PULSES - 1
            interpolator = PathInterpolator(0f, 0f, 0.58f, 1f)
            addUpdateListener {
                pulse = it.animatedValue as Float
                invalidate()
            }
            doOnEnd {
                pulse = null
                invalidate()
            }
            start()
        }
    }

    private fun stopPulse() {
        animator?.cancel()
        animator = null
    }

    override fun onDetachedFromWindow() {
        stopPulse()
        super.onDetachedFromWindow()
    }

    private fun faded(color: Int, progress: Float) =
        ColorUtils.setAlphaComponent(color, (PULSE_ALPHA * (1 - progress)).roundToInt())

    private fun x(value: Float) = startX + value * scale
    private fun y(value: Float) = startY + value * scale

    private companion object {
        const val MAP_WIDTH = 390f
        const val MAP_HEIGHT = 320f
        const val SCREEN_SHARE = 0.39f
        const val SCHOOL_X = 192f
        const val SCHOOL_Y = 168f
        const val BOUNDARY = 94f
        const val BOUNDARY_LABEL_TOP = 249f
        const val EDGE_WIDTH = 2f
        const val DASH = 7f
        const val DASH_GAP = 6f
        const val PIN_X = 168f
        const val PIN_Y = 123f
        const val PIN_WIDTH = 48f
        const val PIN_HEIGHT = 54f
        const val YOU_PULSE = 22f
        const val YOU_EDGE = 10f
        const val YOU_DOT = 6.5f
        const val AREA_ALPHA = 26
        const val PULSE_ALPHA = 56
        const val SHADOW_ALPHA = 60
        const val PULSE_FROM = 0.55f
        const val PULSE_TO = 1.9f
        const val PULSE_MILLIS = 1900L
        const val YOU_PULSES = 4
    }
}
