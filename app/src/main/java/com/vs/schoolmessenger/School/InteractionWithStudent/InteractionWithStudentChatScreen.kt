package com.vs.schoolmessenger.School.InteractionWithStudent

import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.core.content.getSystemService
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.InteractionWithStudent.Model.AnswerModelRequest
import com.vs.schoolmessenger.School.InteractionWithStudent.Model.QuestionData
import com.vs.schoolmessenger.School.InteractionWithStudent.Response.AnswerModelResponse
import com.vs.schoolmessenger.School.InteractionWithStudent.Response.QuestionResponse
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.KeyboardUtils
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.databinding.InteractionwithStudentChatscreenBinding

/** The questions of one class. Each gets a public reply, or a private one that only its student reads. */
class InteractionWithStudentChatScreen : BaseActivity<InteractionwithStudentChatscreenBinding>() {

    override fun getViewBinding(): InteractionwithStudentChatscreenBinding =
        InteractionwithStudentChatscreenBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private val openedClass = Constant.QuestionDataSending // set by InteractionWithStudent
    private var answeredQuestion: QuestionData? = null // the question of the open reply field

    private val questionAdapter = InteractionWithQuestionAdapter(::startAnswer, ::showOptions)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        keepContentAboveKeyboard()

        accessToken = SharedPreference.getStaffDetails(this)?.access_token.orEmpty()
        binding.toolbarLayout.lblParentToolBar.text = className(openedClass?.name, openedClass?.section_name)
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = openedClass?.subject_name
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.rcyQuestions.adapter = questionAdapter
        setupReply()

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.getstaffquestions?.observe(this, ::onLoaded)
            it.sendanswer?.observe(this, ::onAnswered)
            it.isblockstudent?.observe(this) { answer ->
                BlockedStudentsSheets.showResult(this, answer, onDone = ::loadQuestions)
            }
        }
        loadQuestions()
    }

    private fun loadQuestions() {
        Constant.showLoading(this)
        appViewModel?.getstaffquestions(
            accessToken,
            openedClass?.is_class_teacher ?: false,
            openedClass?.section_id.orEmpty(),
            openedClass?.subject_id.orEmpty(),
            0, this
        )
    }

    private fun onLoaded(answer: QuestionResponse?) {
        Constant.hideLoading(this)
        val questions = answer?.takeIf { it.status }?.data.orEmpty()
            .sortedBy { interactionTime(it.created_on)?.time ?: 0L }
        val isFirstTime = questionAdapter.itemCount == 0
        questionAdapter.show(questions)
        binding.rcyQuestions.isVisible = questions.isNotEmpty()
        binding.lytEmpty.root.isVisible = false
        when {
            // the newest is the last one; after a reply the page stays where it is
            questions.isNotEmpty() -> if (isFirstTime) binding.rcyQuestions.scrollToPosition(questions.lastIndex)
            answer == null -> showNothing(getString(R.string.something_went_wrong_please_try_again_later), ::loadQuestions)
            else -> showNothing(
                answer.message.takeUnless { answer.status || it.isNullOrBlank() } ?: getString(R.string.sc_iw_no_questions)
            )
        }
    }

    private fun showNothing(message: String, onTryAgain: (() -> Unit)? = null) =
        binding.lytEmpty.showSign(message, icon = R.drawable.ic_sc_chats_circle_duo, onTryAgain = onTryAgain)

    private fun showOptions(question: QuestionData, button: View) {
        val options = listOf(
            (if (question.isAnswered) R.string.update_answer else R.string.answer) to { startAnswer(question) },
            if (question.is_blocked) R.string.unblock to {
                BlockedStudentsSheets.confirmUnblock(this) { changeBlock(question, reason = "") }
            } else R.string.block to {
                BlockedStudentsSheets.askReason(this, question.student_name.orEmpty()) { changeBlock(question, it) }
            }
        )
        ScDropdown.show(button, options.map { getString(it.first) }, selected = -1) { options[it].second() }
    }

    // ---- Reply ----

    private fun setupReply() {
        binding.lblReplyQuestion.showAsBubble(ThreadBubble.QUESTION, corner = R.dimen.fourteen, point = R.dimen.four)
        if (isLargeText) { // no room for them above the keyboard, so they scroll with the text field
            binding.lytReply.removeView(binding.lytReplyButtons)
            binding.lytReplyContent.addView(binding.lytReplyButtons)
            binding.lytReplyButtons.stackOnLargeText()
        }
        binding.edtReply.doAfterTextChanged { showReplyError(false) }
        binding.btnCloseReply.setOnClickListener { closeReply() }
        binding.btnPrivateReply.setOnClickListener { send(Constant.two) }
        binding.btnPublicReply.setOnClickListener { send(Constant.one) }
    }

    private fun startAnswer(question: QuestionData) {
        answeredQuestion = question
        binding.lblReplyTo.text = "${getString(R.string.Replying_To)} ${question.student_name.orEmpty()}"
        binding.lblReplyQuestion.text = question.question?.trim()
        binding.lblReplyQuestion.isVisible = !question.question.isNullOrBlank()
        binding.edtReply.setText(question.answer.takeIf { question.isAnswered })
        binding.edtReply.setSelection(binding.edtReply.length())
        binding.lytReply.isVisible = true
        binding.edtReply.requestFocus()
        getSystemService<InputMethodManager>()?.showSoftInput(binding.edtReply, InputMethodManager.SHOW_IMPLICIT)
        binding.rcyQuestions.post { binding.rcyQuestions.scrollToPosition(questionAdapter.positionOf(question)) }
    }

    private fun closeReply() {
        KeyboardUtils.hideKeyboard(this)
        answeredQuestion = null
        binding.edtReply.text.clear()
        binding.lytReply.isVisible = false
    }

    private fun showReplyError(isShown: Boolean) {
        binding.edtReply.isActivated = isShown
        binding.lblReplyError.isVisible = isShown
    }

    /** [replyType] of the API: 1 is public, 2 is private. */
    private fun send(replyType: String) {
        val question = answeredQuestion ?: return
        val text = binding.edtReply.text.trim().toString()
        if (text.isEmpty()) {
            showReplyError(true)
            return
        }
        KeyboardUtils.hideKeyboard(this)
        Constant.showLoading(this)
        val request = AnswerModelRequest(
            question_id = question.id.orEmpty(),
            answer = text,
            reply_type = replyType,
            is_change_answer = question.isAnswered,
            file_path = emptyList()
        )
        appViewModel?.sendanswer(accessToken, request, this)
    }

    /** The text stays in the field when it could not be sent. */
    private fun onAnswered(answer: AnswerModelResponse?) {
        Constant.hideLoading(this)
        if (answer?.status == true) {
            closeReply()
            loadQuestions()
        } else EventPopups.failed(this, answer?.message) {}
    }

    // ---- Block ----

    private fun changeBlock(question: QuestionData, reason: String) {
        val request = JsonObject().apply {
            addProperty("student_id", question.student_id)
            addProperty("class_id", question.id)
            addProperty("class_name", openedClass?.name)
            addProperty("section_id", openedClass?.section_id)
            addProperty("section_name", openedClass?.section_name)
            addProperty("is_block", !question.is_blocked)
            addProperty("reason", reason)
        }
        Constant.showLoading(this)
        appViewModel?.isblockstudent(accessToken, request, this)
    }
}
