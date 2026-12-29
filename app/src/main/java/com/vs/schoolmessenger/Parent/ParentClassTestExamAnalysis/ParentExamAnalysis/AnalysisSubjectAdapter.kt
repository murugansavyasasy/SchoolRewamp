package com.vs.schoolmessenger.Parent.ParentClassTestExamAnalysis.ParentExamAnalysis

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.Adapter.ClassTestAdapter
import com.vs.schoolmessenger.Parent.ClassTestMark.MarkBarView
import com.vs.schoolmessenger.Parent.ClassTestMark.plain
import com.vs.schoolmessenger.Parent.ClassTestMark.scoredOf
import com.vs.schoolmessenger.Parent.ClassTestMark.shareOf
import com.vs.schoolmessenger.Parent.ClassTestMark.show
import com.vs.schoolmessenger.Parent.ClassTestMark.toMark
import com.vs.schoolmessenger.Parent.ClassTestMark.toTestMark
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.ExamReview.ApiResponseModel.SubjectExamAnalysis
import com.vs.schoolmessenger.databinding.ItemAnalysisSubjectBinding
import com.vs.schoolmessenger.databinding.ItemMarkActivityBinding

/** Each subject with its share of all marks. A tap opens the marks of every exam. */
class AnalysisSubjectAdapter(
    private val subjects: List<SubjectExamAnalysis>
) : RecyclerView.Adapter<AnalysisSubjectAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemAnalysisSubjectBinding) : RecyclerView.ViewHolder(binding.root)

    private val openIds = mutableSetOf<String?>()

    override fun getItemCount() = subjects.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemAnalysisSubjectBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.binding.run {
        val context = root.context
        val subject = subjects[position]
        val scored = subject.obtained_marks.toMark()
        val total = subject.total_marks.toMark()
        val isOpen = subject.subject_id in openIds
        lblSubject.text = subject.subject_name
        lblMarks.text = context.scoredOf(scored.plain(), total.plain())
        lblPercent.text = subject.percentage
        barSubject.show(listOf(MarkBarView.Part(shareOf(scored, total), R.color.sc_primary_strong)))
        imgCaret.rotation = if (isOpen) ClassTestAdapter.OPEN_ROTATION else 0f

        lytExams.removeAllViews()
        if (isOpen) subject.marks.orEmpty().forEachIndexed { index, mark ->
            ItemMarkActivityBinding.inflate(LayoutInflater.from(context), lytExams, true)
                .show(index + 1, mark.toTestMark())
        }
        lytSubject.setOnClickListener {
            if (!openIds.remove(subject.subject_id)) openIds.add(subject.subject_id)
            notifyItemChanged(holder.bindingAdapterPosition)
        }
    }
}
