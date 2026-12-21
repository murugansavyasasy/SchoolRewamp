package com.vs.schoolmessenger.School.PrincipalRequest.Model.RequestList

// One month group of the list, e.g. "December 2026"
data class PrincipalRequestMonth(
    val month: String?,
    val details: List<PrincipalRequestItem>?
)
