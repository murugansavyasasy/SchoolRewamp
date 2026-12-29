package com.vs.schoolmessenger.Parent.InteractionWithStaff

import android.content.Intent
import androidx.activity.addCallback
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Dashboard.Parent.ParentDashboard
import com.vs.schoolmessenger.Parent.InteractionWithStaff.Adapter.InteractionWithStaffAdapter
import com.vs.schoolmessenger.Parent.InteractionWithStaff.Model.InteractionWithStaffResponse
import com.vs.schoolmessenger.Parent.InteractionWithStaff.Model.Staff
import com.vs.schoolmessenger.Parent.InteractionWithStaff.Model.StaffDataSending
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.InteractionWithStudent.timeAgo
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.IntectionWithStaffBinding

/** The teachers a parent can chat with, each with the last message. */
class InteractionWithStaff : BaseActivity<IntectionWithStaffBinding>() {

    override fun getViewBinding(): IntectionWithStaffBinding = IntectionWithStaffBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var staffs = emptyList<Staff>()

    private val staffAdapter = InteractionWithStaffAdapter(::open)

    override fun setupViews() {
        super.setupViews()
        if (intent.getBooleanExtra(Constant.fromNotification, false)) openedFromNotification()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, Constant.isSelectedMenuName)
        keepContentAboveKeyboard()
        onBackPressedDispatcher.addCallback(this) { backToDashboard() }
        setupSearch()
        binding.rcyStaffs.adapter = staffAdapter

        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.getdetailsforchat?.observe(this, ::onLoaded)
        }
    }

    /** The child of the notification becomes the chosen child. */
    private fun openedFromNotification() {
        Constant.isParentChoose = true
        val childId = intent.getStringExtra(Constant.receiverid)
        SharedPreference.getUserDetails(this)?.child_details?.find { it.child_id == childId }
            ?.let { SharedPreference.putChildDetails(this, it) }
        intent.getStringExtra(Constant.menu_name)?.let { Constant.isSelectedMenuName = it }
    }

    private fun setupSearch() {
        val button = binding.toolbarLayout.imgSearchToolBar
        button.contentDescription = getString(R.string.sc_chat_search)
        binding.search.openWith(button)
        binding.search.edtSearch.setHint(R.string.sc_chat_search)
        binding.search.edtSearch.doAfterTextChanged { if (staffs.isNotEmpty()) showStaffs() }
    }

    override fun onResume() {
        super.onResume()
        loadStaffs() // also after a conversation, for its last message
    }

    private fun loadStaffs() {
        if (staffs.isEmpty()) Constant.showLoading(this)
        appViewModel?.getdetailsforchat(accessToken, this)
    }

    private fun onLoaded(answer: InteractionWithStaffResponse?) {
        Constant.hideLoading(this)
        staffs = answer?.takeIf { it.status }?.data.orEmpty()
        binding.toolbarLayout.imgSearchToolBar.isVisible = staffs.isNotEmpty()
        when {
            staffs.isNotEmpty() -> showStaffs()
            answer == null -> showNothing(getString(R.string.Something_went_wrong_Please_try_again), ::loadStaffs)
            else -> showNothing(
                answer.message.takeUnless { answer.status || it.isNullOrBlank() }
                    ?: getString(R.string.no_staff_data_available)
            )
        }
    }

    private fun showNothing(message: String, onTryAgain: (() -> Unit)? = null) {
        binding.search.root.isVisible = false
        binding.rcyStaffs.isVisible = false
        binding.lytEmpty.showSign(message, icon = R.drawable.ic_sc_chats_circle_duo, onTryAgain = onTryAgain)
    }

    /** The teachers that fit every word of the search. */
    private fun showStaffs() {
        val words = binding.search.edtSearch.text.trim().split(Regex("\\s+"))
        val found = staffs.filter { staff ->
            val texts = listOf(staff.name, staff.subject_name, staff.last_msg, timeAgo(this, staff.last_msg_time))
            words.all { word -> texts.any { it.orEmpty().contains(word, ignoreCase = true) } }
        }
        staffAdapter.show(found)
        binding.rcyStaffs.isVisible = found.isNotEmpty()
        binding.lytEmpty.root.isVisible = false
        if (found.isEmpty()) {
            binding.lytEmpty.showSign(getString(R.string.sc_chat_not_found), getString(R.string.sc_chat_not_found_help))
        }
    }

    /** A teacher who is not assigned can not be asked, so that conversation stays closed. */
    private fun open(staff: Staff) {
        if (staff.hasUnread) markAsRead(staff)
        if (!staff.is_assigned) return
        Constant.StaffDataSending = StaffDataSending(
            id = staff.id.orEmpty(),
            name = staff.name.orEmpty(),
            subject_id = staff.subject_id.orEmpty(),
            subject_name = staff.subject_name.orEmpty(),
            is_assigned = staff.is_assigned,
            is_class_teacher = staff.is_class_teacher,
            is_blocked = staff.is_blocked,
            blocked_on = staff.blocked_on.orEmpty(),
            reason = staff.reason.orEmpty(),
            unread_count = staff.unread_count.orEmpty()
        )
        startActivity(Intent(this, InteractionwithStaffChatScreen::class.java))
    }

    private fun markAsRead(staff: Staff) {
        val read = JsonObject().apply {
            addProperty(APIKeyNames.type, READ_TYPE)
            addProperty(APIKeyNames.detail_id, staff.id)
        }
        appViewModel?.isUpdateStatusCommunication(accessToken, read, this)
    }

    private fun backToDashboard() {
        startActivity(
            Intent(this, ParentDashboard::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        finish()
    }

    private companion object {
        const val READ_TYPE = "STUDENTCHAT"
    }
}
