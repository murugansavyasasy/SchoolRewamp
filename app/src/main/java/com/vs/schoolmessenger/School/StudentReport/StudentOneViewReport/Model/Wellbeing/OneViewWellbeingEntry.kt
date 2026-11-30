package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Wellbeing

/**
 * One row in the Well-being list. Accomplishments (positive) and incidents (negative)
 * are merged into this and sorted newest first, as in the design.
 */
data class OneViewWellbeingEntry(
    val isPositive: Boolean,
    val type: String,          // accomplishment_type / incident_type
    val reportType: String,    // report_type (already text from the API)
    val rawDate: String        // DD/MM/YYYY
) {
    /** yyyyMMdd for sorting; "" when the date is missing/invalid (sorts last). */
    val sortKey: String
        get() {
            val parts = rawDate.trim().split("/")
            return if (parts.size == 3) parts[2] + parts[1].padStart(2, '0') + parts[0].padStart(2, '0') else ""
        }
}

/** report_type labels sent by the APIs (used for the four count tiles). */
object OneViewWellbeingReportType {
    const val POSITIVE_BEHAVIOUR = "Positive Behaviour"
    const val ACCOMPLISHMENTS = "Accomplishments"
    const val NEGATIVE_INCIDENT = "Negative Incident"
    const val INDISCIPLINARY_ACTIVITY = "Indisciplinary Activity"
}
