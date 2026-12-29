package com.vs.schoolmessenger.Parent.InteractionWithStaff.Adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.InteractionWithStaff.Model.ChatModel.AnswerData
import com.vs.schoolmessenger.Parent.InteractionWithStaff.Model.ChatModel.FilePath
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Assignment.Utils.TpPalette
import com.vs.schoolmessenger.School.InteractionWithStudent.ThreadBubble
import com.vs.schoolmessenger.School.InteractionWithStudent.fileOf
import com.vs.schoolmessenger.School.InteractionWithStudent.isAnswer
import com.vs.schoolmessenger.School.InteractionWithStudent.showAsBubble
import com.vs.schoolmessenger.School.InteractionWithStudent.showFiles
import com.vs.schoolmessenger.School.InteractionWithStudent.showInitials
import com.vs.schoolmessenger.School.InteractionWithStudent.showReplyType
import com.vs.schoolmessenger.School.InteractionWithStudent.showText
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.databinding.InteractionWithStaffChatBinding

/** The own questions with the replies of [staffName]. The public reply to another student quotes that question. */
class InteractionWithStaffChatAdapter(private val staffName: String?, private val subjectName: String?) :
    RecyclerView.Adapter<InteractionWithStaffChatAdapter.ChatHolder>() {

    private var chats = emptyList<AnswerData>()

    @SuppressLint("NotifyDataSetChanged")
    fun show(chats: List<AnswerData>) {
        this.chats = chats
        notifyDataSetChanged()
    }

    override fun getItemCount() = chats.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ChatHolder(
        InteractionWithStaffChatBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: ChatHolder, position: Int) = holder.bind(chats[position])

    inner class ChatHolder(private val row: InteractionWithStaffChatBinding) : RecyclerView.ViewHolder(row.root) {

        init {
            row.lytQuestion.showAsBubble(ThreadBubble.PUBLIC)
            row.lytAnswer.showAsBubble(ThreadBubble.QUESTION)
            row.lblInitials.showInitials(staffName, TpPalette.subject(row.root.context, subjectName))
        }

        fun bind(chat: AnswerData) {
            row.lytQuestion.isVisible = chat.my_question
            row.lytQuote.isVisible = !chat.my_question
            if (chat.my_question) showQuestion(chat) else showQuote(chat)

            val isAnswered = chat.answer.isAnswer
            row.lblInitials.isVisible = isAnswered
            row.lytAnswer.isVisible = isAnswered
            row.lblReplyType.showReplyType(chat.reply_type.takeIf { isAnswered && chat.my_question })
            if (isAnswered) showAnswer(chat)
        }

        private fun showQuestion(chat: AnswerData) {
            row.lblQuestion.showText(chat.question)
            row.lytQuestionFiles.showFiles(chat.quesfilepath.asFiles())
            row.lblAskedOn.showText(Constant.formatChatDate(chat.asked_on.orEmpty()))
        }

        private fun showQuote(chat: AnswerData) {
            row.lblQuoteStudent.text =
                row.root.context.getString(R.string.sc_chat_asked_by, chat.student_name.orEmpty())
            row.lblQuote.showText(chat.question)
            row.lytQuoteFiles.showFiles(chat.quesfilepath.asFiles())
            row.lblQuoteAskedOn.showText(Constant.formatChatDate(chat.asked_on.orEmpty()))
        }

        private fun showAnswer(chat: AnswerData) {
            row.lblAnswer.showText(chat.answer)
            row.lytAnswerFiles.showFiles(chat.ansfilepath.asFiles())
            row.lblAnsweredOn.showText(Constant.formatChatDate(chat.answered_on.orEmpty()))
        }

        private fun List<FilePath>?.asFiles() = orEmpty().mapNotNull { fileOf(it.url, it.type) }
    }
}
