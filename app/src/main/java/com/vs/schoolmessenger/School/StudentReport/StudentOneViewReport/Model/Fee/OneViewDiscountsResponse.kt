package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee

// GET admin/api/student-one-view-report/discounts
// Shape taken from the design sample (data[0].count + data[0].discounts).
data class OneViewDiscountsResponse(
    val status: Boolean,
    val message: String?,
    val data: List<OneViewDiscountsData>?
)

data class OneViewDiscountsData(
    val count: String?,
    val discounts: List<OneViewDiscountItem>?
)

data class OneViewDiscountItem(
    val discount_type: String?,
    val fee_name: String?,
    val fee_group_type_name: String?,
    val discount_amount: String?,
    val created_date: String?        // DD/MM/YYYY
)
