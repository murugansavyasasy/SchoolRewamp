package com.vs.schoolmessenger.School.PrincipalRequest.Model.Details

// request_details of request_type = STUDENT_LEAVE
data class StudentLeaveDetails(
    val id: String?,
    val applied_on: String?,
    val student_name: String?,
    val class_name: String?,
    val section_name: String?,
    val leave_from: String?,
    val leave_to: String?,
    val no_of_days: String?,
    val reason: String?,
    val status: String?,
    val updated_on: String?,
    val from_session: String?,
    val to_session: String?,
    val approved_by: String?,
    val leave_type_id: String?,   // sent as a number here and as a string on staff leave
    val leave_type: String?
)
