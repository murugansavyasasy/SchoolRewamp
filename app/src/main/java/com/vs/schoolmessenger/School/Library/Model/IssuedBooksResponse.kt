package com.vs.schoolmessenger.School.Library.Model

data class IssuedBooksResponse (
    val status: Boolean = false,
    val message: String? = null,
    val data: List<IssuedBookData>? = null
)
