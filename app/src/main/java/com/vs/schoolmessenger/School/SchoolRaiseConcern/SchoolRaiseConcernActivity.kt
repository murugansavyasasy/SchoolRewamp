package com.vs.schoolmessenger.School.SchoolRaiseConcern

import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.RaiseConcern.ActionTakenModel.ActionTakenResponse
import com.vs.schoolmessenger.Parent.RaiseConcern.ParentConcernlistModel.ParentConcernResponse
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.LeaveRequests.pointOut
import com.vs.schoolmessenger.School.QuizExam.showNoMatch
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.askReason
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.Utils.takeSchoolOfNotification
import com.vs.schoolmessenger.databinding.SchoolRaiseConcernBinding

/** The concerns that parents raised: acknowledge one, take an action, or read what was done. */
class SchoolRaiseConcernActivity : BaseActivity<SchoolRaiseConcernBinding>() {

    override fun getViewBinding(): SchoolRaiseConcernBinding = SchoolRaiseConcernBinding.inflate(layoutInflater)

    private val concernAdapter = SchoolRaiseConcernAdapter(::acknowledge, ::takeAction, ::showConcernStep)
    private var appViewModel: App? = null
    private var accessToken = ""
    private var concerns: List<Concern> = emptyList()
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
        binding.toolbarLayout.imgSearchToolBar.contentDescription = getString(R.string.sc_search)
        binding.search.openWith(binding.toolbarLayout.imgSearchToolBar)
        binding.search.edtSearch.doAfterTextChanged { if (concerns.isNotEmpty()) showConcerns() }
        binding.rvConcernList.adapter = concernAdapter

        accessToken = SharedPreference.getStaffDetails(this)?.access_token.orEmpty()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isParentConcernlist?.observe(this, ::onConcernsAnswered)
            it.isActionTakenConcern?.observe(this, ::onAcknowledged)
        }
        loadConcerns()
    }

    private fun loadConcerns() {
        binding.lytEmpty.root.isVisible = false
        Constant.showLoading(this)
        appViewModel?.isParentConcernlist(accessToken, this)
    }

    private fun onConcernsAnswered(answer: ParentConcernResponse?) {
        Constant.hideLoading(this)
        // Gson leaves the list null when the API does not send it
        concerns = answer?.takeIf { it.status }?.data.orEmpty().map { it.asConcern() }
        binding.toolbarLayout.imgSearchToolBar.isVisible = concerns.isNotEmpty()
        if (concerns.isNotEmpty()) {
            showConcerns(::pointOutNotified)
            return
        }
        binding.search.close()
        concernAdapter.submitList(emptyList())
        if (answer == null) {
            binding.lytEmpty.showSign(getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::loadConcerns)
        } else {
            val message = answer.message.orEmpty().ifBlank { getString(R.string.no_data_found) }
            binding.lytEmpty.showSign(message, icon = R.drawable.ic_sc_flag_duo)
        }
    }

    /** The concerns that hold every word of the search. */
    private fun showConcerns(onShown: () -> Unit = {}) {
        val words = binding.search.edtSearch.text.toString().trim().split(" ")
        val found = concerns.filter { it.matches(words) }
        if (found.isEmpty()) binding.lytEmpty.showNoMatch(getString(R.string.no_data_found))
        else binding.lytEmpty.root.isVisible = false
        concernAdapter.submitList(found) { onShown() }
    }

    /** The concern of the notification. */
    private fun pointOutNotified() {
        val id = notifiedId ?: return
        notifiedId = null
        binding.rvConcernList.pointOut(concernAdapter.currentList.indexOfFirst { it.id == id })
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
