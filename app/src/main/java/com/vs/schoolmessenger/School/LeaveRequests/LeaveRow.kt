package com.vs.schoolmessenger.School.LeaveRequests

import com.vs.schoolmessenger.Parent.RequestLeave.MonthWiseLeaveData
import com.vs.schoolmessenger.School.LeaveRequests.Model.LeaveData

/** Rows of the leave list: a month, then its applications. */
sealed class LeaveRow {

    data class Month(val name: String) : LeaveRow()

    /** [status] is kept apart because the status inside [leave] changes when it is approved or rejected. */
    data class Application(val leave: LeaveData, val status: String) : LeaveRow()

    companion object {

        /** The applications of [tab] that match [search]; months without any are left out. */
        fun of(months: List<MonthWiseLeaveData>, tab: LeaveTab, search: String): List<LeaveRow> =
            months.flatMap { month ->
                val found = month.details.orEmpty()
                    .filter { tab.holds(it.status.orEmpty()) && it.matches(search) }
                    .map { Application(it, it.status.orEmpty()) }
                if (found.isEmpty()) emptyList() else listOf(Month(month.month.orEmpty())) + found
            }

        // Gson leaves a field null when the API does not send it
        private fun LeaveData.matches(search: String): Boolean = search.isEmpty() ||
                listOf<String?>(student_name, class_name, section_name, leave_type, reason, no_of_days)
                    .any { it.orEmpty().contains(search, ignoreCase = true) }
    }
}
