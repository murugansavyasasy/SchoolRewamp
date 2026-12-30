package com.vs.schoolmessenger.Parent.Assignment.MyAssignmentSubmission

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModelProvider
import com.google.gson.Gson
import com.vs.schoolmessenger.Parent.Assignment.Assignment
import com.vs.schoolmessenger.Parent.Assignment.Model.ParentAssignmentData
import com.vs.schoolmessenger.Parent.Assignment.MySubmissionModel.SubmittedAssignment
import com.vs.schoolmessenger.Parent.LSRW.toFileItems
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.ApiCallRequest
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Utils.AwsUploadedFiles
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FilesAnswerForm
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.AssignmentSubmitBinding

/** The answer of the child to a task: a new one, or a change of the one that was sent. */
class MyAssignmentSubmit : FilesAnswerForm<AssignmentSubmitBinding>() {

    override fun getViewBinding() = AssignmentSubmitBinding.inflate(layoutInflater)
    override val form get() = binding.form

    private var appViewModel: App? = null
    private var accessToken = ""
    private var sent: SubmittedAssignment? = null // only when it is changed

    override val schoolId get() = SharedPreference.getChildDetails(this)?.school_id
    override val question
        get() = if (sent == null) R.string.Are_you_sure_want_to_submit
        else R.string.are_you_sure_want_to_update_this_assignment

    override fun setupViews() {
        super.setupViews()
        sent = Gson().fromJson(intent.getStringExtra(Constant.mysubmission_data), SubmittedAssignment::class.java)
        val title =
            if (sent == null) Constant.isSelectedMenuName.ifBlank { getString(R.string.Assignment) }
            else getString(R.string.my_submission)
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, title)
        showSubject(getString(R.string.Title), sent?.title ?: intent.getStringExtra(Constant.title_))
        form.edtDescription.setText(sent?.description?.trim())
        picked.startWith(sent?.file_path.toFileItems())

        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isSubmitAssignment?.observe(this) { answer -> onSent(answer?.status, answer?.message, onOk = ::backToTasks) }
            it.getmysubmissionedit?.observe(this) { answer -> onSent(answer?.status, answer?.message, onOk = ::backToTasks) }
        }
    }

    override fun obstacle(): String? =
        if (sent?.let(::isUnchanged) == true) getString(R.string.no_changes_have_been_detected) else null

    private fun isUnchanged(sent: SubmittedAssignment) =
        description == sent.description.orEmpty().trim() && picked.files == sent.file_path.toFileItems()

    override fun send(files: List<FileItem>) {
        // the request is made from this list
        Constant.isAwsUploadedFiles.clear()
        files.mapTo(Constant.isAwsUploadedFiles) { AwsUploadedFiles(addressOf(it), it.type.name) }
        val request = ApiCallRequest.isSubmitAssignment(
            // a change needs the id of the submission, a new one the header_id of the task
            id = (if (sent != null) sent?.id else intent.getStringExtra(Constant.assignment_id)).orEmpty(),
            description = description, iframe = "", file_size = files.size.toString()
        )
        if (sent != null) appViewModel?.getmysubmissionedit(accessToken, request, this)
        else appViewModel?.isSubmitAssignment(accessToken, request, this)
    }

    private fun backToTasks() {
        Constant.isAwsUploadedFiles.clear()
        startActivity(Intent(this, Assignment::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        finish()
    }

    companion object {
        fun open(context: Context, task: ParentAssignmentData) = context.startActivity(
            Intent(context, MyAssignmentSubmit::class.java)
                .putExtra(Constant.assignment_id, task.header_id)
                .putExtra(Constant.title_, task.title)
        )

        /** Sent as JSON, not Parcelable: a field the API leaves out is null and would crash the parcel code. */
        fun edit(context: Context, sent: SubmittedAssignment) = context.startActivity(
            Intent(context, MyAssignmentSubmit::class.java)
                .putExtra(Constant.mysubmission_data, Gson().toJson(sent))
        )
    }
}
