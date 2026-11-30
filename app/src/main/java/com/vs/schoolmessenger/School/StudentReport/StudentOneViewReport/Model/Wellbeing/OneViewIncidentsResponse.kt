package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Wellbeing

// GET api/student-one-view-report/incidents
// report_type is already text: "Negative Incident" (type 1) or "Indisciplinary Activity" (type 2).
data class OneViewIncidentsResponse(
    val status: Boolean,
    val message: String?,
    val data: List<OneViewIncidentsData>?
)

data class OneViewIncidentsData(
    val count: String?,
    val incidents: List<OneViewIncidentItem>?
)

data class OneViewIncidentItem(
    val incident_type: String?,
    val report_type: String?,
    val incident_date: String?             // DD/MM/YYYY
)
