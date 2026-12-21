package com.vs.schoolmessenger.Utils

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Switch
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/**
 * Redesign switch (Material 3 look): 52×32 track; off = pale track, grey edge and a small grey thumb,
 * on = brand track and a larger white thumb. Same API as [CustomSwitch] (tap toggles, then performClick;
 * setChecked / isChecked), so a screen can swap one for the other without code changes.
 */
class ScSwitch @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var checked = false
    private var fraction = 0f
    private var animator: ValueAnimator? = null

    private val trackW = resources.getDimension(R.dimen.fifty_two)
    private val trackH = resources.getDimension(R.dimen.thirty_two)
    private val edge = resources.getDimension(R.dimen.two)
    private val thumbOff = resources.getDimension(R.dimen.sixteen)
    private val thumbOn = resources.getDimension(R.dimen.twenty_four)

    private val onColor = ContextCompat.getColor(context, R.color.sc_primary_strong)
    private val offTrack = ContextCompat.getColor(context, R.color.sc_switch_off_track)
    private val offEdge = ContextCompat.getColor(context, R.color.sc_ink_disabled)
    private val offThumb = ContextCompat.getColor(context, R.color.sc_ink_muted)
    private val white = ContextCompat.getColor(context, R.color.white)

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rect = RectF()

    init {
        isClickable = true
        isFocusable = true
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        setMeasuredDimension(
            resolveSize((trackW + paddingLeft + paddingRight).toInt(), widthMeasureSpec),
            resolveSize((trackH + paddingTop + paddingBottom).toInt(), heightMeasureSpec)
        )
    }

    override fun onDraw(canvas: Canvas) {
        val left = (width - trackW) / 2f
        val top = (height - trackH) / 2f
        rect.set(left, top, left + trackW, top + trackH)
        val r = trackH / 2f
        // Track
        paint.style = Paint.Style.FILL
        paint.color = blend(offTrack, onColor, fraction)
        canvas.drawRoundRect(rect, r, r, paint)
        if (fraction < 1f) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = edge
            paint.color = blend(offEdge, onColor, fraction)
            rect.inset(edge / 2f, edge / 2f)
            canvas.drawRoundRect(rect, r - edge / 2f, r - edge / 2f, paint)
        }
        // Thumb
        val cx = left + r + (trackW - 2 * r) * (if (layoutDirection == LAYOUT_DIRECTION_RTL) 1 - fraction else fraction)
        paint.style = Paint.Style.FILL
        paint.color = blend(offThumb, white, fraction)
        canvas.drawCircle(cx, top + r, (thumbOff + (thumbOn - thumbOff) * fraction) / 2f, paint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled) return false
        if (event.action == MotionEvent.ACTION_UP) performClick()
        return true
    }

    // The toggle lives here (not only in onTouchEvent) so TalkBack, keyboard and switch access can use it too;
    // the click listener still runs after the new state is set, as before
    override fun performClick(): Boolean {
        animateTo(!checked)
        return super.performClick()
    }

    override fun onInitializeAccessibilityNodeInfo(info: AccessibilityNodeInfo) {
        super.onInitializeAccessibilityNodeInfo(info)
        info.className = Switch::class.java.name
        info.isCheckable = true
        info.isChecked = checked
    }

    fun setChecked(value: Boolean) {
        checked = value
        animator?.cancel()
        fraction = if (value) 1f else 0f
        invalidate()
    }

    fun isChecked(): Boolean = checked

    private fun animateTo(value: Boolean) {
        checked = value
        animator?.cancel()
        animator = ValueAnimator.ofFloat(fraction, if (value) 1f else 0f).apply {
            duration = 160
            addUpdateListener { fraction = it.animatedValue as Float; invalidate() }
            start()
        }
    }

    private fun blend(from: Int, to: Int, f: Float): Int {
        val a = ((from ushr 24) + (((to ushr 24) - (from ushr 24)) * f)).toInt()
        val r = (((from shr 16) and 0xFF) + ((((to shr 16) and 0xFF) - ((from shr 16) and 0xFF)) * f)).toInt()
        val g = (((from shr 8) and 0xFF) + ((((to shr 8) and 0xFF) - ((from shr 8) and 0xFF)) * f)).toInt()
        val b = ((from and 0xFF) + (((to and 0xFF) - (from and 0xFF)) * f)).toInt()
        return (a shl 24) or (r shl 16) or (g shl 8) or b
    }
}
