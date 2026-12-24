package com.vs.schoolmessenger.School.FeePendingReport.FeePendingReportModel

/** One fee category, or one class in the class wise report. */
data class FeePendingItem(
    val category: String?,
    val total: String?,
    val pending_data: List<FeePendingData>?
)
