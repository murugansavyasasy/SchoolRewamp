package com.vs.schoolmessenger.School.SchoolRaiseConcern

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FilesAnswerForm
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.Utils.showParentHeader

/** Tells the parent what the school did about a concern. Answers RESULT_OK when it was sent. */
class ActionTakenActivity : FilesAnswerForm(withVideo = false) {

    private var appViewModel: App? = null
    private var accessToken = ""

    // both come from the concern that was tapped
    private val concernId get() = intent.getStringExtra(CONCERN_ID).orEmpty()
    private val studentId get() = intent.getStringExtra(STUDENT_ID).orEmpty()

    override val schoolId get() = SharedPreference.getStaffDetails(this)?.school_id
    override val question = R.string.are_you_sure_you_want_to_submit

    override fun setupViews() {
        binding.lblDescriptionLabel.setText(R.string.action_taken)
        binding.edtDescription.setHint(R.string.please_describe_the_action_taken)
        binding.lblDescriptionError.setText(R.string.please_describe_the_action_taken)
        super.setupViews()
        Constant.SELECTED_MENU_ID = Constant.M_RAISECONCERN // the folder of the uploaded files
        showParentHeader(
            binding.toolbarLayout, binding.statusBarBackground, getString(R.string.take_action), isParent = false
        )
        val student = listOf(intent.getStringExtra(STUDENT_NAME), intent.getStringExtra(CLASS_NAME))
        showSubject(joinWithLine(student), intent.getStringExtra(CONCERN_TYPE))
        picked.startWith(emptyList())

        accessToken = SharedPreference.getStaffDetails(this)?.access_token.orEmpty()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isActionTakenConcern?.observe(this) { answer ->
                onSent(
                    answer?.status, answer?.message,
                    { popup -> EventPopups.showSign(popup, ConcernStepKind.ACTION.icon) }, ::backToConcerns
                )
            }
        }
    }

    override fun obstacle(): String? =
        if (concernId.isEmpty() || studentId.isEmpty())
            getString(R.string.missing_concern_details_please_go_back_and_try_again)
        else null

    override fun send(files: List<FileItem>) {
        val sentFiles = JsonArray()
        files.forEach { file ->
            sentFiles.add(JsonObject().apply {
                addProperty("url", addressOf(file))
                addProperty("type", file.type.name)
            })
        }
        val request = JsonObject().apply {
            addProperty("concern_id", concernId)
            addProperty("action", "action_taken")
            addProperty("action_taken", description)
            add("action_file_path", sentFiles)
            addProperty("student_id", studentId)
        }
        appViewModel?.isActionTakenConcern(accessToken, request, this)
    }

    private fun backToConcerns() {
        setResult(RESULT_OK)
        finish()
    }

    companion object {
        private const val CONCERN_ID = "concern_id"
        private const val STUDENT_ID = "student_id"
        private const val STUDENT_NAME = "student_name"
        private const val CLASS_NAME = "class_name"
        private const val CONCERN_TYPE = "concern_type"

        fun intent(context: Context, concern: Concern): Intent =
            Intent(context, ActionTakenActivity::class.java)
                .putExtra(CONCERN_ID, concern.id)
                .putExtra(STUDENT_ID, concern.studentId)
                .putExtra(STUDENT_NAME, concern.studentName)
                .putExtra(CLASS_NAME, concern.className)
                .putExtra(CONCERN_TYPE, concern.type)
    }
}
