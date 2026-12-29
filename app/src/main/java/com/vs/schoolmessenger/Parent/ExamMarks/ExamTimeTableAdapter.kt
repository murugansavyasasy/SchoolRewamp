package com.vs.schoolmessenger.Parent.ExamMarks

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTableRewampModel.ExamTimetable
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.databinding.ExamTimeTableItemBinding

/** The exams that have a timetable. */
class ExamTimeTableAdapter(private val onOpen: (ExamTimetable) -> Unit) :
    RecyclerView.Adapter<ExamTimeTableAdapter.ExamHolder>() {

    private var exams = emptyList<ExamTimetable>()

    fun show(exams: List<ExamTimetable>) {
        this.exams = exams
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = exams.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ExamHolder {
        val binding = ExamTimeTableItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        binding.lytExam.stackOnLargeText()
        return ExamHolder(binding)
    }

    override fun onBindViewHolder(holder: ExamHolder, position: Int) = holder.bind(exams[position])

    inner class ExamHolder(private val binding: ExamTimeTableItemBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(exam: ExamTimetable) {
            val context = binding.root.context
            binding.lblExamName.text = exam.examName
            binding.btnViewSchedule.contentDescription =
                context.getString(R.string.sc_ct_subjects_and_tests, context.getString(R.string.view_schedule), exam.examName.orEmpty())
            binding.btnViewSchedule.setOnClickListener { onOpen(exam) }
        }
    }
}
