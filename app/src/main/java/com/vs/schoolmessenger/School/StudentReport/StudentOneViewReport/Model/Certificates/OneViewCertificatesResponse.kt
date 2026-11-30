package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Certificates

// GET api/student-one-view-report/certificates
data class OneViewCertificatesResponse(
    val status: Boolean,
    val message: String?,
    val data: List<OneViewCertificatesData>?
)

data class OneViewCertificatesData(
    val count: String?,
    val certificates: List<OneViewCertificateItem>?
)

data class OneViewCertificateItem(
    val certificate_type: String?,
    val certificate_name: String?,
    val created_date: String?,            // DD/MM/YYYY
    val certificate_url: String?,         // "" = no file yet
    // Not sent by the API yet. When it comes it uses the project's file types
    // (PDF, IMAGE, ...); until then it stays null and the viewer opens the file as PDF.
    val certificate_format_type: String?
)

/** Certificates grouped by the year of created_date, in API order (design). */
data class OneViewCertificateYearGroup(
    val year: String,
    val certificates: List<OneViewCertificateItem>
)
