package com.vs.schoolmessenger.Parent.Assignment.MyAssignmentSubmission

import android.content.Context
import android.content.Intent
import android.view.View
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.Assignment.Assignment
import com.vs.schoolmessenger.Parent.Assignment.Model.MySubmissionDeleteResponse
import com.vs.schoolmessenger.Parent.Assignment.Model.ParentAssignmentData
import com.vs.schoolmessenger.Parent.Assignment.MySubmissionModel.MySubmittedAssignmentsResponse
import com.vs.schoolmessenger.Parent.Assignment.MySubmissionModel.SubmittedAssignment
import com.vs.schoolmessenger.Parent.LSRW.openSkillFile
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.GhostRows
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.ParentReceivedBinding

/** What the child sent for one task. It can be changed or deleted here. */
class Mysubmission : BaseActivity<ParentReceivedBinding>() {

    override fun getViewBinding(): ParentReceivedBinding = ParentReceivedBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private val submissionAdapter by lazy {
        SubmissionAdapter(
            intent.getStringExtra(Constant.title_), intent.getStringExtra(Constant.subject),
            onOpenFile = ::openFile, onEdit = { MyAssignmentSubmit.edit(this, it) }, onDelete = ::askToDelete
        )
    }

    override fun setupViews() {
        super.setupViews()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, getString(R.string.my_submission))
        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        binding.rvReceived.adapter = submissionAdapter
        binding.lytNothing.ghostRows.show(GhostRows.TASKS)

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.getassignmentmysubmission?.observe(this, ::onLoaded)
            it.ismysubmissiondelete?.observe(this, ::onDeleted)
        }
    }

    override fun onResume() {
        super.onResume()
        loadSubmissions()
    }

    private fun loadSubmissions() {
        if (!binding.rvReceived.isVisible) {
            showOnly(null)
            Constant.showLoading(this)
        }
        // header_id of the task in the list
        appViewModel?.isGetAssignmentSubList(accessToken, intent.getStringExtra(Constant.assignment_id).orEmpty(), this)
    }

    private fun onLoaded(answer: MySubmittedAssignmentsResponse?) {
        Constant.hideLoading(this)
        if (answer == null) {
            if (binding.rvReceived.isVisible) return // the list from before stays
            showOnly(binding.lytEmpty.root)
            binding.lytEmpty.showSign(
                getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::loadSubmissions
            )
            return
        }
        val submissions = if (answer.status) answer.data.orEmpty() else emptyList()
        submissionAdapter.show(submissions)
        binding.lytNothing.lblNothing.text =
            answer.message?.takeUnless { it.isBlank() } ?: getString(R.string.no_data_found)
        showOnly(if (submissions.isEmpty()) binding.lytNothing.root else binding.rvReceived)
    }

    private fun showOnly(part: View?) {
        listOf(binding.rvReceived, binding.lytNothing.root, binding.lytEmpty.root).forEach { it.isVisible = it === part }
    }

    private fun openFile(submission: SubmittedAssignment, files: List<FileItem>, index: Int) =
        openSkillFile(files, index, submission.submitted_on?.let(Constant::removeSeconds))

    private fun askToDelete(submission: SubmittedAssignment) = EventPopups.confirm(
        this, R.string.are_you_sure_you_want_to_delete_this_assignment, R.drawable.ic_sc_trash
    ) {
        Constant.showLoading(this)
        val request = JsonObject().apply { addProperty(APIKeyNames.id, submission.id) }
        appViewModel?.ismysubmissiondelete(accessToken, request, this)
    }

    private fun onDeleted(answer: MySubmissionDeleteResponse?) {
        Constant.hideLoading(this)
        if (answer?.status != true) {
            EventPopups.failed(this, answer?.message) {}
            return
        }
        startActivity(Intent(this, Assignment::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        finish()
    }

    companion object {
        fun open(context: Context, task: ParentAssignmentData) = context.startActivity(
            Intent(context, Mysubmission::class.java)
                .putExtra(Constant.assignment_id, task.header_id)
                .putExtra(Constant.title_, task.title)
                .putExtra(Constant.subject, task.subject)
        )
    }
}
