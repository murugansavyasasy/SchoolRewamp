package com.vs.schoolmessenger.Parent.InteractionWithStaff

import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.InteractionWithStaff.Adapter.InteractionWithStaffChatAdapter
import com.vs.schoolmessenger.Parent.InteractionWithStaff.Model.ChatModel.AnswerData
import com.vs.schoolmessenger.Parent.InteractionWithStaff.Model.ChatModel.AnswerResponse
import com.vs.schoolmessenger.Parent.InteractionWithStaff.Model.QuestionModel.QuestionModelResponse
import com.vs.schoolmessenger.Parent.InteractionWithStaff.Model.QuestionModel.Request.QuestionModelRequest
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.InteractionWithStudent.interactionTime
import com.vs.schoolmessenger.School.InteractionWithStudent.isAnswer
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.StaffchatScreenBinding

/** The questions to one teacher, with the replies. */
class InteractionwithStaffChatScreen : BaseActivity<StaffchatScreenBinding>() {

    override fun getViewBinding(): StaffchatScreenBinding = StaffchatScreenBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private val staff = Constant.StaffDataSending // set by InteractionWithStaff

    private val chatAdapter = InteractionWithStaffChatAdapter(staff?.name, staff?.subject_name)

    override fun setupViews() {
        super.setupViews()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, staff?.name.orEmpty())
        binding.toolbarLayout.lblSchoolName.text = staff?.subject_name
        binding.toolbarLayout.lblSchoolName.isVisible = !staff?.subject_name.isNullOrBlank()
        keepContentAboveKeyboard { isOpen -> if (isOpen) scrollToNewest() }
        binding.rcyChats.adapter = chatAdapter
        setupQuestion()

        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.getstaffanswers?.observe(this, ::onLoaded)
            it.sendquestion?.observe(this, ::onSent)
        }
        loadChats()
    }

    private fun loadChats() {
        Constant.showLoading(this)
        appViewModel?.getstaffanswers(
            accessToken,
            staff?.id.orEmpty(),
            staff?.subject_id.orEmpty(),
            0,
            staff?.is_class_teacher ?: false,
            this
        )
    }

    private fun onLoaded(answer: AnswerResponse?) {
        Constant.hideLoading(this)
        val chats = answer?.takeIf { it.status }?.data.orEmpty()
            .filter { it.my_question || it.answer.isAnswer } // the open questions of others are not for this parent
            .sortedWith(compareBy<AnswerData> { interactionTime(it.asked_on)?.time ?: 0L }
                .thenBy { it.question_id?.toLongOrNull() ?: 0L })
        chatAdapter.show(chats)
        binding.rcyChats.isVisible = chats.isNotEmpty()
        binding.lytEmpty.root.isVisible = false
        when {
            chats.isNotEmpty() -> scrollToNewest()
            answer == null -> showNothing(getString(R.string.Something_went_wrong_Please_try_again), ::loadChats)
            else -> showNothing(
                answer.message.takeUnless { answer.status || it.isNullOrBlank() } ?: getString(R.string.no_messages_yet)
            )
        }
        if (answer != null) addRewardPoints()
    }

    private fun showNothing(message: String, onTryAgain: (() -> Unit)? = null) =
        binding.lytEmpty.showSign(message, icon = R.drawable.ic_sc_chats_circle_duo, onTryAgain = onTryAgain)

    private fun scrollToNewest() {
        binding.rcyChats.post {
            if (chatAdapter.itemCount > 0) binding.rcyChats.scrollToPosition(chatAdapter.itemCount - 1)
        }
    }

    private fun addRewardPoints() {
        val points = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@InteractionwithStaffChatScreen))
            addProperty(APIKeyNames.activity, Constant.add_points_view_chat_messages)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_parent)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints("", points, this)
    }

    // ---- Question ----

    /** A teacher can block a student: then the reason stands in place of the message field. */
    private fun setupQuestion() {
        val isBlocked = staff?.is_blocked ?: false
        binding.lytMessage.isVisible = !isBlocked
        binding.lytBlocked.isVisible = isBlocked
        binding.lblBlockReason.isVisible = !staff?.reason.isNullOrBlank()
        binding.lblBlockReason.text = "${getString(R.string.reason)} : ${staff?.reason.orEmpty()}"
        binding.edtMessage.doAfterTextChanged {
            showMessageError(false)
            scrollToNewest()
        }
        binding.btnSend.setOnClickListener { send() }
    }

    private fun showMessageError(isShown: Boolean) {
        binding.edtMessage.isActivated = isShown
        binding.lblMessageError.isVisible = isShown
    }

    private fun send() {
        val question = binding.edtMessage.text.trim().toString()
        if (question.isEmpty()) {
            showMessageError(true)
            return
        }
        Constant.showLoading(this)
        val request = QuestionModelRequest(
            staff_id = staff?.id.orEmpty(),
            subject_id = staff?.subject_id.orEmpty(),
            question = question,
            is_class_teacher = staff?.is_class_teacher ?: false,
            file_path = emptyList()
        )
        appViewModel?.sendquestion(accessToken, request, this)
    }

    /** The text stays in the field when it could not be sent. */
    private fun onSent(answer: QuestionModelResponse?) {
        Constant.hideLoading(this)
        if (answer?.status == true) {
            binding.edtMessage.text.clear()
            loadChats()
        } else EventPopups.failed(this, answer?.message) {}
    }
}
