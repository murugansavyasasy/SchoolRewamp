package com.vs.schoolmessenger.Utils

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Bundle
import android.util.AttributeSet
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeInfo.AccessibilityAction
import android.widget.SeekBar
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.vs.schoolmessenger.R
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * School wall clock of the time picker. Both hands always show the time; the one being set is blue and ends in a
 * knob with its value. A tap picks the nearest number, dragging picks any minute. After the hour it moves on to the
 * minutes.
 */
class ScClockFace @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    /** 0..11, 0 = twelve. */
    var hour = 0
        set(value) {
            field = value
            changed()
        }
    var minute = 0
        set(value) {
            field = value
            changed()
        }
    var settingHour = true
        set(value) {
            field = value
            changed()
        }
    var onChange: () -> Unit = {}

    private val dp = resources.displayMetrics.density
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        textAlign = Paint.Align.CENTER
        textSize = 16.5f * dp // tied to the dial's size, not to the font scale
    }
    private val semibold = ResourcesCompat.getFont(context, R.font.anek_latin_semibold)
    private val bold = ResourcesCompat.getFont(context, R.font.anek_latin_bold)
    private var downX = 0f
    private var downY = 0f
    private var dragging = false

    init {
        isFocusable = true
        isClickable = true
    }

    private fun changed() {
        val name = context.getString(if (settingHour) R.string.sc_picker_hour else R.string.sc_picker_minute)
        contentDescription = "$name ${if (settingHour) hourText(hour) else minuteText(minute)}"
        onChange()
        invalidate()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val size = resolveSize(resources.getDimensionPixelSize(R.dimen.sc_picker_clock), widthMeasureSpec)
        setMeasuredDimension(size, size)
    }

    override fun onDraw(canvas: Canvas) {
        val c = width / 2f
        val rim = c - 2 * dp
        paint.style = Paint.Style.FILL
        colour(R.color.sc_pt_track)
        canvas.drawCircle(c, c, rim, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 2 * dp
        colour(R.color.sc_pt_dial_ring)
        canvas.drawCircle(c, c, rim, paint)
        for (i in 0 until 60) {
            val major = i % 5 == 0
            paint.strokeWidth = (if (major) 2f else 1f) * dp
            colour(if (major) R.color.sc_pt_dial_major else R.color.sc_pt_dial_minor)
            line(canvas, i * 6f, rim - (if (major) 11f else 8f) * dp, rim - 5 * dp)
        }

        val place = if (settingHour) hour * 5 else minute // on the 60 steps of the rim
        val reach = rim - 34 * dp
        val knob = 20 * dp

        // the resting hand keeps the whole time readable
        colour(R.color.sc_pt_dial_minor)
        paint.strokeWidth = 5 * dp
        if (settingHour) line(canvas, minute * 6f, 0f, reach - 26 * dp)
        else line(canvas, hour * 30f + minute * 0.5f, 0f, reach * 0.5f)

        colour(R.color.sc_primary_strong)
        paint.strokeWidth = 3 * dp
        line(canvas, place * 6f, 0f, reach - knob)

        paint.style = Paint.Style.FILL
        canvas.drawCircle(c, c, 6 * dp, paint)
        canvas.drawCircle(x(place * 6f, reach), y(place * 6f, reach), knob, paint)
        colour(R.color.white)
        canvas.drawCircle(c, c, 2 * dp, paint)
        paint.typeface = bold
        text(canvas, place * 6f, reach, if (settingHour) hourText(hour) else minuteText(minute))

        paint.typeface = semibold
        colour(R.color.sc_ink)
        for (i in 0 until 12) {
            val apart = Math.floorMod(i * 5 - place, 60)
            // a number half under the knob is left out
            if (min(apart, 60 - apart) >= 4) {
                text(canvas, i * 30f, reach, if (settingHour) hourText(i) else minuteText(i * 5))
            }
        }
    }

    private fun colour(id: Int) {
        paint.color = ContextCompat.getColor(context, id)
    }

    private fun hourText(h: Int) = (if (h == 0) 12 else h).toString()
    private fun minuteText(m: Int) = m.toString().padStart(2, '0')
    private fun x(degrees: Float, radius: Float) = width / 2f + radius * sin(degrees * PI / 180).toFloat()
    private fun y(degrees: Float, radius: Float) = height / 2f - radius * cos(degrees * PI / 180).toFloat()

    private fun line(canvas: Canvas, degrees: Float, from: Float, to: Float) =
        canvas.drawLine(x(degrees, from), y(degrees, from), x(degrees, to), y(degrees, to), paint)

    private fun text(canvas: Canvas, degrees: Float, radius: Float, value: String) =
        canvas.drawText(value, x(degrees, radius), y(degrees, radius) - (paint.ascent() + paint.descent()) / 2, paint)

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                parent.requestDisallowInterceptTouchEvent(true)
                downX = event.x
                downY = event.y
                dragging = false
                pick(event, exact = false)
            }

            MotionEvent.ACTION_MOVE -> {
                if (!dragging) dragging = maxOf(abs(event.x - downX), abs(event.y - downY)) > 8 * dp
                if (dragging) pick(event, exact = true)
            }

            MotionEvent.ACTION_UP -> {
                if (settingHour) settingHour = false
                performClick()
            }
        }
        return true
    }

    override fun performClick(): Boolean {
        super.performClick()
        return true
    }

    private fun pick(event: MotionEvent, exact: Boolean) {
        val degrees = (atan2(event.x - width / 2f, height / 2f - event.y) * 180 / PI + 360) % 360
        val value = when {
            settingHour -> (degrees / 30).roundToInt() % 12
            exact -> (degrees / 6).roundToInt() % 60
            else -> (degrees / 30).roundToInt() * 5 % 60
        }
        if (value == (if (settingHour) hour else minute)) return
        if (settingHour) hour = value else minute = value
        performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    // for screen readers it is a slider: one step up or down at a time
    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = SeekBar::class.java.name
        info.addAction(AccessibilityAction.ACTION_SCROLL_FORWARD)
        info.addAction(AccessibilityAction.ACTION_SCROLL_BACKWARD)
    }

    override fun performAccessibilityAction(action: Int, arguments: Bundle?): Boolean {
        val by = when (action) {
            AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> 1
            AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> -1
            else -> return super.performAccessibilityAction(action, arguments)
        }
        if (settingHour) hour = (hour + by).mod(12) else minute = (minute + by).mod(60)
        return true
    }
}
