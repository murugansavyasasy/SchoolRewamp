package com.vs.schoolmessenger.Utils

import android.app.Activity
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.view.View
import androidx.core.view.WindowCompat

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
