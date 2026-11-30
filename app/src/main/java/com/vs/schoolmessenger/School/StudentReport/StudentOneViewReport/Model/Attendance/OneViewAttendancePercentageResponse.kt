package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Attendance

import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.OneView.OneViewAttendanceData

// GET api/student-one-view-report/attendance-percentage
data class OneViewAttendancePercentageResponse(
    val status: Boolean,
    val message: String?,
    val data: List<OneViewAttendancePercentageData>?
)

data class OneViewAttendancePercentageData(
    val overall: OneViewAttendanceData?,          // present_percentage / absent_percentage
    val terms: List<OneViewTermPercentageData>?
)

data class OneViewTermPercentageData(
    val name: String?,
    val present_percentage: String?,
    val absent_percentage: String?
)
