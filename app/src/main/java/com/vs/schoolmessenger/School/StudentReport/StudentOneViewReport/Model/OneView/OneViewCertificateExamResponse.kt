package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.OneView

// GET api/student-one-view-report/certificate-exam-summary
data class OneViewCertificateExamResponse(
    val status: Boolean,
    val message: String?,
    val data: List<OneViewCertificateExamData>?
)

data class OneViewCertificateExamData(
    val certificate_count: String?,
    val certificates: List<OneViewCertificateData>?,
    val exam_name: String?,
    val exam_total: String?
)

data class OneViewCertificateData(
    val certificate_type: String?,
    val certificate_name: String?,
    val count: String?
)
