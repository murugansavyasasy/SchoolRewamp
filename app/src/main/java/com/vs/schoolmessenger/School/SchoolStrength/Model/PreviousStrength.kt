package com.vs.schoolmessenger.School.SchoolStrength.Model

/** Last year's strength; [message] is sent instead when there is no last year to compare with. */
data class PreviousStrength(
    val total_staff_strength: String?,
    val total_student_strength: String?,
    val message: String?
)
