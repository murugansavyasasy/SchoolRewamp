package com.vs.schoolmessenger.School.SchoolRaiseConcern

import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.RaiseConcern.ActionTakenModel.ActionTakenResponse
import com.vs.schoolmessenger.Parent.RaiseConcern.ParentConcernlistModel.ParentConcernResponse
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.askReason
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.Utils.takeSchoolOfNotification
import com.vs.schoolmessenger.databinding.SchoolRaiseConcernBinding

/** The concerns that parents raised: acknowledge one, take an action, or read what was done. */
class SchoolRaiseConcernActivity : BaseActivity<SchoolRaiseConcernBinding>() {

    override fun getViewBinding(): SchoolRaiseConcernBinding = SchoolRaiseConcernBinding.inflate(layoutInflater)

    private val concernList by lazy {
        val actions = mapOf(ConcernButton.ACKNOWLEDGE to ::acknowledge, ConcernButton.TAKE_ACTION to ::takeAction)
        ConcernList(
            binding.list, binding.search, binding.toolbarLayout.imgSearchToolBar,
            ConcernAdapter(actions, ::showConcernStep), ::loadConcerns
        )
    }
    private var appViewModel: App? = null
    private var accessToken = ""
    private var notifiedId: String? = null
    private val actionPage = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) loadConcerns()
    }

    override fun setupViews() {
        super.setupViews()
        takeSchoolOfNotification()
        if (intent.getIntExtra(Constant.msg_id, -1) != -1) notifiedId = intent.getStringExtra(Constant.header_id)
        showParentHeader(
            binding.toolbarLayout, binding.statusBarBackground, Constant.isSelectedMenuName, isParent = false
        )
        keepContentAboveKeyboard()

        accessToken = SharedPreference.getStaffDetails(this)?.access_token.orEmpty()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isParentConcernlist?.observe(this, ::onConcernsAnswered)
            it.isActionTakenConcern?.observe(this, ::onAcknowledged)
        }
        loadConcerns()
    }

    private fun loadConcerns() {
        concernList.hideEmpty()
        Constant.showLoading(this)
        appViewModel?.isParentConcernlist(accessToken, this)
    }

    private fun onConcernsAnswered(answer: ParentConcernResponse?) {
        Constant.hideLoading(this)
        // Gson leaves the list null when the API does not send it
        val loaded = answer?.let { it.data.takeIf { _ -> it.status }.orEmpty().map { data -> data.asConcern() } }
        concernList.show(loaded, answer?.message) {
            notifiedId?.let(concernList::pointOut)
            notifiedId = null
        }
    }

    /** With a note, which may stay empty. */
    private fun acknowledge(concern: Concern) = askReason(
        getString(R.string.acknowledge_concern), R.string.acknowledge, isRequired = false,
        adapt = {
            it.lblReason.setText(R.string.add_a_short_note_before_acknowledging_this_concern)
            it.edtReason.setHint(R.string.enter_acknowledgement_description)
            it.btnBlock.setBackgroundResource(R.drawable.sc_btn_primary)
        }
    ) { note ->
        val request = JsonObject().apply {
            addProperty("concern_id", concern.id)
            addProperty("action", "acknowledge")
            addProperty("description", note)
            addProperty("student_id", concern.studentId)
        }
        Constant.showLoading(this)
        appViewModel?.isActionTakenConcern(accessToken, request, this)
    }

    private fun onAcknowledged(answer: ActionTakenResponse?) {
        Constant.hideLoading(this)
        if (answer?.status != true) EventPopups.failed(this, answer?.message) {}
        else HomeworkPopups.success(
            this, answer.message.orEmpty(), { EventPopups.showSign(it, ConcernStepKind.ACKNOWLEDGEMENT.icon) }
        ) { loadConcerns() }
    }

    private fun takeAction(concern: Concern) = actionPage.launch(ActionTakenActivity.intent(this, concern))
}
