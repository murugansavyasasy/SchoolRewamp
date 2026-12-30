package com.vs.schoolmessenger.School.LeaveRequests

import android.content.Intent
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.ApproveStaffLeaveRequest.ApproveStaffLeaveRequest
import com.vs.schoolmessenger.School.LeaveRequests.Model.LeaveApproveRequest
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.takeSchoolOfNotification

/** Approve student leave; a notification opens it at its own application. */
class LeaveRequests : LeaveDecisionActivity() {

    private var notifiedLeaveId: String? = null

    override fun setupViews() {
        readNotification()
        super.setupViews()
        binding.toolbarLayout.lblSchoolName.setOnClickListener {
            startActivity(Intent(this, ApproveStaffLeaveRequest::class.java))
        }
        loadLeaves()
    }

    private fun readNotification() {
        takeSchoolOfNotification()
        if (intent.getIntExtra(Constant.msg_id, -1) != -1) {
            notifiedLeaveId = intent.getStringExtra(Constant.header_id)
        }
    }

    override fun observeAnswers(app: App) {
        app.getleaverequest?.observe(this) { onLeavesLoaded(it?.months(), it?.message) }
        app.isleaverequestapprove?.observe(this) { onDecisionAnswered(it?.status == true, it?.message) }
    }

    override fun requestLeaves(app: App, accessToken: String) =
        app.getleaverequest(accessToken, Constant.STAFF__, this)

    override fun sendDecision(app: App, accessToken: String, decision: LeaveApproveRequest) =
        app.isleaverequestapprove(accessToken, decision, this)

    override fun onLeavesShown() {
        notifiedLeaveId?.let(::pointOut)
        notifiedLeaveId = null
    }
}
