package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Attendance

// GET api/student-one-view-report/leave-requests
data class OneViewLeaveRequestsResponse(
    val status: Boolean,
    val message: String?,
    val data: List<OneViewLeaveRequestsData>?
)

data class OneViewLeaveRequestsData(
    val count: String?,
    val leave_requests: List<OneViewLeaveRequestData>?
)

data class OneViewLeaveRequestData(
    val applied_on: String?,
    val from_date: String?,
    val to_date: String?,
    val no_of_days: String?,
    val reason: String?,
    val status: String?,
    val status_id: String?
)

/** status_id: "1" = Approved, "2" = Rejected, "0" or "" = Waiting. */
enum class OneViewLeaveStatus {
    APPROVED, REJECTED, WAITING;

    companion object {
        fun fromStatusId(statusId: String?): OneViewLeaveStatus = when (statusId?.trim()) {
            "1" -> APPROVED
            "2" -> REJECTED
            else -> WAITING
        }
    }
}
