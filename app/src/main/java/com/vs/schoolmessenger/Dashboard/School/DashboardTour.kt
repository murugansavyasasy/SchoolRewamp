package com.vs.schoolmessenger.Dashboard.School

import com.vs.schoolmessenger.Utils.AppColors

import android.animation.ValueAnimator
import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.widget.NestedScrollView
import com.vs.schoolmessenger.R

/**
 * Redesign guided tour of the dashboard home: a dark scrim with a spotlight (white ring + brand halo) on
 * one module at a time and a tooltip card with "N of M", the module's name and description, and
 * Skip / Back / Next (Done on the last step). The spotlight glides between targets; each target is
 * scrolled into view first and the screen behind cannot be touched while the tour is open.
 * Shown once per side by the home fragments (see SharedPreference.isTourShown); [onEnd] runs when the
 * user skips, finishes or backs out.
 */
class DashboardTour(
    private val activity: Activity,
    private val scrollView: NestedScrollView,
    private val steps: List<Step>,
    private val onEnd: () -> Unit
) {
    class Step(val target: View, val title: String, val tip: String)

    private val content: ViewGroup = activity.findViewById(android.R.id.content)
    private val overlay = SpotlightView(activity)
    private val tip: View = LayoutInflater.from(activity).inflate(R.layout.layout_dashboard_tour_tip, overlay, false)
    private val caret: View = tip.findViewById(R.id.viewTourCaret)
    private val lblStep: TextView = tip.findViewById(R.id.lblTourStep)
    private val progress: ProgressBar = tip.findViewById(R.id.progressTour)
    private val lblTitle: TextView = tip.findViewById(R.id.lblTourTitle)
    private val lblTip: TextView = tip.findViewById(R.id.lblTourTip)
    private val btnBack: TextView = tip.findViewById(R.id.btnTourBack)
    private val btnNext: TextView = tip.findViewById(R.id.btnTourNext)
    private var index = 0
    private var spotAnimator: ValueAnimator? = null

    val isShowing: Boolean get() = overlay.parent != null

    fun show() {
        if (steps.isEmpty() || isShowing) return
        overlay.tag = TAG
        overlay.addView(tip)
        content.addView(overlay, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        tip.findViewById<View>(R.id.btnTourSkip).setOnClickListener { end() }
        btnBack.setOnClickListener { if (index > 0) goTo(index - 1) }
        btnNext.setOnClickListener { if (index < steps.size - 1) goTo(index + 1) else end() }
        overlay.alpha = 0f
        overlay.animate().alpha(1f).setDuration(200).start()
        goTo(0)
    }

    /** Leaving the screen mid-tour: close without marking it seen, so it starts again after the home reloads. */
    fun dismiss() {
        if (!isShowing) return
        spotAnimator?.cancel()
        content.removeView(overlay)
    }

    /** Skip / Done / Back: closes the tour and reports it as seen. */
    fun end() {
        if (!isShowing) return
        spotAnimator?.cancel()
        content.removeView(overlay)
        onEnd()
    }

    private fun goTo(newIndex: Int) {
        index = newIndex
        val step = steps[index]
        lblStep.text = activity.getString(R.string.sc_tour_step, index + 1, steps.size)
        progress.progress = (index + 1) * 100 / steps.size
        lblTitle.text = step.title
        lblTip.text = step.tip
        lblTip.visibility = if (step.tip.isBlank()) View.GONE else View.VISIBLE
        btnBack.visibility = if (index == 0) View.GONE else View.VISIBLE
        btnNext.setText(if (index == steps.size - 1) R.string.done else R.string.next)

        // Scroll the target into view, leaving room for the tooltip under it
        val targetTop = offsetInScroll(step.target)
        val room = (activity.resources.getDimension(R.dimen.two_twenty)).toInt()
        val visibleTop = scrollView.scrollY
        val visibleBottom = visibleTop + scrollView.height
        if (targetTop < visibleTop + (activity.resources.getDimension(R.dimen.sixteen)) || targetTop + step.target.height + room > visibleBottom) {
            scrollView.scrollTo(0, (targetTop - activity.resources.getDimension(R.dimen.ninety_six)).toInt().coerceAtLeast(0))
        }
        overlay.post { moveSpotTo(step.target) }
    }

    private fun offsetInScroll(view: View): Int {
        var y = 0
        var v: View? = view
        while (v != null && v !== scrollView) {
            y += v.top
            v = v.parent as? View
        }
        return y
    }

    private fun moveSpotTo(target: View) {
        val loc = IntArray(2)
        val overlayLoc = IntArray(2)
        target.getLocationInWindow(loc)
        overlay.getLocationInWindow(overlayLoc)
        val pad = activity.resources.getDimension(R.dimen.four)
        val to = RectF(
            loc[0] - overlayLoc[0] - pad, loc[1] - overlayLoc[1] - pad,
            loc[0] - overlayLoc[0] + target.width + pad, loc[1] - overlayLoc[1] + target.height + pad
        )
        val from = RectF(overlay.spot ?: to)
        spotAnimator?.cancel()
        spotAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = if (overlay.spot == null) 0 else 440
            interpolator = PathInterpolator(0.2f, 0.8f, 0.2f, 1f)
            addUpdateListener {
                val f = it.animatedValue as Float
                overlay.spot = RectF(
                    from.left + (to.left - from.left) * f, from.top + (to.top - from.top) * f,
                    from.right + (to.right - from.right) * f, from.bottom + (to.bottom - from.bottom) * f
                )
                overlay.invalidate()
            }
            start()
        }
        placeTip(to)
    }

    private fun placeTip(spot: RectF) {
        val margin = activity.resources.getDimension(R.dimen.sixteen)
        // Designed 310dp wide, narrower on small screens so it never runs off the side
        val designWidth = activity.resources.getDimensionPixelSize(R.dimen.three_hundred_ten)
        val tipWidth = if (overlay.width > 0) minOf(designWidth, (overlay.width - 2 * margin).toInt()) else designWidth
        if (tip.layoutParams.width != tipWidth) tip.layoutParams = tip.layoutParams.apply { width = tipWidth }
        tip.measure(
            View.MeasureSpec.makeMeasureSpec(tipWidth, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
        val tipW = tip.measuredWidth
        val tipH = tip.measuredHeight
        // Edge-to-edge: the overlay covers the status and navigation bars, keep the tip between them
        val bars = ViewCompat.getRootWindowInsets(overlay)?.getInsets(WindowInsetsCompat.Type.systemBars())
        val minTop = margin + (bars?.top ?: 0)
        val maxBottom = overlay.height - margin - (bars?.bottom ?: 0)
        val gap = activity.resources.getDimension(R.dimen.eighteen)
        val left = (spot.centerX() - tipW / 2f).coerceIn(margin, (overlay.width - tipW - margin).coerceAtLeast(margin))
        val below = spot.bottom + gap + tipH <= maxBottom
        val top = if (below) spot.bottom + gap else (spot.top - gap - tipH).coerceAtLeast(minTop)
        tip.translationX = left
        tip.translationY = top
        // Caret under / over the target centre
        val caretSize = activity.resources.getDimension(R.dimen.sixteen)
        caret.translationX = (spot.centerX() - left - caretSize / 2f).coerceIn(activity.resources.getDimension(R.dimen.twenty) - caretSize / 2f, tipW - activity.resources.getDimension(R.dimen.twenty) - caretSize / 2f)
        caret.translationY = if (below) -activity.resources.getDimension(R.dimen.seven) else tipH - caretSize + activity.resources.getDimension(R.dimen.seven)
        caret.elevation = activity.resources.getDimension(R.dimen.seventeen)
        tip.animate().cancel()
        tip.alpha = 0f
        tip.animate().alpha(1f).setStartDelay(160).setDuration(200).start()
    }

    /** Scrim with a rounded hole around the current target, a white ring and a soft brand halo. Also used by [WhatsNewShowcase]. */
    @SuppressLint("ViewConstructor")
    internal class SpotlightView(context: Context) : FrameLayout(context) {
        var spot: RectF? = null
        private val scrim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = AppColors.get(R.color.color_b8091c3e) }
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = resources.getDimension(R.dimen.three)
            color = Color.WHITE
        }
        private val halo = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = resources.getDimension(R.dimen.four)
            val brand = ContextCompat.getColor(context, R.color.PrimaryColor)
            color = Color.argb(128, Color.red(brand), Color.green(brand), Color.blue(brand))
        }
        private val path = Path()

        init {
            setWillNotDraw(false)
            isClickable = true
            clipChildren = false
        }

        override fun onDraw(canvas: Canvas) {
            val s = spot
            val radius = resources.getDimension(R.dimen.sixteen)
            path.reset()
            path.fillType = Path.FillType.EVEN_ODD
            path.addRect(0f, 0f, width.toFloat(), height.toFloat(), Path.Direction.CW)
            if (s != null) path.addRoundRect(s, radius, radius, Path.Direction.CW)
            canvas.drawPath(path, scrim)
            if (s != null) {
                val haloRect = RectF(s).apply { inset(-resources.getDimension(R.dimen.three_point_five), -resources.getDimension(R.dimen.three_point_five)) }
                canvas.drawRoundRect(haloRect, radius + resources.getDimension(R.dimen.three_point_five), radius + resources.getDimension(R.dimen.three_point_five), halo)
                canvas.drawRoundRect(s, radius, radius, ring)
            }
            super.onDraw(canvas)
        }

        // Block touches to the screen behind while the tour is open
        @SuppressLint("ClickableViewAccessibility")
        override fun onTouchEvent(event: MotionEvent) = true
    }

    companion object {
        /** Tag of the overlay in android.R.id.content (the What's New coach mark waits for it). */
        const val TAG = "DASHBOARD_TOUR"
    }
}
