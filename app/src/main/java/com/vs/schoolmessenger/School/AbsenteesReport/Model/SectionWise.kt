package com.vs.schoolmessenger.School.AbsenteesReport.Model

data class SectionWise(
    val section_id: String?,
    val section_name: String?,
    val total_absentees: String?,
    val student_counts: String?,
) {
    val absentCount: Int get() = total_absentees?.trim()?.toIntOrNull() ?: 0

    /** Null when the API sends no usable class size. */
    val studentCount: Int? get() = student_counts?.trim()?.toIntOrNull()?.takeIf { it > 0 && it >= absentCount }
}
