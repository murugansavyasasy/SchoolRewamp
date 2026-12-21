package com.vs.schoolmessenger.School.PrincipalRequest.Model.Details

// request_details of request_type = STAFF_LEAVE
data class StaffLeaveDetails(
    val id: String?,
    val applied_on: String?,
    val staff_id: String?,
    val staff_name: String?,
    val role: String?,
    val mobile_no: String?,
    val email: String?,
    val address: String?,
    val from_date: String?,
    val to_date: String?,
    val no_of_days: String?,
    val reason: String?,
    val status_id: String?,
    val status: String?,
    val leave_type_id: String?,
    val leave_type: String?,
    val approved_by: String?,
    val updated_on: String?,
    val from_session: String?,
    val to_session: String?,
    val created_by_own: Boolean?
)
