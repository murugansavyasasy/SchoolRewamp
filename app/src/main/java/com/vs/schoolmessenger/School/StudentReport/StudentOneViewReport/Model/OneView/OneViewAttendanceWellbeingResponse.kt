package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.OneView

// GET api/student-one-view-report/attendance-wellbeing-summary
data class OneViewAttendanceWellbeingResponse(
    val status: Boolean,
    val message: String?,
    val data: List<OneViewAttendanceWellbeingData>?
)

data class OneViewAttendanceWellbeingData(
    val positive_behaviour_count: String?,
    val accomplishment_count: String?,
    val negative_incident_count: String?,
    val indisciplinary_activity_count: String?,
    val attendance: OneViewAttendanceData?
)

data class OneViewAttendanceData(
    val present_percentage: String?,
    val absent_percentage: String?
)
