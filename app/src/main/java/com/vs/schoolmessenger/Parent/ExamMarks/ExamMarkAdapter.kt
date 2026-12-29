package com.vs.schoolmessenger.Dashboard.Parent

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ExamMarks.ExamMarkModel.ExamDataRewamp
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.databinding.ItemExamCardBinding

/** The published reports, each with its marks and its progress card. */
class ExamMarkAdapter(
    private val onOpenMarks: (ExamDataRewamp) -> Unit,
    private val onOpenProgress: (ExamDataRewamp) -> Unit
) : RecyclerView.Adapter<ExamMarkAdapter.ReportHolder>() {

    private var reports = emptyList<ExamDataRewamp>()

    fun show(reports: List<ExamDataRewamp>) {
        this.reports = reports
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = reports.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReportHolder {
        val binding = ItemExamCardBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        binding.lblViewMarks.showStartIcon(R.drawable.ic_sc_chart_bar_bold, size = R.dimen.eighteen)
        binding.lblViewProgress.showStartIcon(R.drawable.ic_sc_file_text, size = R.dimen.eighteen)
        binding.lytActions.stackOnLargeText()
        return ReportHolder(binding)
    }

    override fun onBindViewHolder(holder: ReportHolder, position: Int) = holder.bind(reports[position])

    inner class ReportHolder(private val binding: ItemExamCardBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(report: ExamDataRewamp) = with(binding) {
            lblReportName.text = report.reportName
            lytActions.isVisible = report.mark_sent || report.report_sent
            lytViewMarks.isVisible = report.mark_sent
            lytViewProgress.isVisible = report.report_sent
            gapActions.isVisible = report.mark_sent && report.report_sent
            tagMarksNew.isVisible = !report.mark_viewed
            tagProgressNew.isVisible = !report.report_viewed
            btnViewMarks.setOnClickListener { onOpenMarks(report) }
            btnViewProgress.setOnClickListener { onOpenProgress(report) }
        }
    }
}
