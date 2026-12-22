package com.vs.schoolmessenger.School.AbsenteesMarking

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/**
 * Redesign (roster card "On Duty" switch): 36x22dp track (off #CBD5E3, on #A85A00) with an 18dp white knob and a
 * small shadow. It only draws; the card's "On Duty" row handles the tap and calls [toggle], so the switch and its
 * label form one 44dp touch target (see AbsenteesMarkAdapter). The knob follows the layout direction (RTL).
 */
class ODCustomSwitch @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var isChecked = false
    private val density = resources.displayMetrics.density
    private val trackWidth = 36 * density
    private val trackHeight = 22 * density
    private val knobRadius = 9 * density
    private val knobInset = 2 * density

    private val activeColor = ContextCompat.getColor(context, R.color.sc_emergency_icon)
    private val inactiveColor = ContextCompat.getColor(context, R.color.sc_atr_switch_off)

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = inactiveColor }
    private val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = ContextCompat.getColor(context, R.color.white)
        // design: box-shadow 0 1px 3px rgba(9,28,62,0.3)
        setShadowLayer(1.5f * density, 0f, 1f * density, ContextCompat.getColor(context, R.color.sc_atr_knob_shadow))
    }
    private val trackRect = RectF()

    private var listener: ((Boolean) -> Unit)? = null

    init {
        // shadow layers on shapes need a software layer before Android 9
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) setLayerType(LAYER_TYPE_SOFTWARE, null)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO // the parent row speaks as the switch
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(trackWidth.toInt(), trackHeight.toInt())
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val radius = trackHeight / 2f
        trackRect.set(0f, 0f, trackWidth, trackHeight)
        canvas.drawRoundRect(trackRect, radius, radius, trackPaint)

        val offX = knobInset + knobRadius
        val onX = trackWidth - knobInset - knobRadius
        val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
        val knobX = if (isChecked != rtl) onX else offX
        canvas.drawCircle(knobX, trackHeight / 2f, knobRadius, knobPaint)
    }

    /** Sets the state without calling the listener. */
    fun setChecked(checked: Boolean) {
        if (isChecked == checked) return
        isChecked = checked
        trackPaint.color = if (isChecked) activeColor else inactiveColor
        invalidate()
    }

    fun isChecked(): Boolean = isChecked

    fun setOnCheckedChangeListener(l: (Boolean) -> Unit) {
        listener = l
    }

    /** User toggle (from the card's On Duty row): flips the state and calls the listener. */
    fun toggle() {
        if (!isEnabled) return
        setChecked(!isChecked)
        listener?.invoke(isChecked)
    }
}
