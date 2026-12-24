package com.vs.schoolmessenger.School.ExamMarkUpload.MapActivity

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.CheckedTextView
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.ScSpinnerAdapter

/** Columns read from the marks image. The first row is the title of the menu and can not be chosen. */
class SpinnerMarkUploadAdapter(private val context: Context, private val items: List<String>) :
    ScSpinnerAdapter<String>(context, items, label = { it }) {

    // The field shows the chosen column, or a hint while nothing is chosen
    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View =
        super.getView(position, convertView, parent).also {
            it.findViewById<TextView>(R.id.lblTextItem).text =
                items.getOrNull(selectedPosition) ?: context.getString(R.string.please_select_a_value)
        }

    // Rows are not reused, because the title looks different
    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup?): View =
        super.getDropDownView(position, null, parent).also {
            if (position != 0) return@also
            val title = it as CheckedTextView
            title.background = null
            title.setCompoundDrawablesRelative(null, null, null, null)
            title.setTextColor(ContextCompat.getColor(context, R.color.dark_bg_orange_2))
        }
}
