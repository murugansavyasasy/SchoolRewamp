package com.vs.schoolmessenger.School.SchoolStrength.Adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.animation.PathInterpolator
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.SchoolStrength.Model.Section
import com.vs.schoolmessenger.School.SchoolStrength.Model.Standard
import com.vs.schoolmessenger.School.SchoolStrength.StrengthStyle
import com.vs.schoolmessenger.School.SchoolStrength.orZero
import com.vs.schoolmessenger.databinding.SchoolstrengthReportBinding
import com.vs.schoolmessenger.databinding.SchoolstrengthReportDetailBinding

/** The standards; View details opens the sections of one standard at a time. */
class SchoolStrengthAdapter(
    private val standards: List<Standard>,
    private val style: StrengthStyle
) : RecyclerView.Adapter<SchoolStrengthAdapter.StandardHolder>() {

    private var openPosition = RecyclerView.NO_POSITION

    class StandardHolder(val row: SchoolstrengthReportBinding) : RecyclerView.ViewHolder(row.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        StandardHolder(SchoolstrengthReportBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = standards.size

    override fun onBindViewHolder(holder: StandardHolder, position: Int) {
        val row = holder.row
        val context = row.root.context
        val standard = standards[position]
        val sections = standard.sections.orEmpty()
        val isOpen = position == openPosition

        row.lblStandard.text = nameOf(context.getString(R.string.Standard), " - ", standard.name)
        row.lblTotalStudents.text =
            style.withBold("${context.getString(R.string.total_students)} : ", standard.total_students.orZero())
        style.showGenders(row.counts, row.barGenders, standard.boys_count, standard.girls_count, standard.other_count)

        row.lblDetails.isVisible = sections.isNotEmpty()
        row.lblDetails.setText(if (isOpen) R.string.sc_strength_hide_details else R.string.view_details)
        row.lblDetails.setCompoundDrawablesRelativeWithIntrinsicBounds(
            0, 0, if (isOpen) R.drawable.ic_sc_strength_caret_up else R.drawable.ic_sc_strength_caret_down, 0
        )
        row.lblDetails.contentDescription = "${row.lblDetails.text} ${row.lblStandard.text}"
        row.lblDetails.setOnClickListener { toggle(holder.bindingAdapterPosition) }

        row.lnrSections.isVisible = isOpen
        row.lnrSections.removeAllViews()
        if (isOpen) {
            sections.forEach { addSection(row.lnrSections, it) }
            openSoftly(row.lnrSections)
        }
    }

    private fun toggle(position: Int) {
        if (position == RecyclerView.NO_POSITION) return
        val closing = openPosition
        openPosition = if (position == closing) RecyclerView.NO_POSITION else position
        if (closing != RecyclerView.NO_POSITION) notifyItemChanged(closing)
        if (openPosition != RecyclerView.NO_POSITION) notifyItemChanged(openPosition)
    }

    private fun addSection(sections: ViewGroup, section: Section) {
        val context = sections.context
        val row = SchoolstrengthReportDetailBinding.inflate(LayoutInflater.from(context), sections, true)
        row.lblSection.text = nameOf(context.getString(R.string.Section), "-", section.name)
        row.lblTotalStudents.text =
            style.withBold("${context.getString(R.string.total_students)} - ", section.total_students.orZero())
        style.showGenders(row.counts, row.barGenders, section.boys_count, section.girls_count, section.others_count)
    }

    private fun nameOf(label: String, divider: String, name: String?) =
        if (name.isNullOrBlank()) label.trim() else "${label.trim()}$divider${name.trim()}"

    private fun openSoftly(sections: ViewGroup) {
        sections.alpha = 0f
        sections.translationY = -sections.resources.getDimension(R.dimen.six)
        sections.animate().alpha(1f).translationY(0f).setDuration(OPEN_MS)
            .setInterpolator(PathInterpolator(0.2f, 0.8f, 0.2f, 1f))
    }

    private companion object {
        const val OPEN_MS = 240L
    }
}
