package com.vs.schoolmessenger.School.QuizExam.Adapter.ExamQuizReport

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.LessonPlan.filledIn
import com.vs.schoolmessenger.School.QuizExam.ExamQuizReportListener
import com.vs.schoolmessenger.School.QuizExam.Model.QuizReport.GetQuizExamReportData
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.databinding.ExamQuizReportItemBinding

class ExamQuizReportAdapter(
    private val listener: ExamQuizReportListener
) : RecyclerView.Adapter<ExamQuizReportAdapter.QuizHolder>() {

    private var quizzes = emptyList<GetQuizExamReportData>()

    @SuppressLint("NotifyDataSetChanged") // another list after each search
    fun show(quizzes: List<GetQuizExamReportData>) {
        this.quizzes = quizzes
        notifyDataSetChanged()
    }

    override fun getItemCount() = quizzes.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = QuizHolder(
        ExamQuizReportItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: QuizHolder, position: Int) = holder.bind(quizzes[position], position)

    inner class QuizHolder(private val view: ExamQuizReportItemBinding) : RecyclerView.ViewHolder(view.root) {

        fun bind(quiz: GetQuizExamReportData, position: Int) {
            val context = view.root.context
            view.viewLine.isVisible = position > 0
            // the pictures are too large to draw at their own size
            Glide.with(view.imgQuiz).load(PICTURES[position % PICTURES.size]).into(view.imgQuiz)
            view.lblLevel.showOrHide(filledIn(quiz.level)?.let { "${context.getString(R.string.level)} $it" })
            view.lblTitle.text = quiz.title
            view.lblDescription.showOrHide(filledIn(quiz.description))
            view.lblSubject.showOrHide(filledIn(quiz.subject))
            view.lblPending.isVisible = !quiz.open_to_student
            view.lblSentAt.showOrHide(filledIn(quiz.sent_time)?.let {
                context.getString(R.string.sent_at) + Constant.convertDateFormatType(it)
            })
            view.lblPostedBy.showOrHide(filledIn(quiz.sent_by)?.let { "${context.getString(R.string.posted_by)} : $it" })

            view.btnOptions.isVisible = quiz.can_edit || quiz.can_delete
            view.btnOptions.setOnClickListener { listener.onOptions(quiz, it) }
            view.btnAddQuestion.setOnClickListener { listener.onAddQuestions(quiz) }
            view.btnSubmissions.setOnClickListener { listener.onSubmissions(quiz) }
        }

        private fun TextView.showOrHide(value: String?) {
            text = value
            isVisible = value != null
        }
    }

    private companion object {
        val PICTURES = intArrayOf(R.drawable.quiz1, R.drawable.quiz2, R.drawable.quiz3)
    }
}
