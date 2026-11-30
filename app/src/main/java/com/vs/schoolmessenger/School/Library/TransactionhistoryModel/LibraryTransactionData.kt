package com.vs.schoolmessenger.School.Library.TransactionhistoryModel

import com.google.gson.annotations.SerializedName

data class LibraryTransactionData(

    @SerializedName("issue_id")
    val issueId: String? = null,

    @SerializedName("book_id")
    val bookId: String? = null,

    @SerializedName("book_no")
    val bookNo: String? = null,

    @SerializedName("book_name")
    val bookName: String? = null,

    @SerializedName("author")
    val author: String? = null,

    @SerializedName("barcode_number")
    val barcodeNumber: String? = null,

    @SerializedName("created_on")
    val createdOn: String? = null,

    @SerializedName("adm_no_emp_id")
    val admNoEmpId: String? = null,

    @SerializedName("issued_to")
    val issuedTo: String? = null,

    /** "Student", "Staff" or "" */
    @SerializedName("issued_to_type")
    val issuedToType: String? = null,

    @SerializedName("student_name")
    val studentName: String? = null,

    @SerializedName("class_name")
    val className: String? = null,

    @SerializedName("section_name")
    val sectionName: String? = null,

    @SerializedName("issued_on")
    val issuedOn: String? = null,      // dd-MM-yyyy

    @SerializedName("due_date")
    val dueDate: String? = null,       // dd-MM-yyyy

    @SerializedName("return_date")
    val returnDate: String? = null,    // dd-MM-yyyy or "--"

    @SerializedName("renew_date")
    val renewDate: String? = null,     // dd-MM-yyyy or "--"

    /** "Lost", "Returned", "Renewed" or "--" */
    @SerializedName("status")
    val status: String? = null,

    @SerializedName("remarks")
    val remarks: String? = null
)
