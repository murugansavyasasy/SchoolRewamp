package com.vs.schoolmessenger.School.StaffLeaveRequest

import android.content.Intent
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.RequestLeave.LeaveRequestModel.LeaveRequestDelete
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.ApproveStaffLeaveRequest.Model.StaffLeaveRequestHistory.StaffLeaveData
import com.vs.schoolmessenger.School.ApproveStaffLeaveRequest.Model.StaffLeaveRequestHistory.asApplication
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.LeaveRequests.LeaveApplication
import com.vs.schoolmessenger.School.LeaveRequests.LeaveButtons
import com.vs.schoolmessenger.School.LeaveRequests.LeaveListActivity
import com.vs.schoolmessenger.School.LeaveRequests.LeaveMonth
import com.vs.schoolmessenger.School.LeaveRequests.LeaveSheets
import com.vs.schoolmessenger.School.LeaveRequests.putLeave
import com.vs.schoolmessenger.School.StaffLeaveRequest.Model.StaffDeleteLeaveRequest.StaffLeaveRequestDeleteResponse
import com.vs.schoolmessenger.Utils.Constant

/** The own leave applications of a staff member: edit or cancel one that waits. */
class StaffLeaveHistory : LeaveListActivity() {

    /** The applications as the API sent them, for the form that changes one. */
    private var requests: List<StaffLeaveData> = emptyList()
    private var cancelledId: String? = null

    override val buttons = LeaveButtons.CHANGE
    override val pageBefore = StaffLeaveRequest::class.java

    override fun setupViews() {
        super.setupViews()
        binding.toolbarLayout.lblParentToolBar.setText(R.string.leave_history)
        binding.txtLeaveSearch.setHint(R.string.sc_lv_search_requests)
        loadLeaves()
    }

    override fun observeAnswers(app: App) {
        app.getStaffleaverequesthistory?.observe(this) { answer ->
            // Gson leaves the lists null when the API does not send them
            val months = answer?.data?.takeIf { answer.status }.orEmpty()
            requests = months.flatMap { it.details.orEmpty() }
            val loaded = months.map { month -> LeaveMonth(month.month.orEmpty(), month.details.orEmpty().map(::ownApplication)) }
            onLeavesLoaded(if (answer == null) null else loaded, answer?.message)
        }
        app.isStaffleaverequestdelete?.observe(this, ::onCancelAnswered)
    }

    override fun requestLeaves(app: App, accessToken: String) = app.getStaffleaverequest(accessToken, OWN, this)

    /** Every card is of the same person, so the leave type stands where the approver sees the name. */
    private fun ownApplication(data: StaffLeaveData): LeaveApplication {
        val leave = data.asApplication()
        val appliedOn = data.applied_on.orEmpty().trim()
        val days = listOf(leave.from, leave.to).map(Constant::convertDateTimeFormat)
        return leave.copy(
            name = leave.type.ifEmpty { leave.name },
            type = "",
            role = if (appliedOn.isEmpty()) ""
            else "${getString(R.string.applied_on)} ${leftToRight(Constant.convertDateTimeFormat(appliedOn))}",
            isOwn = false, // "(You)" is only for a list of all staff
            searchOnly = (days + listOf(leave.name, data.from_session, data.to_session)).filterNotNull().joinToString(" ")
        )
    }

    override fun onButton(leave: LeaveApplication, isMain: Boolean) = if (isMain) edit(leave) else cancel(leave)

    private fun edit(leave: LeaveApplication) {
        val data = requests.find { it.id == leave.id } ?: return
        startActivity(
            Intent(this, StaffLeaveRequest::class.java)
                .putLeave(
                    data.id, data.reason, data.from_date, data.to_date, data.from_session, data.to_session,
                    data.leave_type_id
                )
                .putExtra(Constant.isStaffRequestEdit, true)
        )
    }

    private fun cancel(leave: LeaveApplication) = LeaveSheets.askToCancel(this) {
        cancelledId = leave.id
        Constant.showLoading(this)
        appViewModel?.isStaffleaverequestdelete(accessToken, LeaveRequestDelete(id = leave.id), this)
    }

    private fun onCancelAnswered(answer: StaffLeaveRequestDeleteResponse?) {
        Constant.hideLoading(this)
        if (answer?.status != true) {
            EventPopups.failed(this, answer?.message) {}
            return
        }
        changeLeaves { leave -> leave.takeUnless { it.id == cancelledId } }
        LeaveSheets.cancelled(this, answer.message)
    }

    private companion object {
        const val OWN = "" // without a staff id the API answers for the person who is signed in
    }
}
