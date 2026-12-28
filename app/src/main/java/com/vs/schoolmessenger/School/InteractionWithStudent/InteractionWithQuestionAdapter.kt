package com.vs.schoolmessenger.School.InteractionWithStudent

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.RecyclerView
import com.google.android.flexbox.FlexboxLayout
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Attachment.showPrints
import com.vs.schoolmessenger.School.InteractionWithStudent.Model.QuestionData
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.databinding.InteractionWithQuestionStaffChatBinding

/** The questions of a class. [onOptions] gets the button that was tapped, to open the menu at it. */
class InteractionWithQuestionAdapter(
    private val onAnswer: (QuestionData) -> Unit,
    private val onOptions: (QuestionData, View) -> Unit
) : RecyclerView.Adapter<InteractionWithQuestionAdapter.QuestionHolder>() {

    private var questions = emptyList<QuestionData>()

    @SuppressLint("NotifyDataSetChanged")
    fun show(questions: List<QuestionData>) {
        this.questions = questions
        notifyDataSetChanged()
    }

    fun positionOf(question: QuestionData) = questions.indexOf(question)

    override fun getItemCount() = questions.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = QuestionHolder(
        InteractionWithQuestionStaffChatBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: QuestionHolder, position: Int) = holder.bind(questions[position])

    inner class QuestionHolder(private val row: InteractionWithQuestionStaffChatBinding) :
        RecyclerView.ViewHolder(row.root) {

        init {
            row.lytQuestion.showAsBubble(ThreadBubble.QUESTION)
            row.btnAnswer.showStartIcon(R.drawable.ic_sc_pencil_line_bold)
        }

        fun bind(item: QuestionData) {
            row.lblInitials.showInitials(item.student_name, item.student_id)
            row.lblStudent.text = item.student_name
            row.lblQuestion.showText(item.question)
            row.lytQuestionFiles.showFiles(item.questionFiles)
            row.lblAskedOn.showText(Constant.formatChatDate(item.created_on.orEmpty()))
            row.btnOptions.setOnClickListener { onOptions(item, row.btnOptions) }
            row.lytQuestion.setOnClickListener { onOptions(item, row.btnOptions) }

            val isAnswered = item.isAnswered
            row.btnAnswer.isVisible = !isAnswered
            row.btnAnswer.setOnClickListener { onAnswer(item) }
            row.lytAnswer.isVisible = isAnswered
            leadLineTo(if (isAnswered) row.lytAnswer else row.btnAnswer)
            showReply(item, isAnswered)
        }

        private fun showReply(item: QuestionData, isAnswered: Boolean) {
            val isPrivate = isAnswered && item.reply_type == Constant.two
            row.lineReply.isDashed = isPrivate
            row.lblReplyType.isVisible = isAnswered && (isPrivate || item.reply_type == Constant.one)
            if (!isAnswered) return
            row.lblReplyType.setText(if (isPrivate) R.string.private_reply else R.string.public_reply)
            row.lblReplyType.showStartIcon(
                if (isPrivate) R.drawable.ic_sc_lock_simple_bold else R.drawable.ic_sc_globe_hemisphere_bold,
                size = R.dimen.fourteen
            )
            row.lytAnswer.showAsBubble(if (isPrivate) ThreadBubble.PRIVATE else ThreadBubble.PUBLIC)
            row.lblAnswer.text = item.answer?.trim()
            row.lytAnswerFiles.showFiles(item.answerFiles)
            row.lblAnsweredOn.showText(Constant.formatChatDate(item.answer_on.orEmpty()))
        }

        private fun leadLineTo(target: View) {
            row.lineReply.updateLayoutParams<ConstraintLayout.LayoutParams> { endToStart = target.id }
            row.spaceReply.updateLayoutParams<ConstraintLayout.LayoutParams> {
                topToTop = target.id
                bottomToBottom = target.id
            }
        }

        private fun FlexboxLayout.showFiles(files: List<FileItem>) {
            isVisible = files.isNotEmpty()
            showPrints(
                files, resources.getDimensionPixelSize(R.dimen.ninety_six),
                onOpen = { NoticeBoardUi.openFile(context, files, files[it]) }
            )
        }

        private fun TextView.showText(value: String?) {
            text = value?.trim()
            isVisible = !value.isNullOrBlank()
        }
    }
}
