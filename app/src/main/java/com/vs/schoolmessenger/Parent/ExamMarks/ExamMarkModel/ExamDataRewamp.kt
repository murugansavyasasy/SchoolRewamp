package com.vs.schoolmessenger.Parent.ExamMarks.ExamMarkModel
data class ExamDataRewamp(
    val report_id: Int,
    val mark_sent: Boolean,
    val report_sent: Boolean,
    var mark_viewed: Boolean,
    var report_viewed: Boolean,
    val reportName: String?,
    val type: String?
)

//data class ExamData(
//    val id: String,
//    val name: String,
//    val mark_id: String,
//    val is_unread: Boolean
//)

