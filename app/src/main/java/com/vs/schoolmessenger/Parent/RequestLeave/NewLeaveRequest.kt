package com.vs.schoolmessenger.Parent.RequestLeave

import com.google.gson.JsonObject
import com.vs.schoolmessenger.Dashboard.Parent.ParentDashboard
import com.vs.schoolmessenger.Parent.RequestLeave.LeaveRequestModel.LeaveRequestUpdate
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.LeaveRequests.LeaveForm
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader

/** The parent asks for leave of the child, or changes an application that still waits. */
class NewLeaveRequest : LeaveForm() {

    override val editExtra = Constant.isRequestEdit
    private val accessToken by lazy { SharedPreference.getChildDetails(this)?.access_token.orEmpty() }

    override fun showHeader() = showParentHeader(
        binding.toolbarLayout, binding.statusBarBackground,
        getString(if (isEdit) R.string.edit_leave_request else R.string.leave_requests)
    )

    override fun observeAnswers(app: App) {
        app.getLeaveCategories?.observe(this) { answer ->
            onTypesAnswered(answer?.takeIf { it.status }?.data, answer?.message)
        }
        app.isLeaveRequest?.observe(this) { onApplied(it?.status == true, it?.message, ParentDashboard::class.java) }
        app.isleaverequestupdate?.observe(this) { onUpdated(it?.status == true, it?.message, LeaveRequest::class.java) }
    }

    override fun requestTypes(app: App) = app.getLeaveCategories(accessToken, this)

    override fun sendApplication(app: App, application: JsonObject) =
        app.isSendLeaveRequestApply(accessToken, application, this)

    override fun sendUpdate(app: App, update: LeaveRequestUpdate) = app.isleaverequestupdate(accessToken, update, this)
}
