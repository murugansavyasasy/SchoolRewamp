package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Exam

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Exam.OneViewExamSubjectMark
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewExamFormat
import com.vs.schoolmessenger.databinding.ItemOneViewCompareRowBinding

/** "You vs class" rows on the exam detail screen, from exams[i].subjects. */
class OneViewCompareRowAdapter(
    private val subjects: List<OneViewExamSubjectMark>
) : RecyclerView.Adapter<OneViewCompareRowAdapter.CompareViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CompareViewHolder {
        val binding = ItemOneViewCompareRowBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return CompareViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CompareViewHolder, position: Int) {
        holder.bind(subjects[position])
    }

    override fun getItemCount(): Int = subjects.size

    class CompareViewHolder(private val binding: ItemOneViewCompareRowBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(subject: OneViewExamSubjectMark) {
            val context = binding.root.context
            fun pct(raw: String?) = if (raw.isNullOrBlank()) "—"
            else context.getString(R.string.one_view_percent, raw.trim())

            binding.lblCompareSubject.text = subject.subject_name.orEmpty()
            binding.lblCompareYou.text = pct(subject.percentage)
            binding.viewCompareBar.setValues(
                OneViewExamFormat.valueOrNull(subject.percentage),
                OneViewExamFormat.valueOrNull(subject.class_average),
                OneViewExamFormat.valueOrNull(subject.class_highest)
            )
            binding.lblCompareNote.text = context.getString(
                R.string.one_view_exam_class_note, pct(subject.class_average), pct(subject.class_highest)
            )
        }
    }
}
