package com.vs.schoolmessenger.Parent.Timetable

/** One lesson (hour_type 1) or break (hour_type 2). Gson leaves what the API does not send as null. */
data class TimeTableListData(
    val name: String?,
    val start_time: String?,
    val end_time: String?,
    val duration: String?,
    val order: String?,
    val hour_type: String?,
    val subject_name: String?,
    val staff_name: String?,
    val facalty_name: String?
)
