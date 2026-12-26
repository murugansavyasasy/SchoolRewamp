package com.vs.schoolmessenger.Parent.QuizExam.Adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.vs.schoolmessenger.Parent.QuizExam.Model.MySubmission.QuizDetails
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Attachment.showPrints
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.School.QuizExam.optionLetter
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.databinding.ItemQuizAnswerBinding
import com.vs.schoolmessenger.databinding.SubmittedQuizPreviewItemBinding

/** The questions of a quiz with what the student answered. */
class QuizCompletedAdapter(
    private val questions: List<QuizDetails>
) : RecyclerView.Adapter<QuizCompletedAdapter.AnswerHolder>() {

    override fun getItemCount() = questions.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = AnswerHolder(
        SubmittedQuizPreviewItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: AnswerHolder, position: Int) = holder.bind(questions[position], position)

    class AnswerHolder(private val view: SubmittedQuizPreviewItemBinding) : RecyclerView.ViewHolder(view.root) {

        private val context = view.root.context

        fun bind(item: QuizDetails, position: Int) {
            view.lblQuestion.text = "${position + 1}. ${item.question.orEmpty()}"
            view.lblNotAnswered.isVisible = item.student_answer.isSameAs(Constant.N_A)
            showFiles(item)

            view.lytOptions.removeAllViews()
            item.options.orEmpty().forEachIndexed { index, option ->
                val row = ItemQuizAnswerBinding.inflate(LayoutInflater.from(context), view.lytOptions, true)
                row.lblBubble.text = optionLetter(index)
                row.lblOption.text = option.value
                row.showResult(
                    isCorrect = option.value.isSameAs(item.correct_answer),
                    isChosen = option.value.isSameAs(item.student_answer)
                )
                row.imgOption.showPicture(option.image)
            }
        }

        private fun ItemQuizAnswerBinding.showResult(isCorrect: Boolean, isChosen: Boolean) {
            lblBubble.isSelected = isCorrect || isChosen
            lblBubble.isActivated = isChosen && !isCorrect
            lblResult.isVisible = isCorrect || isChosen
            lblResult.setText(if (isCorrect) R.string.correct_answer1 else R.string.your_answer)
            lblResult.setTextColor(
                ContextCompat.getColor(context, if (isCorrect) R.color.sc_success else R.color.sc_danger)
            )
        }

        private fun showFiles(item: QuizDetails) {
            val files = item.q_file_path.orEmpty().map { FileItem(it.url, NoticeBoardUi.fileType(it.type)) }
            view.lytFiles.isVisible = files.isNotEmpty()
            view.lytFiles.showPrints(
                files, context.resources.getDimensionPixelSize(R.dimen.eighty_four),
                onOpen = { NoticeBoardUi.openFile(context, files, files[it]) }
            )
        }

        private fun ImageView.showPicture(url: String?) {
            isVisible = !url.isNullOrBlank()
            if (url.isNullOrBlank()) return
            Glide.with(this).load(url)
                .placeholder(R.drawable.sc_nb_soft_r12).error(R.drawable.sc_nb_soft_r12).into(this)
            val picture = FileItem(url, FileType.IMAGE)
            setOnClickListener { NoticeBoardUi.openFile(context, listOf(picture), picture) }
        }

        private fun String?.isSameAs(other: String?) =
            !this.isNullOrBlank() && trim().equals(other?.trim(), ignoreCase = true)
    }
}
