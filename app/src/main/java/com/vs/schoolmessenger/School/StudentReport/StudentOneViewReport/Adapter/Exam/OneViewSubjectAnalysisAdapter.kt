package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Exam

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Exam.OneViewSubjectAnalysis
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewExamBinder
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewExamFormat
import com.vs.schoolmessenger.databinding.ItemOneViewSubjectAnalysisBinding

/**
 * Subject analysis rows (Subjects tab): name + trend pill + average,
 * "Best x% in A · Lowest y% in B", "Latest A+ (97%) · +32.6 pts vs class · Failed in n".
 */
class OneViewSubjectAnalysisAdapter(
    private val items: List<OneViewSubjectAnalysis>
) : RecyclerView.Adapter<OneViewSubjectAnalysisAdapter.AnalysisViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AnalysisViewHolder {
        val binding = ItemOneViewSubjectAnalysisBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return AnalysisViewHolder(binding)
    }

    override fun onBindViewHolder(holder: AnalysisViewHolder, position: Int) {
        holder.bind(items[position], showDivider = position > 0)
    }

    override fun getItemCount(): Int = items.size

    class AnalysisViewHolder(private val binding: ItemOneViewSubjectAnalysisBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: OneViewSubjectAnalysis, showDivider: Boolean) {
            val context = binding.root.context
            binding.viewDivider.visibility = if (showDivider) View.VISIBLE else View.GONE
            binding.lblAnalysisSubject.text = item.subject_name.orEmpty()
            binding.lblAnalysisAverage.text = context.getString(R.string.one_view_percent, item.average.orDash())

            // Trend pill: "+7 pts" (up), "−3 pts" (down), "Steady −3 pts" (steady)
            val trend = OneViewExamFormat.trendOf(item.trend)
            val delta = OneViewExamFormat.signed(item.trend_delta)
            val trendText = if (trend == OneViewExamFormat.Trend.STEADY)
                context.getString(R.string.one_view_exam_steady_pts, delta)
            else context.getString(R.string.one_view_exam_pts, delta)
            OneViewExamBinder.bindTrendPill(binding.pillAnalysisTrend, trend, trendText)

            binding.lblAnalysisDetail.text = context.getString(
                R.string.one_view_exam_best_lowest,
                item.best_percentage.orDash(), item.best_exam_name.orDash(),
                item.lowest_percentage.orDash(), item.lowest_exam_name.orDash()
            )

            val meta = StringBuilder(
                context.getString(
                    R.string.one_view_exam_latest_meta,
                    item.latest_grade.orDash(), item.latest_percentage.orDash(),
                    OneViewExamFormat.signed(item.vs_class_average)
                )
            )
            val failed = item.failed_exams?.trim()?.toIntOrNull() ?: 0
            if (failed > 0) {
                meta.append(" · ").append(context.getString(R.string.one_view_exam_failed_in, failed.toString()))
            }
            binding.lblAnalysisMeta.text = meta
        }

        private fun String?.orDash(): String = if (this.isNullOrBlank()) "—" else this.trim()
    }
}
