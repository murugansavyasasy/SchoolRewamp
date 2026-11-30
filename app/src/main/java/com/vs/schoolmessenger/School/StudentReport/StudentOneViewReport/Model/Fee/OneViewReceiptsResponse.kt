package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee

// GET admin/api/student-one-view-report/receipts (fee_category: 1 school, 2 transport, 3 hostel, empty = all)
// Shape taken from the design sample (data[0].receipts); invoice_path "" = no file.
data class OneViewReceiptsResponse(
    val status: Boolean,
    val message: String?,
    val data: List<OneViewReceiptsData>?
)

data class OneViewReceiptsData(
    val receipts: List<OneViewReceiptItem>?
)

data class OneViewReceiptItem(
    val id: String?,
    val invoice_no: String?,
    val invoice_date: String?,       // DD/MM/YYYY
    val paid_amount: String?,
    val invoice_path: String?,
    // Not sent yet. When it comes it uses the project's file types (PDF, IMAGE, ...);
    // until then it is null and the viewer opens the receipt as PDF.
    val invoice_document_type: String?
)
