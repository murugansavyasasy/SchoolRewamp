package com.vs.schoolmessenger.School.LessonPlan.LessonPlanCreateModel

/** One field of the lesson plan form, from the template of the school (add and edit). */
data class LessonPlanTemplate(
    val id: String?,
    val name: String?,
    val field_id: String?,
    var value: String?,
    val field_type: String?,
    val field_data: List<String>?,
    val is_disable: Boolean
)
