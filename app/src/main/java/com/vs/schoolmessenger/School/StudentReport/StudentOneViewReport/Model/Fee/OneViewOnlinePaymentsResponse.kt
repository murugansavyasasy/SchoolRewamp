package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee

// GET admin/api/student-one-view-report/online-payments
data class OneViewOnlinePaymentsResponse(
    val status: Boolean,
    val message: String?,
    val data: List<OneViewOnlinePaymentsData>?
)

data class OneViewOnlinePaymentsData(
    val payments: List<OneViewOnlinePayment>?
)

data class OneViewOnlinePayment(
    val receipt_no: String?,
    val receipt_date: String?,       // DD/MM/YYYY
    val receipt_amount: String?,
    val order_id: String?,
    val transaction_id: String?,     // "" = not sent by the gateway
    val provider: String?
)
