package com.vs.schoolmessenger.Parent.QuizExam.Adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.text.bold
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.QuizExam.Model.QuizExamList.GetQuizExamListData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.LessonPlan.filledIn
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.databinding.ReciverQuizUpcomingItemBinding

/** The quizzes of the child, to take or completed. */
class QuizAdapter(private val onOpen: (GetQuizExamListData) -> Unit) : RecyclerView.Adapter<QuizAdapter.QuizHolder>() {

    private var quizzes = emptyList<GetQuizExamListData>()
    private var canPlay = true
    private var highlighted: GetQuizExamListData? = null

    @SuppressLint("NotifyDataSetChanged") // always a whole new list: loaded or searched
    fun show(quizzes: List<GetQuizExamListData>, canPlay: Boolean) {
        this.quizzes = quizzes
        this.canPlay = canPlay
        notifyDataSetChanged()
    }

    /** Gives [quiz] another background, null takes it away. */
    fun highlight(quiz: GetQuizExamListData?) {
        val changed = listOfNotNull(highlighted, quiz).map(quizzes::indexOf)
        highlighted = quiz
        changed.filter { it >= 0 }.forEach(::notifyItemChanged)
    }

    override fun getItemCount() = quizzes.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        QuizHolder(ReciverQuizUpcomingItemBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: QuizHolder, position: Int) = holder.bind(quizzes[position])

    inner class QuizHolder(private val row: ReciverQuizUpcomingItemBinding) : RecyclerView.ViewHolder(row.root) {

        private val context = row.root.context

        init {
            row.lytFacts.stackOnLargeText()
            row.lytBottom.stackOnLargeText()
            if (row.lytFacts.orientation == LinearLayout.VERTICAL) { // the lines stand between columns only
                row.lytFacts.children.filter { it.javaClass == View::class.java }.forEach { it.isVisible = false }
            }
            row.lblPlayNow.showStartIcon(R.drawable.ic_sc_play_fill, R.color.white, R.dimen.fourteen)
        }

        fun bind(quiz: GetQuizExamListData) {
            row.lblTitle.text = quiz.title?.trim()
            row.lblQuizDescription.showOrHide(filledIn(quiz.description))
            row.lblSubject.text = filledIn(quiz.subject) ?: context.getString(R.string.fee_no_value)
            row.lblLevel.text = quiz.level.toString()
            row.lblMaxMarks.text = quiz.max_mark.toString()
            row.lblQuestion.text = quiz.no_of_questions.toString()
            row.lblCreatedOn.showOrHide(filledIn(quiz.created_on)?.let {
                "${context.getString(R.string.created_on)} ${leftToRight(Constant.convertDateFormatType(it))}"
            })
            row.lblPostedby.showOrHide(filledIn(quiz.sent_by)?.let { sender ->
                buildSpannedString {
                    append(context.getString(R.string.posted_by)).append(": ")
                    color(ContextCompat.getColor(context, R.color.sc_ink)) { bold { append(sender) } }
                }
            })
            row.lblPlayNow.isVisible = canPlay
            row.imgOpen.isVisible = !canPlay
            val colour = if (quiz === highlighted) R.color.sc_primary_soft else R.color.white
            row.root.setBackgroundColor(ContextCompat.getColor(context, colour))
            row.root.setOnClickListener { onOpen(quiz) }
        }
    }
}
