package com.vs.schoolmessenger.Dashboard.School

import android.annotation.SuppressLint
import android.app.Activity
import android.graphics.RectF
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import com.vs.schoolmessenger.R

/**
 * "What's New" showcase on the home screens (SchoolHomeFragment and ParentHomeFragment).
 *
 * Lights up the whole What's New button in the header, with a card (title, message, "Explore Now") under it.
 * - shown once per new home screen: one instance is created per screen (onCreateView); after the
 *   user closes it, it stays closed for that screen. Nothing is saved, so a new screen shows it again
 * - tap outside the card -> hides it
 * - tap on the lit button or "Explore Now" -> hides it and opens What's New
 *
 * It lies on top of the activity content (same way as the birthday / festival popups) and is placed
 * in absolute pixels, so it works in RTL too.
 */
class WhatsNewShowcase(
    private val activity: Activity,
    private val button: View,
    private val onExplore: () -> Unit
) {
    private var overlay: DashboardTour.SpotlightView? = null

    val isShowing: Boolean
        get() = overlay != null

    /** True after the user closed it on this screen (not saved anywhere). */
    var isClosedByUser = false
        private set

    fun show() {
        if (isShowing || isClosedByUser || activity.isFinishing || activity.isDestroyed) return
        if (!button.isShown || button.width == 0 || button.height == 0) return
        val root = activity.findViewById<ViewGroup>(android.R.id.content) ?: return

        val view = DashboardTour.SpotlightView(activity)
        val card = LayoutInflater.from(activity).inflate(R.layout.layout_whats_new_showcase, view, false)
        // narrower on small screens so it never runs off the side
        card.layoutParams.width = minOf(card.layoutParams.width, root.width - 2 * px(R.dimen.sixteen).toInt())
        card.findViewById<View>(R.id.btnShowcaseExplore).setOnClickListener { explore() }
        view.addView(card)
        setOutsideTouch(view)

        // invisible until it is placed under the button
        view.visibility = View.INVISIBLE
        root.addView(view, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        overlay = view

        view.post {
            if (overlay !== view) return@post
            place(view, card)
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
        view.animate().cancel()
        (view.parent as? ViewGroup)?.removeView(view)
    }

    private fun explore() {
        dismiss()
        onExplore()
    }

    /** Taps on the card are handled by the card; any other tap lands here. */
    @SuppressLint("ClickableViewAccessibility")
    private fun setOutsideTouch(view: DashboardTour.SpotlightView) {
        view.setOnTouchListener { v, event ->
            if (event.action == MotionEvent.ACTION_UP) {
                v.performClick()
                if (view.spot?.contains(event.x, event.y) == true) explore() else dismiss()
            }
            true
        }
    }

    private fun place(view: DashboardTour.SpotlightView, card: View) {
        val viewLoc = IntArray(2)
        val buttonLoc = IntArray(2)
        view.getLocationInWindow(viewLoc)
        button.getLocationInWindow(buttonLoc)
        val left = (buttonLoc[0] - viewLoc[0]).toFloat()
        val top = (buttonLoc[1] - viewLoc[1]).toFloat()
        val spot = RectF(left, top, left + button.width, top + button.height)
        spot.inset(-px(R.dimen.four), -px(R.dimen.four))
        view.spot = spot
        view.invalidate()

        // card centred under the button, kept inside the screen
        val margin = px(R.dimen.sixteen)
        val maxLeft = (view.width - margin - card.width).coerceAtLeast(margin)
        card.x = (spot.centerX() - card.width / 2f).coerceIn(margin, maxLeft)
        card.y = spot.bottom + px(R.dimen.eighteen)

        val caret = card.findViewById<View>(R.id.viewShowcaseCaret)
        caret.x = spot.centerX() - card.x - caret.width / 2f
        caret.y = -px(R.dimen.seven)
    }

    private fun px(dimen: Int): Float = activity.resources.getDimension(dimen)
}
