package com.vs.schoolmessenger.Utils

import android.graphics.Rect
import android.graphics.drawable.ColorDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ListAdapter
import android.widget.ListView
import android.widget.SpinnerAdapter
import androidx.appcompat.widget.ListPopupWindow
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/** The one dropdown menu of the app. A [ScSpinner] opens it by itself, any other field calls [show]. */
object ScDropdown {

    fun show(field: View, items: List<String>, selected: Int, onPick: (Int) -> Unit) =
        show(field, DropdownRows(ScSpinnerAdapter(field.context, items, label = { it })), selected, onPick)

    /** Rows of [adapter] show their choice by the activated or checked state, see drawable/sc_dropdown_row. */
    fun show(field: View, adapter: ListAdapter, selected: Int, onPick: (Int) -> Unit) {
        val place = DropdownPlace(field, adapter.count)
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

/** The open rows of a Spinner adapter, as a list for [ScDropdown]. */
class DropdownRows(private val choices: SpinnerAdapter) : BaseAdapter() {
    override fun getCount() = choices.count
    override fun getItem(position: Int): Any? = choices.getItem(position)
    override fun getItemId(position: Int) = choices.getItemId(position)
    override fun isEnabled(position: Int) = (choices as? ListAdapter)?.isEnabled(position) ?: true
    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View =
        choices.getDropDownView(position, convertView, parent)
}

/** Where a menu opens: as wide as the [field] and just under it, or above it when there is more room there. */
private class DropdownPlace(field: View, rowCount: Int) {

    val width: Int
    val left: Int
    val verticalOffset: Int

    init {
        val res = field.resources
        val screen = Rect().also(field::getWindowVisibleDisplayFrame)
        val (fieldLeft, fieldTop) = IntArray(2).also(field::getLocationOnScreen)
        val isRtl = field.layoutDirection == View.LAYOUT_DIRECTION_RTL

        // a small pill still opens a readable menu, lined up with the side of the pill where it fits the screen
        val side = res.getDimensionPixelSize(R.dimen.eight)
        width = maxOf(field.width, res.getDimensionPixelSize(R.dimen.two_hundred))
        val fromRight = fieldLeft + field.width - width
        val opensFromRight = if (isRtl) fromRight >= screen.left + side
        else fieldLeft + width > screen.right - side && fromRight >= screen.left
        left = if (opensFromRight) field.width - width else 0

        val gap = res.getDimensionPixelSize(R.dimen.six)
        val roomBelow = screen.bottom - fieldTop - field.height
        val roomAbove = fieldTop - screen.top
        val opensAbove = rowCount * res.getDimensionPixelSize(R.dimen.fourty_eight) > roomBelow && roomAbove > roomBelow
        verticalOffset = if (opensAbove) -gap else gap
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
