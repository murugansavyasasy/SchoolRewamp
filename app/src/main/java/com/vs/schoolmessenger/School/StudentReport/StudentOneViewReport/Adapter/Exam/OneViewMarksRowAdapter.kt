package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Exam

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Exam.OneViewExamSubjectMark
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewExamFormat
import com.vs.schoolmessenger.databinding.ItemOneViewMarksRowBinding

/**
 * Marks table body rows: Subject | obtained / max | % | Grade | Result.
 * Result: "P" → green Pass, "F" → red Fail. When the API sends a "special" value
 * (e.g. absent), it is shown in the Result column instead.
 */
class OneViewMarksRowAdapter(
    private val subjects: List<OneViewExamSubjectMark>
) : RecyclerView.Adapter<OneViewMarksRowAdapter.MarksViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MarksViewHolder {
        val binding = ItemOneViewMarksRowBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return MarksViewHolder(binding)
    }

    override fun onBindViewHolder(holder: MarksViewHolder, position: Int) {
        holder.bind(subjects[position])
    }

    override fun getItemCount(): Int = subjects.size

    class MarksViewHolder(private val binding: ItemOneViewMarksRowBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(subject: OneViewExamSubjectMark) {
            val context = binding.root.context
            binding.lblMarksSubject.text = subject.subject_name.orEmpty()
            binding.lblMarksObtained.text = "${subject.obtained.orDash()} / ${subject.max.orDash()}"
            binding.lblMarksPercent.text = subject.percentage.orDash()
            binding.lblMarksGrade.text = subject.grade.orDash()

            val special = subject.special?.trim().orEmpty()
            val (text, colorRes) = when {
                special.isNotEmpty() -> special to R.color.one_view_text_muted
                OneViewExamFormat.isPass(subject.result) ->
                    context.getString(R.string.one_view_exam_pass) to R.color.one_view_approved_text
                OneViewExamFormat.isFail(subject.result) ->
                    context.getString(R.string.one_view_exam_fail) to R.color.one_view_rejected_text
                else -> "—" to R.color.one_view_text_muted
            }
            binding.lblMarksResult.text = text
            binding.lblMarksResult.setTextColor(ContextCompat.getColor(context, colorRes))
        }

        private fun String?.orDash(): String = if (this.isNullOrBlank()) "—" else this.trim()
    }
}
