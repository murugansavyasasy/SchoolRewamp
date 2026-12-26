package com.vs.schoolmessenger.School.QuizExam.Adapter.AddQuestion

import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Attachment.showPrints
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.School.QuizExam.AddQuestionListener
import com.vs.schoolmessenger.School.QuizExam.Model.QuizQuestionsReport.GetQuizQuestionReportData
import com.vs.schoolmessenger.School.QuizExam.QuizQuestionPart
import com.vs.schoolmessenger.School.QuizExam.correctOption
import com.vs.schoolmessenger.School.QuizExam.files
import com.vs.schoolmessenger.School.QuizExam.images
import com.vs.schoolmessenger.School.QuizExam.missing
import com.vs.schoolmessenger.School.QuizExam.optionLetter
import com.vs.schoolmessenger.School.QuizExam.options
import com.vs.schoolmessenger.School.QuizExam.setImage
import com.vs.schoolmessenger.School.QuizExam.setOption
import com.vs.schoolmessenger.School.QuizExam.show
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.databinding.AddQuestionItemBinding
import com.vs.schoolmessenger.databinding.ItemQuizAddQuestionBinding
import com.vs.schoolmessenger.databinding.ItemQuizOptionBinding

/** The questions of a quiz, and under them the link for another one while there are fewer than [limit]. */
class AddQuestionAdapter(
    private val limit: Int, private val canImport: Boolean, private val listener: AddQuestionListener
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val shown = mutableListOf<GetQuizQuestionReportData>()
    private val checked = mutableSetOf<GetQuizQuestionReportData>() // these say what is still missing

    val questions: List<GetQuizQuestionReportData> get() = shown

    fun add(questions: List<GetQuizQuestionReportData>) {
        val first = shown.size
        shown += questions
        notifyItemRangeInserted(first, questions.size)
        notifyItemRangeChanged(0, itemCount)
    }

    fun remove(question: GetQuizQuestionReportData) {
        val position = shown.indexOf(question)
        if (position < 0) return
        shown.removeAt(position)
        checked -= question
        notifyItemRemoved(position)
        notifyItemRangeChanged(0, itemCount) // the numbers, and what is under the last question
    }

    fun refresh(question: GetQuizQuestionReportData) = notifyItemChanged(shown.indexOf(question))

    /** Shows what is missing. Returns the first question that is not complete, or null. */
    fun findIncomplete(): Int? {
        checked += shown
        notifyItemRangeChanged(0, shown.size)
        return shown.indexOfFirst { it.missing().isNotEmpty() }.takeIf { it >= 0 }
    }

    override fun getItemCount() = shown.size + 1

    override fun getItemViewType(position: Int) = if (position < shown.size) QUESTION else UNDER

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == QUESTION) QuestionHolder(AddQuestionItemBinding.inflate(inflater, parent, false))
        else UnderHolder(ItemQuizAddQuestionBinding.inflate(inflater, parent, false))
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (holder) {
            is QuestionHolder -> holder.bind(shown[position], position)
            is UnderHolder -> holder.bind()
        }
    }

    private inner class UnderHolder(private val view: ItemQuizAddQuestionBinding) : RecyclerView.ViewHolder(view.root) {

        init {
            view.btnAddQuestion.setOnClickListener { listener.onAddQuestion() }
        }

        fun bind() {
            val isEmpty = shown.isEmpty()
            val hasRoom = shown.size < limit
            view.viewLine.isVisible = !isEmpty && hasRoom
            view.btnAddQuestion.isVisible = hasRoom
            view.btnAddQuestion.updateLayoutParams<LinearLayout.LayoutParams> {
                gravity = if (isEmpty) Gravity.CENTER_HORIZONTAL else Gravity.START
            }
            view.lytEmpty.root.isVisible = isEmpty
            if (isEmpty) showEmpty()
        }

        private fun showEmpty() {
            val context = view.root.context
            val holds = context.resources.getQuantityString(R.plurals.sc_qz_empty_holds, limit, limit)
            view.lytEmpty.show(
                context.getString(R.string.no_question_have_been_added_yet),
                if (canImport) "$holds ${context.getString(R.string.sc_qz_empty_import)}" else holds
            )
        }
    }

    private inner class QuestionHolder(private val view: AddQuestionItemBinding) : RecyclerView.ViewHolder(view.root) {

        private val context = view.root.context
        private val options = listOf(view.optionA, view.optionB, view.optionC, view.optionD)
        private var question: GetQuizQuestionReportData? = null // null while the fields are filled by bind

        init {
            view.lytAnswerMark.stackOnLargeText()
            view.lytOptionsLabel.stackOnLargeText()
            view.btnAddFiles.showStartIcon(R.drawable.ic_sc_paperclip_bold)
            view.edtChapter.onTyped { chapter = it }
            view.edtQuestion.onTyped { question = it }
            view.edtMark.onTyped { mark = it.toIntOrNull() ?: 0 }
            options.forEachIndexed { index, option ->
                option.lblBubble.text = optionLetter(index)
                option.btnBubble.contentDescription = context.getString(R.string.sc_qz_pick_answer, optionLetter(index))
                option.edtOption.setHint(OPTION_HINTS[index])
                option.edtOption.onTyped { setOption(index, it) }
                option.btnBubble.setOnClickListener { choose(index) }
            }
            view.lblAnswer.setOnClickListener {
                ScDropdown.show(it, OPTION_NAMES.map(context::getString), question?.correctOption ?: -1, ::choose)
            }
            view.btnAddFiles.setOnClickListener { question?.let(listener::onAddFiles) }
            view.btnRemove.setOnClickListener { question?.let(listener::onRemove) }
        }

        private fun EditText.onTyped(write: GetQuizQuestionReportData.(String) -> Unit) = doAfterTextChanged { text ->
            question?.let {
                it.write(text.toString())
                showMissing(it)
            }
        }

        private fun choose(option: Int) {
            val question = question ?: return
            question.correctOption = option
            showAnswer(question)
            showMissing(question)
        }

        fun bind(item: GetQuizQuestionReportData, position: Int) {
            question = null
            view.viewLine.isVisible = position > 0
            view.lblNumber.text = context.getString(R.string.sc_qz_question_n, position + 1)
            view.btnRemove.contentDescription = context.getString(R.string.sc_qz_remove_question, position + 1)
            view.edtChapter.write(item.chapter)
            view.edtQuestion.write(item.question)
            view.edtMark.write(if (item.mark == 0) "" else item.mark.toString())
            options.forEachIndexed { index, option ->
                option.edtOption.write(item.options[index])
                option.showImage(item, index)
            }
            showFiles(item)
            showAnswer(item)
            showMissing(item)
            question = item
        }

        /** The cursor stays where it is when nothing changed. */
        private fun EditText.write(value: String?) {
            if (text.toString() != value.orEmpty()) setText(value)
        }

        private fun showFiles(question: GetQuizQuestionReportData) {
            val files = question.files.map { FileItem(it.url, NoticeBoardUi.fileType(it.type)) }
            view.lytFiles.isVisible = files.isNotEmpty()
            view.lytFiles.showPrints(
                files, context.resources.getDimensionPixelSize(R.dimen.eighty_four),
                onOpen = { NoticeBoardUi.openFile(context, files, files[it]) },
                onRemove = {
                    question.files.removeAt(it)
                    showFiles(question)
                }
            )
        }

        private fun ItemQuizOptionBinding.showImage(question: GetQuizQuestionReportData, option: Int) {
            val path = question.images[option]
            val hasImage = path.isNotBlank()
            btnImage.setText(if (hasImage) R.string.remove_image else R.string.add_image)
            btnImage.showStartIcon(if (hasImage) R.drawable.ic_sc_trash else R.drawable.ic_sc_file_picture)
            btnImage.setOnClickListener {
                if (hasImage) {
                    question.setImage(option, "")
                    showImage(question, option)
                } else {
                    listener.onAddImage(question, option)
                }
            }
            imgOption.isVisible = hasImage
            if (!hasImage) {
                Glide.with(imgOption).clear(imgOption)
                return
            }
            Glide.with(imgOption).load(NoticeBoardUi.glideModel(path))
                .placeholder(R.drawable.sc_nb_soft_r12).error(R.drawable.sc_nb_soft_r12).into(imgOption)
            val picture = FileItem(path, FileType.IMAGE)
            imgOption.setOnClickListener { NoticeBoardUi.openFile(context, listOf(picture), picture) }
        }

        /** The filled bubble and the answer field always say the same. */
        private fun showAnswer(question: GetQuizQuestionReportData) {
            val correct = question.correctOption
            options.forEachIndexed { index, option ->
                option.lblBubble.isSelected = index == correct
                option.btnBubble.isSelected = index == correct
                option.edtOption.isSelected = index == correct
            }
            view.lblAnswer.setText(correct?.let(OPTION_NAMES::get) ?: R.string.sc_qz_select_option)
            view.lblAnswer.setTextColor(
                ContextCompat.getColor(context, if (correct == null) R.color.sc_ink_muted else R.color.sc_ink)
            )
        }

        private fun showMissing(question: GetQuizQuestionReportData) {
            val missing = if (question in checked) question.missing() else emptySet()
            show(QuizQuestionPart.CHAPTER in missing, view.edtChapter, view.lblChapterError)
            show(QuizQuestionPart.QUESTION in missing, view.edtQuestion, view.lblQuestionError)
            show(QuizQuestionPart.ANSWER in missing, view.lblAnswer, view.lblAnswerError)
            show(QuizQuestionPart.MARK in missing, view.edtMark, view.lblMarkError)
            val isOptionMissing = QuizQuestionPart.OPTIONS in missing
            view.lblOptionsError.isVisible = isOptionMissing
            options.forEachIndexed { index, option ->
                option.edtOption.isActivated = isOptionMissing && question.options[index].isBlank()
            }
        }

        private fun show(isMissing: Boolean, field: TextView, error: TextView) {
            field.isActivated = isMissing
            error.isVisible = isMissing
        }
    }

    private companion object {
        const val QUESTION = 0
        const val UNDER = 1
        val OPTION_NAMES = listOf(R.string.option_a, R.string.option_b, R.string.option_c, R.string.option_d)
        val OPTION_HINTS = listOf(
            R.string.enter_option_a, R.string.enter_option_b, R.string.enter_option_c, R.string.enter_option_d
        )
    }
}
