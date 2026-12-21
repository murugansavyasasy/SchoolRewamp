package com.vs.schoolmessenger.School.PrincipalRequest.Model.RequestList

// Response of admin/api/principal-request-list
data class PrincipalRequestResponse(
    val status: Boolean,
    val message: String?,
    val data: List<PrincipalRequestData>?
)

data class PrincipalRequestData(
    val summary: PrincipalRequestSummary?,
    val list: List<PrincipalRequestMonth>?
)
