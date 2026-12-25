package com.vs.schoolmessenger.School.AttendanceReportFromStaff

import android.content.Context
import androidx.annotation.ColorRes
import com.vs.schoolmessenger.R

/** How the attendance APIs describe a day: a status per session and the working hours. */
object AttendanceStatus {

    // attendance_type values of the API
    private const val PRESENT = "Present"
    private const val ABSENT = "Absent"

    fun isPresent(status: String) = status.equals(PRESENT, ignoreCase = true)

    @ColorRes
    fun colorOf(status: String): Int = when {
        isPresent(status) -> R.color.sc_success
        status.equals(ABSENT, ignoreCase = true) -> R.color.sc_danger
        else -> R.color.sc_ink_secondary
    }

    /** A plain number gets its unit; anything else is shown as the API sent it. */
    fun hoursOf(context: Context, hours: String?): String {
        val isPlainNumber = (hours?.trim()?.toDoubleOrNull() ?: 0.0) > 0
        return if (isPlainNumber) context.getString(R.string.sc_sar_hours, hours) else hours.orEmpty()
    }
}
