package com.vs.schoolmessenger.School.Homework

import android.content.Context
import android.view.Gravity
import android.widget.LinearLayout
import androidx.core.view.children
import androidx.core.view.updateLayoutParams
import com.vs.schoolmessenger.R

private const val LARGE_TEXT = 1.3f
private const val NARROW_DP = 270 // the screen width that is left for text of the normal size

/** Also true for a slightly larger text on a small phone or in split screen. */
val Context.isLargeText: Boolean
    get() = resources.configuration.run { fontScale > LARGE_TEXT || screenWidthDp / fontScale < NARROW_DP }

/** With a large font there is no room side by side: the parts of this row go below each other. */
fun LinearLayout.stackOnLargeText() {
    if (!context.isLargeText) return
    orientation = LinearLayout.VERTICAL
    gravity = Gravity.START
    children.forEachIndexed { index, part ->
        part.updateLayoutParams<LinearLayout.LayoutParams> {
            if (weight > 0f) width = LinearLayout.LayoutParams.MATCH_PARENT
            weight = 0f
            marginStart = 0
            marginEnd = 0
            if (index > 0) topMargin = resources.getDimensionPixelSize(R.dimen.six)
        }
    }
}
