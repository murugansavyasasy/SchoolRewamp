package com.vs.schoolmessenger.School.PrincipalRequest.Model.RequestList

// "summary": counts for the tabs (total / pending) and the type chips (by_type)
data class PrincipalRequestSummary(
    val total: Int?,
    val pending: Int?,
    // Keyed by request_type (STUDENT_LEAVE, STAFF_LEAVE, PARENT_CONCERN, ... new types later)
    val by_type: Map<String, PrincipalRequestTypeCount>?
)

data class PrincipalRequestTypeCount(
    val total: Int?,
    val pending: Int?
)
