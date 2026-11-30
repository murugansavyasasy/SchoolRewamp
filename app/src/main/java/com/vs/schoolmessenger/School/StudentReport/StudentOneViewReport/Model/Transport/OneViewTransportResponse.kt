package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Transport

// GET api/student-one-view-report/transport
// Amounts arrive already formatted by the backend (e.g. "₹1,000.00").
data class OneViewTransportResponse(
    val status: Boolean,
    val message: String?,
    val data: List<OneViewTransportData>?
)

data class OneViewTransportData(
    val route_name: String?,
    val stop_name: String?,
    val route_fee_type_name: String?,
    val month_given: String?,              // "June, July" → shown as one chip per month
    val total_fee_amount: String?,
    val total_paid_amount: String?,
    val total_pending_amount: String?,
    val total_discount_amount: String?
)
