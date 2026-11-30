package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.OneView

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.ImageView
import android.widget.TextView
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.R

/**
 * Academic-year dropdown for the One View header. Same look as NewAcademicYearAdapter
 * (white text when closed, tick on the selected row). The year with
 * current_academic_year = true shows "Current year" on the closed pill and
 * "2026-2027(Current year)" in the dropdown list. Other years show their "year" text as received.
 */
class OneViewAcademicYearAdapter(
    private val context: Context,
    private val items: List<AcademicYear>
) : BaseAdapter() {

    var selectedPosition: Int = -1

    override fun getCount(): Int = items.size
    override fun getItem(position: Int): Any = items[position]
    override fun getItemId(position: Int): Long = position.toLong()

    // Closed pill: "Current year" for the current academic year, otherwise the year text.
    private fun closedLabelAt(position: Int): String {
        val year = items[position]
        return if (year.current_academic_year) context.getString(R.string.one_view_current_year)
        else year.year
    }

    // Dropdown list: "2026-2027(Current year)" for the current academic year, otherwise the year text.
    private fun listLabelAt(position: Int): String {
        val year = items[position]
        return if (year.current_academic_year)
            context.getString(R.string.one_view_current_year_with_year, year.year)
        else year.year
    }

    @SuppressLint("ViewHolder")
    override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = LayoutInflater.from(context).inflate(R.layout.new_simple_spinner_item, parent, false)
        view.findViewById<TextView>(R.id.lblTextItem).text = closedLabelAt(position)
        return view
    }

    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup?): View {
        val view = LayoutInflater.from(context).inflate(R.layout.new_item_spinner_with_tick, parent, false)
        view.findViewById<TextView>(R.id.textViewItem).text = listLabelAt(position)
        view.findViewById<ImageView>(R.id.imageTick).visibility =
            if (position == selectedPosition) View.VISIBLE else View.GONE
        return view
    }
}
