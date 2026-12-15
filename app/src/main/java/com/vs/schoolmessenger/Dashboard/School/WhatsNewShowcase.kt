package com.vs.schoolmessenger.Dashboard.School

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import com.vs.schoolmessenger.R

/**
 * "What's New" showcase on the home screens (SchoolHomeFragment and ParentHomeFragment).
 *
 * Points a bubble (title, message, "Explore Now") at the sparkle button in the header.
 * - shown once per new home screen: one instance is created per screen (onCreateView); after the
 *   user closes it, it stays closed for that screen. Nothing is saved, so a new screen shows it again
 * - tap outside the bubble -> hides it
 * - tap on the highlighted sparkle button or "Explore Now" -> hides it and opens What's New
 *
 * The bubble is added on top of the activity content (same way as the birthday / festival
 * popups) and positioned under the button in absolute pixels, so it works in RTL too.
 *
 * [dimBackground] = true: the rest of the screen is greyed out (FocusScrim) with a clear circle
 * around the sparkle button, so the focus stays on the button + bubble. Off by default, so screens
 * that don't pass it keep the plain showcase.
 */
class WhatsNewShowcase(
    private val activity: Activity,
    private val anchor: View,
    private val dimBackground: Boolean = false,
    private val onExplore: () -> Unit
) {

    companion object {
        // the visible button in whats_new_sparkle.json (gold circle + its glow ring) is 172 of 192 px;
        // the rest is the ripple -> the pointer starts under the glow ring
        private const val CIRCLE_RATIO = 172f / 192f

        // grey focus layer: 40% black (looks light grey over the white screen)
        private const val DIM_COLOR = 0x66000000
    }

    private var overlay: View? = null
    private var scrim: FocusScrim? = null
    private val anchorRect = RectF()

    val isShowing: Boolean
        get() = overlay != null

    /** True after the user closed it on this screen (not saved anywhere). */
    var isClosedByUser = false
        private set

    fun show() {
        if (isShowing || isClosedByUser || activity.isFinishing || activity.isDestroyed) return
        if (!anchor.isShown || anchor.width == 0 || anchor.height == 0) return
        val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return

        val view = LayoutInflater.from(activity)
            .inflate(R.layout.layout_whats_new_showcase, root, false)
        val pointer = view.findViewById<View>(R.id.imgShowcasePointer)
        val bubble = view.findViewById<View>(R.id.lytShowcaseBubble)

        view.findViewById<View>(R.id.lytShowcaseExplore).setOnClickListener { explore() }
        setOutsideTouch(view)

        // grey layer behind the pointer + bubble (index 0); taps still go to the outside-touch listener
        scrim = if (dimBackground) {
            FocusScrim(activity).also {
                (view as ViewGroup).addView(
                    it, 0, ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            }
        } else null

        // invisible until it is placed under the button
        view.visibility = View.INVISIBLE
        root.addView(view)
        overlay = view

        view.post {
            if (overlay !== view) return@post
            place(root, pointer, bubble)
            view.alpha = 0f
            view.visibility = View.VISIBLE
            view.animate().alpha(1f).setDuration(200).start()
        }
    }

    /** Closed by the user: hide it for the rest of this screen (a new screen shows it again). */
    fun dismiss() {
        isClosedByUser = true
        remove()
    }

    /** Hide without counting as closed (screen paused / destroyed) -> shown again when back. */
    fun remove() {
        val view = overlay ?: return
        overlay = null
        scrim = null
        view.animate().cancel()
        (view.parent as? ViewGroup)?.removeView(view)
    }

    private fun explore() {
        dismiss()
        onExplore()
    }

    /** Taps on the bubble are handled by the bubble; any other tap lands here. */
    @SuppressLint("ClickableViewAccessibility")
    private fun setOutsideTouch(view: View) {
        view.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                v.performClick()
                if (anchorRect.contains(event.x, event.y)) explore() else dismiss()
            }
            true
        }
    }

    private fun place(root: ViewGroup, pointer: View, bubble: View) {
        val rootLoc = IntArray(2)
        val anchorLoc = IntArray(2)
        root.getLocationInWindow(rootLoc)
        anchor.getLocationInWindow(anchorLoc)

        val left = (anchorLoc[0] - rootLoc[0]).toFloat()
        val top = (anchorLoc[1] - rootLoc[1]).toFloat()
        anchorRect.set(left, top, left + anchor.width, top + anchor.height)

        // point at the bottom of the circle (not the ripple around it)
        val centerX = anchorRect.centerX()
        val circleBottom = anchorRect.centerY() + anchor.height * CIRCLE_RATIO / 2f
        val gap = dp(4f)

        // clear circle over the whole sparkle (incl. its ripple) + 2dp, so the button stays bright
        scrim?.setHole(
            anchorRect.centerX(), anchorRect.centerY(),
            maxOf(anchor.width, anchor.height) / 2f + dp(2f)
        )

        pointer.translationX = centerX - pointer.width / 2f
        pointer.translationY = circleBottom + gap

        // bubble centred under the button, kept inside the screen
        val margin = dp(16f)
        val maxLeft = (root.width - margin - bubble.width).coerceAtLeast(margin)
        bubble.translationX = (centerX - bubble.width / 2f).coerceIn(margin, maxLeft)
        // overlap 1dp so the tip (drawn above the bubble) covers the bubble's 0.5dp top stroke under it
        bubble.translationY = pointer.translationY + pointer.height - dp(1f)
    }

    private fun dp(value: Float): Float = value * activity.resources.displayMetrics.density

    /** Full-screen grey layer with a transparent circle (the "hole") over the highlighted button. */
    private class FocusScrim(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = DIM_COLOR
            style = Paint.Style.FILL
        }
        private val path = Path().apply { fillType = Path.FillType.EVEN_ODD }
        private var holeX = 0f
        private var holeY = 0f
        private var holeRadius = 0f

        init {
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        }

        fun setHole(x: Float, y: Float, radius: Float) {
            holeX = x
            holeY = y
            holeRadius = radius
            invalidate()
        }

        override fun onDraw(canvas: Canvas) {
            // rect + circle with EVEN_ODD -> everything except the circle is filled
            path.reset()
            path.addRect(0f, 0f, width.toFloat(), height.toFloat(), Path.Direction.CW)
            if (holeRadius > 0f) path.addCircle(holeX, holeY, holeRadius, Path.Direction.CW)
            canvas.drawPath(path, paint)
        }
    }
}
