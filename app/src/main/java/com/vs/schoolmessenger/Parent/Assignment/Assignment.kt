package com.vs.schoolmessenger.Parent.Assignment

import android.view.View
import androidx.activity.addCallback
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.Assignment.Model.ParentAssignmentData
import com.vs.schoolmessenger.Parent.Assignment.Model.ParentAssignmentResponse
import com.vs.schoolmessenger.Parent.Assignment.MyAssignmentSubmission.MyAssignmentSubmit
import com.vs.schoolmessenger.Parent.Assignment.MyAssignmentSubmission.Mysubmission
import com.vs.schoolmessenger.Parent.LSRW.toFileItems
import com.vs.schoolmessenger.Parent.Noticeboard.NoticePage
import com.vs.schoolmessenger.Parent.Noticeboard.ParentNoticeDetail
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.QuizExam.showNoMatch
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.GhostRows
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.backToParentDashboard
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.Utils.takeChildOfNotification
import com.vs.schoolmessenger.databinding.ParentReceivedBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The tasks and projects of the chosen child. */
class Assignment : BaseActivity<ParentReceivedBinding>() {

    override fun getViewBinding(): ParentReceivedBinding = ParentReceivedBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var tasks = emptyList<ParentAssignmentData>()
    private var isFirstAnswer = true
    private val taskAdapter = TaskAdapter(::openTask, ::openSubmissions, ::openSubmit)

    override fun setupViews() {
        super.setupViews()
        takeChildOfNotification()
        // a notification opens this page without the menu; the folder of the uploads depends on it
        Constant.SELECTED_MENU_ID = Constant.M_ASSIGNMENT
        showParentHeader(
            binding.toolbarLayout, binding.statusBarBackground,
            Constant.isSelectedMenuName.ifBlank { getString(R.string.Assignment) }
        )
        keepContentAboveKeyboard()
        onBackPressedDispatcher.addCallback(this) { backToParentDashboard() }
        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        setupSearch()
        binding.rvReceived.adapter = taskAdapter
        binding.lytNothing.ghostRows.show(GhostRows.TASKS)

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isAssignmentlist?.observe(this, ::onLoaded)
        }
    }

    /** Also after a task was sent, so the list is always the newest. */
    override fun onResume() {
        super.onResume()
        loadTasks()
    }

    private fun setupSearch() {
        val button = binding.toolbarLayout.imgSearchToolBar
        button.contentDescription = getString(R.string.sc_tk_search)
        button.isVisible = false
        binding.search.openWith(button)
        binding.search.edtSearch.setHint(R.string.sc_tk_search)
        binding.search.edtSearch.doAfterTextChanged { showFound() }
    }

    /** With a list on the page the new one comes without a loader. */
    private fun loadTasks() {
        if (tasks.isEmpty()) {
            showOnly(null)
            Constant.showLoading(this)
        }
        appViewModel?.isAssignmentlist(accessToken, this)
    }

    private fun onLoaded(answer: ParentAssignmentResponse?) {
        Constant.hideLoading(this)
        if (answer == null) {
            if (tasks.isNotEmpty()) return // the list from before stays
            showOnly(binding.lytEmpty.root)
            binding.lytEmpty.showSign(
                getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::loadTasks
            )
            return
        }
        tasks = if (answer.status) answer.data.orEmpty() else emptyList()
        binding.toolbarLayout.imgSearchToolBar.isVisible = tasks.isNotEmpty()
        if (tasks.isEmpty()) {
            binding.lytNothing.lblNothing.text =
                answer.message?.takeUnless { it.isBlank() } ?: getString(R.string.no_data_found)
            showOnly(binding.lytNothing.root)
            return
        }
        showFound()
        if (!isFirstAnswer) return
        isFirstAnswer = false
        addRewardPoints()
        highlightTaskOfNotification()
    }

    /** The tasks that fit the search. */
    private fun showFound() {
        if (tasks.isEmpty()) return
        val query = binding.search.edtSearch.text.trim()
        val found = tasks.filter { task ->
            listOf(
                task.title, task.description, task.subject, task.category,
                taskDay(task.created_date), taskDay(task.end_date)
            ).any { it.orEmpty().contains(query, ignoreCase = true) }
        }
        taskAdapter.show(found)
        showOnly(if (found.isEmpty()) binding.lytEmpty.root else binding.rvReceived)
        if (found.isEmpty()) binding.lytEmpty.showNoMatch(getString(R.string.sc_tk_not_found))
    }

    private fun showOnly(part: View?) {
        listOf(binding.rvReceived, binding.lytNothing.root, binding.lytEmpty.root).forEach { it.isVisible = it === part }
    }

    // region Opening a task

    private fun openTask(task: ParentAssignmentData) {
        markAsRead(task)
        ParentNoticeDetail.open(
            this, NoticePage(
                task.title, task.description, listOfNotNull(task.created_date, task.created_time).joinToString(" "),
                task.sent_by, task.file_path.toFileItems()
            )
        )
    }

    private fun openSubmissions(task: ParentAssignmentData) {
        markAsRead(task)
        Mysubmission.open(this, task)
    }

    private fun openSubmit(task: ParentAssignmentData) {
        markAsRead(task)
        MyAssignmentSubmit.open(this, task)
    }

    private fun markAsRead(task: ParentAssignmentData) {
        if (!task.is_unread) return
        task.is_unread = false
        taskAdapter.refresh(task)
        val request = JsonObject().apply {
            addProperty(APIKeyNames.type, READ_TYPE)
            addProperty(APIKeyNames.detail_id, task.id)
        }
        appViewModel?.isUpdateStatusCommunication(accessToken, request, this)
    }

    // endregion

    private fun addRewardPoints() {
        val request = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@Assignment))
            addProperty(APIKeyNames.activity, Constant.add_points_view_assignmnents)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_parent)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints(accessToken, request, this)
    }

    /** The task a notification is about gets a colour for a moment. */
    private fun highlightTaskOfNotification() {
        val id = intent.getStringExtra(Constant.header_id) ?: return
        val index = tasks.indexOfFirst { it.header_id == id }
        if (index < 0) return
        binding.rvReceived.scrollToPosition(index)
        taskAdapter.highlight(tasks[index])
        lifecycleScope.launch {
            delay(Constant.TIME_OUT)
            taskAdapter.highlight(null)
        }
    }

    private companion object {
        const val READ_TYPE = "ASSIGNMENT" // the name the API has for a task
    }
}
