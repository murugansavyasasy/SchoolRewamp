package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Wellbeing

// GET api/student-one-view-report/accomplishments
// report_type is already text: "Positive Behaviour" (type 1) or "Accomplishments" (type 2).
data class OneViewAccomplishmentsResponse(
    val status: Boolean,
    val message: String?,
    val data: List<OneViewAccomplishmentsData>?
)

data class OneViewAccomplishmentsData(
    val count: String?,
    val accomplishments: List<OneViewAccomplishmentItem>?
)

data class OneViewAccomplishmentItem(
    val accomplishment_type: String?,
    val report_type: String?,
    val accomplishment_date: String?       // DD/MM/YYYY
)
