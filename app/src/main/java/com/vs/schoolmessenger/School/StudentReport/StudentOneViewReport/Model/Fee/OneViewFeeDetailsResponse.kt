package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee

// GET admin/api/student-one-view-report/fee-details
// All money fields arrive already formatted for the country (country_id) — shown as received.
// pending_status: "1" = Paid, "0" = Unpaid. "Not assigned" when amount is 0 or pending_amount is empty.
data class OneViewFeeDetailsResponse(
    val status: Boolean,
    val message: String?,
    val data: List<OneViewFeeDetailsData>?
)

data class OneViewFeeDetailsData(
    val total_fee_amount: String?,
    val total_paid_amount: String?,
    val total_pending_amount: String?,
    val total_discount_amount: String?,
    val paid_percentage: String?,
    val fees: List<OneViewFeeItem>?
)

data class OneViewFeeItem(
    val fee_name: String?,
    val fee_group_type_name: String?,
    val amount: String?,
    val student_paid: String?,
    val discount_given: String?,
    val pending_amount: String?,
    val pending_status: String?,
    val paid_details: List<OneViewFeePaidDetail>?,
    val carry_over_fee: List<OneViewCarryOverFee>?     // [] when nothing was carried over
)

// Fee carried over from the previous year (names may arrive HTML-escaped: "Term &amp; Other")
data class OneViewCarryOverFee(
    val fee_name: String?,
    val fee_group_type_name: String?,
    val paid_amount: String?
)

data class OneViewFeePaidDetail(
    val paid_date: String?,          // DD/MM/YYYY
    val amount_given: String?,
    val paid_amount: String?,
    val discount_amount: String?,
    val pending_amount: String?
)
