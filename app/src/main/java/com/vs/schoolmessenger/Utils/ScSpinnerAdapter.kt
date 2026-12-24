package com.vs.schoolmessenger.Utils

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.BaseAdapter
import android.widget.CheckedTextView
import android.widget.TextView
import androidx.annotation.LayoutRes
import com.vs.schoolmessenger.R

/**
 * Text choices of a dropdown, with the same open row in every screen.
 * [label] is the text of a choice; [menuLabel] only when the open menu says it differently.
 */
open class ScSpinnerAdapter<T>(
    private val context: Context,
    items: List<T>?,
    @LayoutRes private val fieldLayout: Int = R.layout.simple_spinner_item,
    private val label: (T) -> CharSequence?,
    private val menuLabel: (T) -> CharSequence? = label
) : BaseAdapter() {

    private val items: List<T> = items ?: emptyList()
    private var hidesFirst = false

    var selectedPosition = -1

    /** The first choice is only a hint in the field, so the menu leaves it out. */
    fun enableFirstItemAsHint() {
        hidesFirst = true
    }

    override fun getCount() = items.size
    override fun getItem(position: Int): Any? = items[position]
    override fun getItemId(position: Int) = position.toLong()

    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = convertView ?: LayoutInflater.from(context).inflate(fieldLayout, parent, false)
        view.findViewById<TextView>(R.id.lblTextItem).text = label(items[position])
        return view
    }

    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup?): View {
        if (hidesFirst && position == 0) return View(context).apply { layoutParams = ViewGroup.LayoutParams(0, 0) }
        val row = convertView as? CheckedTextView ?: LayoutInflater.from(context)
            .inflate(R.layout.sc_spinner_dropdown_item, parent, false) as CheckedTextView
        row.text = menuLabel(items[position])
        row.isChecked = position == selectedPosition
        return row
    }

    /** The same rows for a menu that is not opened by a Spinner. */
    fun asMenu(): BaseAdapter = object : BaseAdapter() {
        override fun getCount() = this@ScSpinnerAdapter.count
        override fun getItem(position: Int) = this@ScSpinnerAdapter.getItem(position)
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup?) =
            this@ScSpinnerAdapter.getDropDownView(position, convertView, parent)
    }
}

/** Choices under a text field (AutoCompleteTextView); [current] is the text that gets the tick. */
class ScOptionAdapter(context: Context, options: List<String>, private val current: () -> String?) :
    ArrayAdapter<String>(context, R.layout.sc_spinner_dropdown_item, options) {

    override fun getView(position: Int, convertView: View?, parent: ViewGroup): View =
        super.getView(position, convertView, parent).also {
            (it as CheckedTextView).isChecked = getItem(position) == current()
        }
}
