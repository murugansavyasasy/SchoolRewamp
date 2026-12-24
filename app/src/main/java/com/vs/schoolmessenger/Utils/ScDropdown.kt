package com.vs.schoolmessenger.Utils

import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.widget.ListAdapter
import android.widget.ListView
import androidx.appcompat.widget.ListPopupWindow
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/** The one dropdown menu of the app, for fields that are not a Spinner. A [ScSpinner] opens the same menu. */
object ScDropdown {

    fun show(field: View, items: List<String>, selected: Int, onPick: (Int) -> Unit) =
        show(field, ScSpinnerAdapter(field.context, items, label = { it }).asMenu(), selected, onPick)

    /** Rows of [adapter] show their choice by the activated or checked state, see drawable/sc_dropdown_row. */
    fun show(field: View, adapter: ListAdapter, selected: Int, onPick: (Int) -> Unit) {
        val place = DropdownPlace(field, field, adapter.count)
        ListPopupWindow(field.context).apply {
            anchorView = field
            isModal = true
            width = place.width
            horizontalOffset = place.left
            verticalOffset = place.verticalOffset
            setBackgroundDrawable(ContextCompat.getDrawable(field.context, R.drawable.sc_dropdown_menu))
            setAdapter(adapter)
            setOnItemClickListener { _, _, position, _ ->
                dismiss()
                onPick(position)
            }
            show()
            listView?.choiceMode = ListView.CHOICE_MODE_SINGLE
            if (selected >= 0) setSelection(selected)
        }
    }
}

/**
 * Where a menu opens: as wide as the [field] and just under it, or above it when there is more room there.
 * [left] and [verticalOffset] are measured from the [anchor], which can be a smaller view inside the field.
 */
class DropdownPlace(anchor: View, field: View, rowCount: Int) {

    val width: Int
    val left: Int
    val verticalOffset: Int

    init {
        val res = anchor.resources
        val screen = Rect().also(anchor::getWindowVisibleDisplayFrame)
        val anchorAt = IntArray(2).also(anchor::getLocationOnScreen)
        val fieldAt = IntArray(2).also(field::getLocationOnScreen)
        val isRtl = field.layoutDirection == View.LAYOUT_DIRECTION_RTL

        // a small pill still opens a readable menu, kept inside the screen
        val side = res.getDimensionPixelSize(R.dimen.eight)
        width = maxOf(field.width, res.getDimensionPixelSize(R.dimen.two_hundred))
        val start = if (isRtl) fieldAt[0] + field.width - width else fieldAt[0]
        val inScreen = if (width == field.width) start
        else start.coerceAtMost(screen.right - side - width).coerceAtLeast(screen.left + side)
        left = inScreen - anchorAt[0]

        val gap = res.getDimensionPixelSize(R.dimen.six)
        val fieldBottom = fieldAt[1] + field.height
        val roomBelow = screen.bottom - fieldBottom
        val roomAbove = fieldAt[1] - screen.top
        val opensAbove = rowCount * res.getDimensionPixelSize(R.dimen.fourty_eight) > roomBelow && roomAbove > roomBelow
        verticalOffset = if (opensAbove) fieldAt[1] - anchorAt[1] - gap
        else fieldBottom - (anchorAt[1] + anchor.height) + gap
    }
}

/** The box around a dropdown: the nearest parent with a visible background that is about as tall. */
fun View.dropdownField(): View {
    val tallest = height + resources.getDimensionPixelSize(R.dimen.twenty_four)
    var box = parent as? View
    while (box != null && box.height <= tallest) {
        val background = box.background
        if (background != null && (background as? ColorDrawable)?.alpha != 0) return box
        box = box.parent as? View
    }
    return this
}
