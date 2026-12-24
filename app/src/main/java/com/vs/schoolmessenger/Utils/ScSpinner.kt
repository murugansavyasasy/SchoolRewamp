package com.vs.schoolmessenger.Utils

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import androidx.annotation.Keep
import androidx.appcompat.widget.AppCompatSpinner
import com.google.android.material.theme.MaterialComponentsViewInflater

/** A Spinner whose menu lines up with the box around it. The look of the menu is the SC.Spinner style. */
class ScSpinner(context: Context, attrs: AttributeSet?) : AppCompatSpinner(context, attrs) {

    override fun performClick(): Boolean {
        placeMenu()
        return super.performClick()
    }

    // a long press or a drag opens the menu without a click
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) placeMenu()
        return super.onTouchEvent(event)
    }

    private fun placeMenu() {
        val place = DropdownPlace(this, dropdownField(), count)
        dropDownWidth = place.width
        // the Spinner adds its own padding to the offset, mirrored in right-to-left
        dropDownHorizontalOffset = if (layoutDirection == View.LAYOUT_DIRECTION_RTL)
            width - paddingRight - place.width - place.left
        else place.left - paddingLeft
        dropDownVerticalOffset = place.verticalOffset
    }
}

/** Named in the app theme (viewInflaterClass), so that every Spinner in a layout is a [ScSpinner]. */
@Keep
class ScViewInflater : MaterialComponentsViewInflater() {
    override fun createSpinner(context: Context, attrs: AttributeSet?): AppCompatSpinner = ScSpinner(context, attrs)
}
