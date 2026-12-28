package com.vs.schoolmessenger.School.LeaveRequests

import com.vs.schoolmessenger.School.LeaveRequests.Model.LeaveData
import com.vs.schoolmessenger.School.LeaveRequests.Response.LeaveRequestResponse
import com.vs.schoolmessenger.Utils.Constant

/** A leave application as the leave pages show it, of a student or of a staff member. */
data class LeaveApplication(
    val id: String,
    val name: String,
    val days: String,
    val from: String,
    val to: String,
    val type: String,
    val reason: String,
    val status: String,
    /** Role of a staff member. */
    val role: String = "",
    /** Asked by the person who is signed in, who can't approve or reject it. */
    val isOwn: Boolean = false,
    /** Found by the search but not shown, like the class of a student. */
    val searchOnly: String = ""
) {
    val tab: LeaveTab? get() = LeaveTab.of(status)
    val canDecide: Boolean get() = tab == LeaveTab.WAITING && !isOwn

    fun decided(isApprove: Boolean) = copy(status = if (isApprove) Constant.approved else Constant.rejected)
}

/** The applications of one month. */
class LeaveMonth(val name: String, val applications: List<LeaveApplication>)

// Gson leaves a field null when the API does not send it
fun LeaveRequestResponse.months(): List<LeaveMonth> =
    takeIf { it.status }?.data.orEmpty().map { month ->
        LeaveMonth(month.month.orEmpty(), month.details.orEmpty().map { it.asApplication() })
    }

private fun LeaveData.asApplication() = LeaveApplication(
    id = id.orEmpty(),
    name = student_name.orEmpty().trim(),
    days = no_of_days.orEmpty().trim(),
    from = leave_from.orEmpty(),
    to = leave_to.orEmpty(),
    type = leave_type.orEmpty().trim(),
    reason = reason.orEmpty().trim(),
    status = status.orEmpty(),
    searchOnly = "${class_name.orEmpty()} ${section_name.orEmpty()}"
)
