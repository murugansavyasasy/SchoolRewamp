package com.vs.schoolmessenger.School.AttendanceReportFromStaff

data class AttendanceReportFromStaffDataClass(
    val status: Boolean = false,
    val message: String? = null,
    val data: List<AttendanceStaffDataClass>? = null
)

data class AttendanceStaffDataClass(
    val overall_stat: StatDataClass? = null,
    /** One entry per date (dd-MM-yyyy). */
    val all_attd: Map<String, DateAttendanceDataClass>? = null
)

data class DateAttendanceDataClass(
    val stat: StatDataClass? = null,
    val attd_details: List<AttendanceDetailDataClass>? = null
)

data class StatDataClass(
    val present: Int = 0,
    val absent: Int = 0,
    val not_marked: Int = 0
)

data class AttendanceDetailDataClass(
    val staff_id: String? = null,
    val name: String? = null,
    val designation: String? = null,
    val role: String? = null,
    val date: String? = null,
    /** Session to status, for example FD to Present, or FH to Present and SH to Absent. */
    val attendance_type: Map<String, String>? = null,
    val in_time: String? = null,
    val out_time: String? = null,
    val working_hours: String? = null
) {
    /** The role, or the designation when no role was sent. */
    val title get() = role?.takeIf { it.isNotBlank() } ?: designation.orEmpty()
}
