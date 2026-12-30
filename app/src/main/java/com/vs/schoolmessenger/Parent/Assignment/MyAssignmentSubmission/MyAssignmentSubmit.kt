package com.vs.schoolmessenger.Parent.Assignment.MyAssignmentSubmission

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import androidx.core.content.getSystemService
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.Assignment.Assignment
import com.vs.schoolmessenger.Parent.Assignment.Model.ParentAssignmentData
import com.vs.schoolmessenger.Parent.Assignment.MySubmissionModel.SubmittedAssignment
import com.vs.schoolmessenger.Parent.LSRW.toFileItems
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.ApiCallRequest
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.Utils.AwsUploadedFiles
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FilesUpload
import com.vs.schoolmessenger.Utils.PickedFiles
import com.vs.schoolmessenger.Utils.ProgressDialogHelper
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.AssignmentSubmitBinding

/** The answer of the child to a task: a new one, or a change of the one that was sent. */
class MyAssignmentSubmit : BaseActivity<AssignmentSubmitBinding>() {

    override fun getViewBinding(): AssignmentSubmitBinding = AssignmentSubmitBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var hasTriedToSend = false
    private var sent: SubmittedAssignment? = null // only when it is changed
    private val picked = PickedFiles(this, withVoice = false, onChanged = ::showPickedFiles)
    private val upload by lazy {
        FilesUpload(this, SharedPreference.getChildDetails(this)?.school_id) { EventPopups.failed(this, null) {} }
    }

    override fun setupViews() {
        super.setupViews()
        sent = Gson().fromJson(intent.getStringExtra(Constant.mysubmission_data), SubmittedAssignment::class.java)
        val title =
            if (sent == null) Constant.isSelectedMenuName.ifBlank { getString(R.string.Assignment) }
            else getString(R.string.my_submission)
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, title)
        keepContentAboveKeyboard()
        setupForm()
        fillIn()

        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isSubmitAssignment?.observe(this) { answer -> onSent(answer?.status, answer?.message) }
            it.getmysubmissionedit?.observe(this) { answer -> onSent(answer?.status, answer?.message) }
        }
    }

    // region Form

    private fun setupForm() {
        NoticeBoardUi.markRequired(binding.lblDescriptionLabel)
        binding.edtDescription.typeface = ResourcesCompat.getFont(this, R.font.app_font_regular)
        binding.edtDescription.doAfterTextChanged { showWhatIsMissing() }
        binding.btnAddFile.setOnClickListener {
            hideKeyboard()
            picked.choose()
        }
        binding.btnSubmit.setOnClickListener { submit() }
    }

    private fun fillIn() {
        binding.lblTitle.text = (sent?.title ?: intent.getStringExtra(Constant.title_))?.trim()
        binding.lytTitle.isVisible = binding.lblTitle.text.isNotEmpty()
        binding.edtDescription.setText(sent?.description?.trim())
        picked.startWith(sent?.file_path.toFileItems())
    }

    private fun description() = binding.edtDescription.text.toString().trim()

    private fun showWhatIsMissing() {
        val isMissing = hasTriedToSend && description().isEmpty()
        binding.edtDescription.isActivated = isMissing
        binding.lblDescriptionError.isVisible = isMissing
    }

    private fun showPickedFiles() {
        picked.showIn(binding.lytFiles, binding.btnAddFile)
    }

    private fun hideKeyboard() {
        binding.edtDescription.clearFocus()
        getSystemService<InputMethodManager>()?.hideSoftInputFromWindow(binding.edtDescription.windowToken, 0)
    }

    // endregion

    // region Sending

    private fun submit() {
        hasTriedToSend = true
        showWhatIsMissing()
        if (description().isEmpty()) {
            binding.edtDescription.requestFocus()
            return
        }
        hideKeyboard()
        if (sent?.let(::isUnchanged) == true) {
            EventPopups.failed(this, getString(R.string.no_changes_have_been_detected)) {}
            return
        }
        val question =
            if (sent == null) R.string.Are_you_sure_want_to_submit
            else R.string.are_you_sure_want_to_update_this_assignment
        EventPopups.confirm(this, question) {
            ProgressDialogHelper.show(this)
            picked.makeSmaller { files -> upload.start(files) { send(files) } }
        }
    }

    private fun isUnchanged(sent: SubmittedAssignment) =
        description() == sent.description.orEmpty().trim() && picked.files == sent.file_path.toFileItems()

    private fun send(files: List<FileItem>) {
        // the request is made from this list
        Constant.isAwsUploadedFiles.clear()
        files.mapTo(Constant.isAwsUploadedFiles) { AwsUploadedFiles(upload.addressOf(it.path), it.type.name) }
        val request = ApiCallRequest.isSubmitAssignment(
            // a change needs the id of the submission, a new one the header_id of the task
            id = (if (sent != null) sent?.id else intent.getStringExtra(Constant.assignment_id)).orEmpty(),
            description = description(), iframe = "", file_size = files.size.toString()
        )
        Constant.showLoading(this)
        if (sent != null) appViewModel?.getmysubmissionedit(accessToken, request, this)
        else appViewModel?.isSubmitAssignment(accessToken, request, this)
    }

    private fun onSent(isDone: Boolean?, message: String?) {
        Constant.hideLoading(this)
        if (isDone != true) {
            EventPopups.failed(this, message) {}
            return
        }
        HomeworkPopups.success(this, message.orEmpty()) {
            Constant.isAwsUploadedFiles.clear()
            startActivity(Intent(this, Assignment::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
            finish()
        }
    }

    // endregion

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        picked.save(outState)
    }

    override fun onRestoreInstanceState(savedInstanceState: Bundle) {
        super.onRestoreInstanceState(savedInstanceState)
        picked.restore(savedInstanceState)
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
