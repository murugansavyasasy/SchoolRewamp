package com.vs.schoolmessenger.School.LeaveRequests

import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.LeaveRequests.Model.LeaveApproveRequest
import com.vs.schoolmessenger.Utils.Constant

/** Leave applications to approve or reject, of students or of staff. */
abstract class LeaveDecisionActivity : LeaveListActivity() {

    /** A decision that was sent and waits for its answer. */
    private class Decision(val leave: LeaveApplication, val isApprove: Boolean)

    private var sentDecision: Decision? = null

    override val buttons = LeaveButtons.DECIDE

    /** The answer goes to [onDecisionAnswered]. */
    protected abstract fun sendDecision(app: App, accessToken: String, decision: LeaveApproveRequest)

    override fun onButton(leave: LeaveApplication, isMain: Boolean) {
        val app = appViewModel ?: return
        LeaveSheets.confirm(this, leave, isApprove = isMain) {
            Constant.showLoading(this)
            sentDecision = Decision(leave, isApprove = isMain)
            sendDecision(app, accessToken, LeaveApproveRequest(leave.id, is_approve = isMain))
        }
    }

    protected fun onDecisionAnswered(isDone: Boolean, message: String?) {
        val decision = sentDecision ?: return
        sentDecision = null
        Constant.hideLoading(this)
        if (isDone) {
            val decided = decision.leave.decided(decision.isApprove)
            changeLeaves { if (it.id == decided.id) decided else it }
        }
        LeaveSheets.answer(this, decision.leave, decision.isApprove, isDone, message)
    }
}
