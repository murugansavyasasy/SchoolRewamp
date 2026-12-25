package com.vs.schoolmessenger.Utils

import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import androidx.annotation.Keep
import androidx.appcompat.widget.AppCompatSpinner
import com.google.android.material.theme.MaterialComponentsViewInflater

/**
 * A Spinner that opens the shared [ScDropdown] under the box around it. The menu of Android itself
 * ignores the navigation bar, so a long list slides up over its own field.
 */
class ScSpinner(context: Context, attrs: AttributeSet?) : AppCompatSpinner(context, attrs) {

    override fun performClick(): Boolean {
        val choices = adapter ?: return false
        if (choices.count > 0) {
            ScDropdown.show(dropdownField(), DropdownRows(choices), selectedItemPosition) { setSelection(it) }
        }
        return true
    }

    // only a tap opens the menu: a Spinner also opens the menu of Android on a long press or a drag
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!isEnabled) return true
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> isPressed = true
            MotionEvent.ACTION_CANCEL -> isPressed = false
            MotionEvent.ACTION_UP -> {
                isPressed = false
                if (event.x.toInt() in 0..width && event.y.toInt() in 0..height) performClick()
            }
        }
        return true
    }
}

/** Named in the app theme (viewInflaterClass), so that every Spinner in a layout is a [ScSpinner]. */
@Keep
class ScViewInflater : MaterialComponentsViewInflater() {
    override fun createSpinner(context: Context, attrs: AttributeSet?): AppCompatSpinner = ScSpinner(context, attrs)
}
