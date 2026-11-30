package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.OneView

// GET api/student-one-view-report/fee-summary
// Amounts arrive already formatted by the backend (e.g. "₹42,000.00").
data class OneViewFeeSummaryResponse(
    val status: Boolean,
    val message: String?,
    val data: List<OneViewFeeSummaryData>?
)

data class OneViewFeeSummaryData(
    val fee: OneViewFeeData?,
    val transport: OneViewTransportFeeData?,
    val hostel: OneViewHostelFeeData?
)

data class OneViewFeeData(
    val total_amount: String?,
    val paid_amount: String?,
    val pending_amount: String?,
    val discount_amount: String?,
    val paid_percentage: String?,
    val pending_percentage: String?,
    val discount_percentage: String?
)

data class OneViewTransportFeeData(
    val paid_amount: String?,
    val pending_amount: String?,
    val month_given: String?
)

data class OneViewHostelFeeData(
    val hostel_name: String?,
    val paid_amount: String?,
    val pending_amount: String?
)
