package com.vs.schoolmessenger.Utils

import android.app.Activity
import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding

/**
 * Redesign: keeps a screen's content above the soft keyboard.
 *
 * The BaseActivity inset helpers call enableEdgeToEdge(), so the window is no longer resized for the keyboard
 * (and Android 15+ always draws edge-to-edge), while the root view (R.id.main) only pads the system bars. This pads
 * the activity content frame by the part of the keyboard that is taller than the navigation bar, so the root keeps
 * its own navigation-bar padding (no double inset), scroll views shrink above the keyboard and scroll the focused
 * field into view, and bottom buttons sit just above the keyboard.
 *
 * Call it in setupViews() of a screen that has text fields; the activity needs
 * android:windowSoftInputMode="adjustResize" so keyboard insets are reported on every Android version.
 * [onKeyboardShown] (optional) is told when the keyboard opens or closes.
 */
fun Activity.keepContentAboveKeyboard(onKeyboardShown: ((Boolean) -> Unit)? = null) {
    val content = findViewById<View>(android.R.id.content) ?: return
    ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->
        val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
        val navigationBar = insets.getInsets(WindowInsetsCompat.Type.systemBars()).bottom
        view.updatePadding(bottom = (keyboard - navigationBar).coerceAtLeast(0))
        onKeyboardShown?.invoke(keyboard > navigationBar)
        insets
    }
    ViewCompat.requestApplyInsets(content)
}
