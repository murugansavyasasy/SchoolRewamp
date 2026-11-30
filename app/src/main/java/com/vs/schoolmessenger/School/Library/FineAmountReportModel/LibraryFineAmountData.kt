package com.vs.schoolmessenger.School.Library.FineAmountReportModel

import com.google.gson.annotations.SerializedName

data class LibraryFineAmountData (
    @SerializedName("closure_id")
    val closureId: String? = null,

    @SerializedName("receipt_id")
    val receiptId: String? = null,

    @SerializedName("student_id")
    val studentId: String? = null,

    @SerializedName("staff_id")
    val staffId: String? = null,

    @SerializedName("adm_no_emp_id")
    val admNoEmpId: String? = null,

    @SerializedName("student_name")
    val studentName: String? = null,

    @SerializedName("staff_name")
    val staffName: String? = null,

    @SerializedName("class_name")
    val className: String? = null,

    @SerializedName("section_name")
    val sectionName: String? = null,

    @SerializedName("book_no")
    val bookNo: String? = null,

    @SerializedName("book_name")
    val bookName: String? = null,

    @SerializedName("barcode_number")
    val barcodeNumber: String? = null,

    @SerializedName("paid_date")
    val paidDate: String? = null,        // dd-MM-yyyy

    @SerializedName("fine_amount")
    val fineAmount: String? = null,      // already formatted, e.g. "₹1,000.00"

    @SerializedName("discount_amount")
    val discountAmount: String? = null   // already formatted, e.g. "₹170.00"
)
