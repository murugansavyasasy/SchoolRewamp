package com.vs.schoolmessenger.School.StaffLeaveRequest

import android.content.Intent
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.core.view.updatePaddingRelative
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Dashboard.School.SchoolDashboard
import com.vs.schoolmessenger.Parent.RequestLeave.LeaveRequestModel.LeaveRequestUpdate
import com.vs.schoolmessenger.Parent.RequestLeave.getCatorgiesData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.LeaveRequests.LeaveForm
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.FilesHistoryButtonBinding

/** A staff member asks for leave, or changes an application that still waits. */
class StaffLeaveRequest : LeaveForm() {

    override val editExtra = Constant.isStaffRequestEdit
    private val accessToken by lazy { SharedPreference.getStaffDetails(this)?.access_token.orEmpty() }

    override fun showHeader() {
        val title = if (isEdit) getString(R.string.edit_leave_request) else Constant.isSelectedMenuName
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, title, isParent = false)
        if (!isEdit) showHistoryButton()
    }

    /** At the end of the header, as in Files; only the picture when large text needs the room for the title. */
    private fun showHistoryButton() = with(binding.toolbarLayout.rlaStudentName) {
        val button = FilesHistoryButtonBinding.inflate(layoutInflater, this, true).root
        contentDescription = button.text
        if (context.isLargeText) {
            button.text = null
            button.compoundDrawablePadding = 0
            val side = resources.getDimensionPixelSize(R.dimen.fifteen)
            button.updatePaddingRelative(start = side, end = side)
        }
        val touchGap = resources.getDimensionPixelSize(R.dimen.four)
        updatePadding(top = touchGap, bottom = touchGap)
        isVisible = true
        setOnClickListener { startActivity(Intent(context, StaffLeaveHistory::class.java)) }
    }

    override fun observeAnswers(app: App) {
        app.getStaffLeaveCategories?.observe(this) { answer ->
            val types = answer?.takeIf { it.status }?.data?.map { getCatorgiesData(it.id, it.leave_name.orEmpty()) }
            onTypesAnswered(types, answer?.message)
        }
        app.isStaffLeaveApply?.observe(this) { onApplied(it?.status == true, it?.message, SchoolDashboard::class.java) }
        app.isstaffleaverequestupdate?.observe(this) {
            onUpdated(it?.status == true, it?.message, StaffLeaveHistory::class.java)
        }
    }

    override fun requestTypes(app: App) = app.getStaffLeaveCategories(accessToken, this)

    override fun sendApplication(app: App, application: JsonObject) =
        app.isSendStaffLeaveRequestApply(accessToken, application, this)

    override fun sendUpdate(app: App, update: LeaveRequestUpdate) =
        app.isstaffleaverequestupdate(accessToken, update, this)
}
