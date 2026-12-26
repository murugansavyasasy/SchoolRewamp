package com.vs.schoolmessenger.School.LessonPlan.LessonPlanEditModel

import com.vs.schoolmessenger.School.LessonPlan.LessonPlanCreateModel.LessonPlanTemplate

data class LessonPlanEditResponse(
    val status: Boolean,
    val message: String?,
    val data: List<LessonPlanTemplate>?
)
