package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Hostel

// GET api/student-one-view-report/hostel
// hostel_name "" = no room allocated (screen shows an empty state).
// Amounts arrive already formatted by the backend (e.g. "₹6,000.00").
data class OneViewHostelResponse(
    val status: Boolean,
    val message: String?,
    val data: List<OneViewHostelData>?
)

data class OneViewHostelData(
    val hostel_name: String?,
    val floor_name: String?,
    val room_no: String?,
    val bed_no: String?,
    val room_type: String?,
    val mess_type: String?,
    val total_fee_amount: String?,
    val total_paid_amount: String?,
    val total_pending_amount: String?,
    val total_discount_amount: String?
)
