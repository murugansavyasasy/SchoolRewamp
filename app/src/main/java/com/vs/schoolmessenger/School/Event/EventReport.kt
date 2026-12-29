package com.vs.schoolmessenger.School.Event

import android.content.Intent
import android.view.View
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.Model.EventCategory
import com.vs.schoolmessenger.School.Event.Model.SchoolEventItem
import com.vs.schoolmessenger.School.Event.Model.SchoolEventResponse
import com.vs.schoolmessenger.School.PTM.Utils.PtmPopups
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.databinding.EventReportBinding

/** Events history: ongoing, upcoming and completed events, by category, with edit and delete where the API allows it. */
class EventReport : BaseActivity<EventReportBinding>() {

    override fun getViewBinding(): EventReportBinding = EventReportBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private lateinit var board: EventBoard

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        keepContentAboveKeyboard()

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = staff?.school_name
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        board = EventBoard(
            binding.board, binding.toolbarLayout.imgSearchToolBar, ::openEvent, ::loadHistory, ::openOptions
        )

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.IsGetEventSchoolReport?.observe(this, ::onLoaded)
            it.isEventDelete?.observe(this) { answer -> onDeleted(answer?.status == true, answer?.message) }
        }
        loadHistory()
    }

    private fun loadHistory() {
        Constant.showLoading(this)
        appViewModel?.IsGetEventSchoolReport(accessToken, this)
    }

    private fun onLoaded(answer: SchoolEventResponse?) {
        Constant.hideLoading(this)
        board.show(answer)
    }

    private fun openEvent(event: SchoolEventItem, category: EventCategory?) = EventDetail.open(this, event, category)

    private fun openOptions(event: SchoolEventItem, button: View) {
        val options = buildList {
            if (event.can_edit) add(R.string.edit to { editEvent(event) })
            if (event.can_delete) add(R.string.delete to { askToDelete(event) })
        }
        ScDropdown.show(button, options.map { getString(it.first) }, selected = -1) { options[it].second() }
    }

    private fun editEvent(event: SchoolEventItem) {
        Constant.isClickEdit = true
        startActivity(Intent(this, CreateEvent::class.java).putExtra(Constant.event_data, Gson().toJson(event)))
    }

    private fun askToDelete(event: SchoolEventItem) = PtmPopups.confirm(
        this, getString(R.string.confirmation), getString(R.string.are_you_sure_want_to_delete)
    ) {
        Constant.showLoading(this)
        val request = JsonObject().apply { addProperty(APIKeyNames.id, event.id) }
        appViewModel?.isEventDelete(accessToken, request, this)
    }

    private fun onDeleted(isDone: Boolean, message: String?) {
        Constant.hideLoading(this)
        if (isDone) {
            board.closeSearch()
            loadHistory()
        } else {
            PtmPopups.message(
                this, getString(R.string.fail),
                message ?: getString(R.string.something_went_wrong_please_try_again_later)
            )
        }
    }
}
