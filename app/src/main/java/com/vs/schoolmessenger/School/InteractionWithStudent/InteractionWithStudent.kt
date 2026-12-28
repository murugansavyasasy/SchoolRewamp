package com.vs.schoolmessenger.School.InteractionWithStudent

import android.content.Intent
import android.widget.RelativeLayout
import androidx.activity.addCallback
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.ConcatAdapter
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Dashboard.School.SchoolDashboard
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.InteractionWithStudent.Model.BlockedStudent
import com.vs.schoolmessenger.School.InteractionWithStudent.Model.QuestionDataSending
import com.vs.schoolmessenger.School.InteractionWithStudent.Model.StudentChatData
import com.vs.schoolmessenger.School.InteractionWithStudent.Response.BlockedStudentsResponse
import com.vs.schoolmessenger.School.InteractionWithStudent.Response.InteractionWithStudentResponse
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.databinding.IntrectionWithStudentBinding

/** The classes of a staff member, each with the last question of its students. */
class InteractionWithStudent : BaseActivity<IntrectionWithStudentBinding>() {

    override fun getViewBinding(): IntrectionWithStudentBinding = IntrectionWithStudentBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var classes = emptyList<StudentChatData>()

    private val classAdapter = InteractionWithStudentAdapter(::open)
    private val aboutAdapter = InteractionAboutAdapter()

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        keepContentAboveKeyboard()
        if (intent.getBooleanExtra(Constant.fromNotification, false)) openedFromNotification()

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        setupHeader(staff?.school_name)
        binding.lytSearch.edtSearch.setHint(R.string.sc_iw_search)
        binding.lytSearch.edtSearch.doAfterTextChanged { if (classes.isNotEmpty()) showClasses() }
        binding.rcyClasses.adapter = ConcatAdapter(classAdapter, aboutAdapter)

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.getstudentdetailsforchat?.observe(this, ::onLoaded)
            it.isblockstudentlist?.observe(this, ::onBlockedStudents)
            it.isblockstudent?.observe(this) { answer -> BlockedStudentsSheets.showResult(this, answer) }
        }
    }

    /** The school of the notification becomes the chosen school. */
    private fun openedFromNotification() {
        Constant.isParentChoose = false
        val schoolId = intent.getStringExtra(Constant.institute_id)
        SharedPreference.getUserDetails(this)?.staff_details?.find { it.school_id == schoolId }
            ?.let { SharedPreference.putStaffDetails(this, it) }
        intent.getStringExtra(Constant.menu_name)?.let { Constant.isSelectedMenuName = it }
    }

    private fun setupHeader(schoolName: String?) {
        val header = binding.toolbarLayout
        header.lblParentToolBar.text = Constant.isSelectedMenuName
        header.lblSchoolName.isVisible = true
        header.lblSchoolName.text = schoolName
        header.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        onBackPressedDispatcher.addCallback(this) { backToDashboard() }

        header.imgSearchToolBar.contentDescription = getString(R.string.sc_iw_search)
        binding.lytSearch.openWith(header.imgSearchToolBar)

        header.blocktoolbar.isVisible = true
        header.blocktoolbar.setImageResource(R.drawable.ic_sc_user_prohibit)
        header.blocktoolbar.setBackgroundResource(R.drawable.sc_msg_round_ghost)
        val inside = resources.getDimensionPixelSize(R.dimen.twele)
        header.blocktoolbar.setPadding(inside, inside, inside, inside)
        header.blocktoolbar.contentDescription = getString(R.string.sc_iw_blocked_students)
        header.blocktoolbar.setOnClickListener { loadBlockedStudents() }
        header.lytTitleAndName.updateLayoutParams<RelativeLayout.LayoutParams> {
            addRule(RelativeLayout.START_OF, header.blocktoolbar.id)
        }
        showSearchButton(false)
    }

    /** The button of the blocked students stands before the search button, or in its place. */
    private fun showSearchButton(isShown: Boolean) {
        binding.toolbarLayout.imgSearchToolBar.isVisible = isShown
        binding.toolbarLayout.blocktoolbar.updateLayoutParams<RelativeLayout.LayoutParams> {
            width = resources.getDimensionPixelSize(R.dimen.fourty_eight)
            height = width
            marginEnd = resources.getDimensionPixelSize(if (isShown) R.dimen.fourty_four else R.dimen.four)
        }
    }

    override fun onResume() {
        super.onResume()
        loadClasses() // also after a conversation, for its last message
    }

    private fun loadClasses() {
        if (classes.isEmpty()) Constant.showLoading(this)
        appViewModel?.getstudentdetailsforchat(accessToken, this)
    }

    private fun onLoaded(answer: InteractionWithStudentResponse?) {
        Constant.hideLoading(this)
        classes = answer?.takeIf { it.status }?.data.orEmpty()
        showSearchButton(classes.isNotEmpty())
        when {
            classes.isNotEmpty() -> showClasses()
            answer == null -> showNothing(getString(R.string.something_went_wrong_please_try_again_later), ::loadClasses)
            else -> showNothing(
                answer.message.takeUnless { answer.status || it.isNullOrBlank() } ?: getString(R.string.no_data_found)
            )
        }
        if (answer != null) addRewardPoints()
    }

    private fun showNothing(message: String, onTryAgain: (() -> Unit)? = null) {
        binding.lytSearch.root.isVisible = false
        binding.rcyClasses.isVisible = false
        binding.lytEmpty.showSign(message, icon = R.drawable.ic_sc_chats_circle_duo, onTryAgain = onTryAgain)
    }

    /** The classes that fit every word of the search. */
    private fun showClasses() {
        val search = binding.lytSearch.edtSearch.text.trim().toString()
        val words = search.split(Regex("\\s+"))
        val found = classes.filter { item ->
            val texts = with(item) { listOf(subject_name, name, section_name, last_msg) }
            words.all { word -> texts.any { it.orEmpty().contains(word, ignoreCase = true) } }
        }
        classAdapter.show(found)
        aboutAdapter.isShown = search.isEmpty()
        binding.rcyClasses.isVisible = found.isNotEmpty()
        binding.lytEmpty.root.isVisible = false
        if (found.isEmpty()) {
            binding.lytEmpty.showSign(getString(R.string.sc_iw_no_match, search), getString(R.string.sc_iw_no_match_help))
        }
    }

    private fun addRewardPoints() {
        val points = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@InteractionWithStudent))
            addProperty(APIKeyNames.activity, Constant.add_points_interaction_with_student)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_staff)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints("", points, this)
    }

    private fun open(item: StudentChatData) {
        if (item.unread_count > 0) markAsRead(item)
        Constant.QuestionDataSending = QuestionDataSending(
            id = item.id.orEmpty(),
            name = item.name.orEmpty(),
            section_id = item.section_id.orEmpty(),
            section_name = item.section_name.orEmpty(),
            subject_id = item.subject_id.orEmpty(),
            subject_name = item.subject_name.orEmpty(),
            is_class_teacher = item.is_class_teacher
        )
        startActivity(Intent(this, InteractionWithStudentChatScreen::class.java))
    }

    private fun markAsRead(item: StudentChatData) {
        val read = JsonObject().apply {
            addProperty(APIKeyNames.type, READ_TYPE)
            addProperty(APIKeyNames.detail_id, item.section_id)
        }
        appViewModel?.isUpdateStatusCommunication(accessToken, read, this)
    }

    // ---- Blocked students ----

    private fun loadBlockedStudents() {
        Constant.showLoading(this)
        appViewModel?.isblockstudentlist(accessToken, this)
    }

    private fun onBlockedStudents(answer: BlockedStudentsResponse?) {
        Constant.hideLoading(this)
        BlockedStudentsSheets.list(this, answer, ::unblock)
    }

    private fun unblock(student: BlockedStudent) {
        val request = JsonObject().apply {
            addProperty("student_id", student.id)
            addProperty("class_id", student.class_id)
            addProperty("class_name", student.class_name)
            addProperty("section_id", student.section_id)
            addProperty("section_name", student.section_name)
            addProperty("is_block", false)
            addProperty("reason", "")
        }
        Constant.showLoading(this)
        appViewModel?.isblockstudent(accessToken, request, this)
    }

    private fun backToDashboard() {
        startActivity(
            Intent(this, SchoolDashboard::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        finish()
    }

    private companion object {
        const val READ_TYPE = "STAFFCHAT"
    }
}
