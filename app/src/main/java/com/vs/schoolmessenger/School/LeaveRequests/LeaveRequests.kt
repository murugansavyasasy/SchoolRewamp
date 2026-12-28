package com.vs.schoolmessenger.School.LeaveRequests

import android.content.Intent
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.ApproveStaffLeaveRequest.ApproveStaffLeaveRequest
import com.vs.schoolmessenger.School.LeaveRequests.Model.LeaveApproveRequest
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference

/** Approve student leave; a notification opens it at its own application. */
class LeaveRequests : LeaveListActivity() {

    private var notifiedLeaveId: String? = null

    override fun setupViews() {
        if (intent.getBooleanExtra(Constant.fromNotification, false)) readNotification()
        super.setupViews()
        binding.toolbarLayout.lblSchoolName.setOnClickListener {
            startActivity(Intent(this, ApproveStaffLeaveRequest::class.java))
        }
        loadLeaves()
    }

    private fun readNotification() {
        Constant.isParentChoose = false
        val schoolId = intent.getStringExtra(Constant.institute_id)
        SharedPreference.getUserDetails(this)?.staff_details?.find { it.school_id == schoolId }
            ?.let { SharedPreference.putStaffDetails(this, it) }
        intent.getStringExtra(Constant.menu_name)?.let { Constant.isSelectedMenuName = it }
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
