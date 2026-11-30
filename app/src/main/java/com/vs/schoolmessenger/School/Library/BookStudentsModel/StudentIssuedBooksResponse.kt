package com.vs.schoolmessenger.School.Library.BookStudentsModel

data class StudentIssuedBooksResponse (
    val status: Boolean = false,
    val message: String? = null,
    val data: List<StudentIssuedBookData>? = null
)
