package com.vs.schoolmessenger.School.ApproveStaffLeaveRequest

import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.ApproveStaffLeaveRequest.Model.StaffLeaveRequestHistory.StaffLeaveData
import com.vs.schoolmessenger.School.ApproveStaffLeaveRequest.Model.StaffLeaveRequestHistory.StaffMonthWiseLeaveData
import com.vs.schoolmessenger.School.ApproveStaffLeaveRequest.Model.StaffLeaveRequestHistory.asApplication
import com.vs.schoolmessenger.School.LeaveRequests.LeaveApplication
import com.vs.schoolmessenger.School.LeaveRequests.LeaveDecisionActivity
import com.vs.schoolmessenger.School.LeaveRequests.LeaveMonth
import com.vs.schoolmessenger.School.LeaveRequests.Model.LeaveApproveRequest
import com.vs.schoolmessenger.databinding.StaffLeaveNoneBinding

/** Approve staff leave: the requests of all staff, with a link to the staff member and their earlier requests. */
class ApproveStaffLeaveRequest : LeaveDecisionActivity() {

    private var requests: List<StaffLeaveData> = emptyList()
    private var nonePage: StaffLeaveNoneBinding? = null

    override val onOpen: (LeaveApplication) -> Unit = { leave ->
        requests.find { it.id == leave.id }?.let { startActivity(PreviewStaffLeaveRequest.intent(this, it)) }
    }

    override fun setupViews() {
        super.setupViews()
        binding.txtLeaveSearch.setHint(R.string.sc_leave_search_staff_hint)
    }

    /** Also after the details page, where a request may have been approved or rejected. */
    override fun onResume() {
        super.onResume()
        loadLeaves()
    }

    override fun observeAnswers(app: App) {
        app.getStaffleaverequesthistory?.observe(this) { response ->
            val months = response?.data?.takeIf { response.status }
            requests = months.orEmpty().flatMap { it.details.orEmpty() }
            onLeavesLoaded(if (response == null) null else months.orEmpty().map { it.leaveMonth() }, response?.message)
        }
        app.isstaffleaverequestapprove?.observe(this) { onDecisionAnswered(it?.status == true, it?.message) }
    }

    override fun requestLeaves(app: App, accessToken: String) {
        nonePage?.root?.isVisible = false
        app.getStaffleaverequest(accessToken, ALL_STAFF, this)
    }

    override fun sendDecision(app: App, accessToken: String, decision: LeaveApproveRequest) =
        app.isStaffleaverequestapprove(accessToken, decision, this)

    override fun showNoLeaves(message: String) {
        val page = nonePage ?: inflateNonePage().also { nonePage = it }
        page.lblNone.text = message
        page.root.isVisible = true
    }

    private fun inflateNonePage(): StaffLeaveNoneBinding {
        binding.stubNone.layoutResource = R.layout.staff_leave_none
        return StaffLeaveNoneBinding.bind(binding.stubNone.inflate())
    }

    private fun StaffMonthWiseLeaveData.leaveMonth() =
        LeaveMonth(month.orEmpty(), details.orEmpty().map { it.asApplication() })

    private companion object {
        const val ALL_STAFF = "" // the API takes a staff id here to send the requests of one person
    }
}
