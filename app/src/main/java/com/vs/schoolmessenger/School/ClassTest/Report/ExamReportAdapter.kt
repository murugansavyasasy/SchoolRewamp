package com.vs.schoolmessenger.School.ClassTest.Report

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.ClassTest.Report.Model.ExamlistModel
import com.vs.schoolmessenger.School.ClassTest.Report.Model.SectionModeldata
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.databinding.ItemExamReportBinding
import com.vs.schoolmessenger.databinding.ItemExamReportSectionBinding

/** A card for each created class test, with its sections to open. */
class ExamReportAdapter(
    private val onOpen: (ExamlistModel, SectionModeldata) -> Unit,
    private val onDelete: (ExamlistModel) -> Unit
) : RecyclerView.Adapter<ExamReportAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemExamReportBinding) : RecyclerView.ViewHolder(binding.root)

    private var tests = emptyList<ExamlistModel>()

    @SuppressLint("NotifyDataSetChanged") // the list is loaded as a whole
    fun show(tests: List<ExamlistModel>) {
        this.tests = tests
        notifyDataSetChanged()
    }

    override fun getItemCount() = tests.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemExamReportBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.binding.run {
        val test = tests[position]
        val context = root.context
        // Gson leaves the list null when the API does not send it
        val sections = (test.sections as List<SectionModeldata>?).orEmpty()
        lblTestName.text = test.examName
        lblClass.showOrHide(
            sections.firstOrNull()?.className?.let { "${context.getString(R.string.Standard).trim()} $it" }
        )
        val sender = test.sentBy?.takeIf { it.isNotBlank() }?.let { "${context.getString(R.string.send_by)}: $it" }
        lblSent.showOrHide(context.joinWithLine(listOf(sender, leftToRight(test.sentOn))))
        btnDelete.isVisible = test.candelete
        btnDelete.setOnClickListener { onDelete(test) }

        lytSections.removeAllViews()
        sections.forEach { section ->
            val row = ItemExamReportSectionBinding.inflate(LayoutInflater.from(context), lytSections, true)
            row.lblSection.text = context.getString(R.string.section, section.sectionName)
            row.lblInside.text = context.countsOf(section)
            row.root.setOnClickListener { onOpen(test, section) }
        }
    }

    /** "2 subjects, 3 activities" */
    private fun Context.countsOf(section: SectionModeldata): String {
        val subjects = section.subjects.orEmpty()
        val activities = subjects.sumOf { it.activities.orEmpty().size }
        return getString(
            R.string.sc_ct_subjects_and_tests,
            resources.getQuantityString(R.plurals.sc_ct_subjects, subjects.size, subjects.size),
            resources.getQuantityString(R.plurals.sc_ct_activities, activities, activities)
        )
    }
}
