package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.widget.HorizontalScrollView
import kotlin.math.roundToInt

/**
 * Horizontal carousel for the Fee breakdown cards: snaps to one card at a time and reports the
 * card in view (for "1 of 3" and the dots). Works left-to-right and right-to-left (Arabic).
 * Cards are real views (not recycled), so every card keeps its full height.
 */
class OneViewSnapScrollView @JvmOverloads constructor(
    context: Context, attrs: AttributeSet? = null, defStyleAttr: Int = 0
) : HorizontalScrollView(context, attrs, defStyleAttr) {

    /** Distance between two cards (card width + gap), in px. */
    var step: Int = 0
    var count: Int = 0
    var onPageChanged: ((Int) -> Unit)? = null

    private var current = 0
    private var flung = false

    init {
        isHorizontalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
    }

    private val isRtl get() = layoutDirection == View.LAYOUT_DIRECTION_RTL
    private val maxScroll get() = (getChildAt(0)?.width ?: 0) - width + paddingLeft + paddingRight

    /** Distance travelled from the first card, whatever the layout direction. */
    private fun travelled(): Int = if (isRtl) maxScroll - scrollX else scrollX

    private fun scrollFor(index: Int): Int {
        val pos = (index * step).coerceIn(0, maxOf(0, maxScroll))
        return if (isRtl) maxScroll - pos else pos
    }

    fun snapTo(index: Int, smooth: Boolean = true) {
        if (count <= 0 || step <= 0) return
        val target = index.coerceIn(0, count - 1)
        if (smooth) smoothScrollTo(scrollFor(target), 0) else scrollTo(scrollFor(target), 0)
        setCurrent(target)
    }

    override fun fling(velocityX: Int) {
        // One card per swipe in the swipe's direction instead of a free fling.
        flung = true
        val forward = if (isRtl) velocityX < 0 else velocityX > 0
        val exact = if (step > 0) travelled().toFloat() / step else 0f
        val index = if (forward) kotlin.math.ceil(exact).toInt() else kotlin.math.floor(exact).toInt()
        snapTo(index)
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) flung = false
        val handled = super.onTouchEvent(ev)
        if ((ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL) && !flung) {
            post { if (step > 0) snapTo((travelled().toFloat() / step).roundToInt()) }
        }
        return handled
    }

    override fun onScrollChanged(l: Int, t: Int, oldl: Int, oldt: Int) {
        super.onScrollChanged(l, t, oldl, oldt)
        if (step > 0) setCurrent((travelled().toFloat() / step).roundToInt().coerceIn(0, maxOf(0, count - 1)))
    }

    private fun setCurrent(index: Int) {
        if (index == current) return
        current = index
        onPageChanged?.invoke(index)
    }

    /** Back to the first card without animation (new data). */
    fun reset() {
        current = 0
        post { snapTo(0, smooth = false); onPageChanged?.invoke(0) }
    }
}
