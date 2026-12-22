package com.vs.schoolmessenger.School.AbsenteesMarking

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.SectionList.Section
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList.Standard
import com.vs.schoolmessenger.R

/** One class-section of the get-standards response (Standard.sections flattened). */
data class AttendanceClassRow(val standard: Standard, val section: Section) {
    /** Row title "<standard name>-<section name>", both from get-standards. */
    val title: String get() = "${standard.name}-${section.name}"

    companion object {
        /** Flattens get-standards data into one row per section (standards without sections give no row). */
        fun from(standards: List<Standard>?): List<AttendanceClassRow> =
            standards.orEmpty().flatMap { standard ->
                standard.sections.orEmpty().map { section -> AttendanceClassRow(standard, section) }
            }
    }
}

/**
 * Module 7 redesign: the "Standards" list of AttendanceMark (item_atm_class). Mark attendance tab: each row
 * shows the "Mark" pill; Reports tab ([isReportMode]): a caret. Tapping a row calls [onClassClick].
 */
class AttendanceClassAdapter(
    private val onClassClick: (AttendanceClassRow) -> Unit
) : RecyclerView.Adapter<AttendanceClassAdapter.ClassViewHolder>() {

    private var rows: List<AttendanceClassRow> = emptyList()
    private var isReportMode = false

    fun submit(newRows: List<AttendanceClassRow>, reportMode: Boolean) {
        rows = newRows
        isReportMode = reportMode
        notifyDataSetChanged()
    }

    fun setReportMode(reportMode: Boolean) {
        if (isReportMode == reportMode) return
        isReportMode = reportMode
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ClassViewHolder =
        ClassViewHolder(
            LayoutInflater.from(parent.context).inflate(R.layout.item_atm_class, parent, false)
        )

    override fun onBindViewHolder(holder: ClassViewHolder, position: Int) {
        holder.bind(rows[position], isReportMode, onClassClick)
    }

    override fun getItemCount(): Int = rows.size

    class ClassViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val lblName: TextView = itemView.findViewById(R.id.lblAtmClassName)
        private val lblMark: TextView = itemView.findViewById(R.id.lblAtmMark)
        private val imgCaret: ImageView = itemView.findViewById(R.id.imgAtmCaret)

        fun bind(row: AttendanceClassRow, reportMode: Boolean, onClick: (AttendanceClassRow) -> Unit) {
            lblName.text = row.title
            lblMark.visibility = if (reportMode) View.GONE else View.VISIBLE
            imgCaret.visibility = if (reportMode) View.VISIBLE else View.GONE
            // TalkBack: "Mark attendance for <class>" on the Mark tab, "<class>" on Reports (row is the button)
            itemView.contentDescription =
                if (reportMode) row.title
                else itemView.context.getString(R.string.sc_atm_mark_class_cd, row.title)
            itemView.setOnClickListener { onClick(row) }
        }
    }
}
