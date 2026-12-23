package com.vs.schoolmessenger.Utils

import android.app.Activity
import android.app.Application
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.ViewTreeObserver
import androidx.core.view.WindowCompat
import com.vs.schoolmessenger.R

/**
 * Edge to edge: the system navigation bar is transparent, so the strip behind it shows whatever the
 * screen's root has there (its bottom padding = navigation bar height). This paints that strip with
 * the status bar's colour, so the top and bottom system bars always match, and gives the navigation
 * bar icons the same light/dark look as the status bar icons.
 *
 * The colour is read from [statusBarBg] each time it draws, so screens that recolour the status bar
 * later (e.g. applyScLightHeader turns it white) stay in step without any extra call.
 */
fun Activity.matchNavBarToStatusBar(mainView: View?, statusBarBg: View?) {
    if (mainView == null || statusBarBg == null) return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        // no grey system scrim over the strip in 3-button navigation
        window.isNavigationBarContrastEnforced = false
    }
    val strip = StatusBarMirror(statusBarBg)
    mainView.overlay.add(strip)
    mainView.addOnLayoutChangeListener { v, _, _, _, _, _, _, _, _ ->
        // the strip covers exactly the root's bottom padding (set from the navigation bar inset)
        strip.setBounds(0, v.height - v.paddingBottom, v.width, v.height)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightNavigationBars = isAppearanceLightStatusBars
        }
    }
}

/**
 * enableEdgeToEdge() lets the system draw a translucent white scrim behind 3-button navigation; that strip
 * then no longer matches the status bar and is not dimmed by in-app popups. Call right after it on screens
 * that draw their own bottom area (the dashboards).
 */
fun Activity.removeNavBarScrim() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        window.isNavigationBarContrastEnforced = false
    }
}

/**
 * Android 14 and below: the system still paints the bars with window.statusBarColor / navigationBarColor (Android 15+
 * ignores both), so the fixed colours set by the older toolbar helpers cover the screen's own colours. Registered
 * once in MyApp for every activity: the status bar shows the screen's statusBarBackground view, and the navigation
 * bar and its icons follow the status bar.
 */
object SystemBarsMatcher : Application.ActivityLifecycleCallbacks {

    override fun onActivityStarted(activity: Activity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) return
        val decor = activity.window.decorView
        if (decor.getTag(R.id.statusBarBackground) != null) return // already watching this screen
        // checked before each draw, so a screen that recolours its status bar later stays matched
        val matcher = ViewTreeObserver.OnPreDrawListener {
            match(activity)
            true
        }
        decor.setTag(R.id.statusBarBackground, matcher)
        decor.viewTreeObserver.addOnPreDrawListener(matcher)
    }

    private fun match(activity: Activity) {
        val window = activity.window
        val statusView = activity.findViewById<View>(R.id.statusBarBackground)?.takeIf { it.height > 0 }
        if (statusView != null && window.statusBarColor != Color.TRANSPARENT) {
            window.statusBarColor = Color.TRANSPARENT // show the screen's own status bar view
        }

        // A see-through navigation bar already shows the screen behind it (dashboards, matchNavBarToStatusBar)
        if (Color.alpha(window.navigationBarColor) < 255) return
        val background = statusView?.background
        val wanted = when {
            background is ColorDrawable && Color.alpha(background.color) == 255 -> background.color
            statusView != null -> Color.TRANSPARENT // scrim / gradient: drawn by matchNavBarToStatusBar
            Color.alpha(window.statusBarColor) == 255 -> window.statusBarColor
            else -> return
        }
        val bars = WindowCompat.getInsetsController(window, window.decorView)
        // Android 7 cannot draw dark navigation buttons: keep the bar black there on light screens
        val colour = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O && bars.isAppearanceLightStatusBars) Color.BLACK
        else wanted
        if (window.navigationBarColor != colour) window.navigationBarColor = colour
        if (bars.isAppearanceLightNavigationBars != bars.isAppearanceLightStatusBars) {
            bars.isAppearanceLightNavigationBars = bars.isAppearanceLightStatusBars
        }
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}

/** Draws the current background of [source] (the status bar view) into its own bounds. */
private class StatusBarMirror(private val source: View) : Drawable() {
    private val paint = Paint()
    private var copiedFrom: Drawable? = null
    private var copy: Drawable? = null

    override fun draw(canvas: Canvas) {
        if (bounds.isEmpty) return
        when (val bg = source.background) {
            null -> Unit
            is ColorDrawable -> {
                paint.color = bg.color
                canvas.drawRect(bounds, paint)
            }
            else -> {
                // shapes / gradients: draw a copy so the status bar's own drawable keeps its bounds
                if (copiedFrom !== bg) {
                    copiedFrom = bg
                    copy = bg.constantState?.newDrawable(source.resources)?.mutate()
                }
                copy?.let {
                    it.bounds = bounds
                    it.draw(canvas)
                }
            }
        }
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
