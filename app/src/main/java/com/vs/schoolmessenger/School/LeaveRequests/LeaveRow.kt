package com.vs.schoolmessenger.School.LeaveRequests

/** Rows of the leave list: a month, then its applications. */
sealed class LeaveRow {

    data class Month(val name: String) : LeaveRow()

    data class Application(val leave: LeaveApplication) : LeaveRow()

    companion object {

        /** The applications of [tab] that match [search]; months without any are left out. */
        fun of(months: List<LeaveMonth>, tab: LeaveTab, search: String): List<LeaveRow> =
            months.flatMap { month ->
                val found = month.applications.filter { tab.holds(it.status) && it.matches(search) }.map(::Application)
                if (found.isEmpty()) emptyList() else listOf(Month(month.name)) + found
            }

        private fun LeaveApplication.matches(search: String): Boolean = search.isEmpty() ||
                listOf(name, role, type, reason, days, searchOnly).any { it.contains(search, ignoreCase = true) }
    }
}
