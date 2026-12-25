package com.vs.schoolmessenger.School.ApproveStaffLeaveRequest.Model.StaffLeaveRequestHistory

import com.vs.schoolmessenger.School.LeaveRequests.LeaveApplication

data class StaffLeaveData (
    val id: String,
    val staff_id: String,
    val applied_on: String?,
    val staff_name: String?,
    val from_date: String?,
    val email: String?,
    val mobile_no: String?,
    val address: String?,
    val role: String?,
    val to_date: String?,
    val no_of_days: String?,
    val reason: String?,
    var status: String?,
    var created_by_own: Boolean?=null,
    val updated_on: String?,
    val from_session: String?,
    val to_session: String?,
    val approved_by: String?,
    val leave_type: String?,
    val leave_type_id: Int?,
    val status_id: Int?,
)

/** As the leave pages show it. */
fun StaffLeaveData.asApplication() = LeaveApplication(
    id = id.orEmpty(),
    name = staff_name.orEmpty().trim(),
    days = no_of_days.orEmpty().trim(),
    from = from_date.orEmpty(),
    to = to_date.orEmpty(),
    type = leave_type.orEmpty().trim(),
    reason = reason.orEmpty().trim(),
    status = status.orEmpty(),
    role = role.orEmpty().trim(),
    isOwn = created_by_own == true
)
