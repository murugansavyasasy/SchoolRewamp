package com.vs.schoolmessenger.School.ExamMarkUpload.ReviewAndEditMarks.Data


data class MarkColumn(
    val subjectId: String,
    val subjectName: String,
    val activityId: String,
    val activityName: String,
    val selected_name: String,
    val maxMark: Double,
    val isRubric: Boolean = false,
    val rubricId: String? = null,
    val rubricName: String? = null,
    val parentActivityName: String? = null,
    val parentActivityMark: String? = null,
    val parentActivityMaxMark: String? = null,
    val isCoScholastic: Boolean = false,
    val isRemark: Boolean = false,
    val remarkType: String? = null,
    val isAttendance: Boolean = false,
    val attendanceType: String? = null
)


//data class MarkColumn(
//    val subjectId: String,
//    val subjectName: String,
//    val activityId: String,
//    val activityName: String,
//    val selected_name: String,
//    val maxMark: Int,
//)