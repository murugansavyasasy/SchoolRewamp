package com.vs.schoolmessenger.School.Library.Model

data class IssuedBookData (
    val staff_id: String? = null,
    val empid: String? = null,
    val staff_name: String? = null,
    val class_name: String? = null,
    val section_name: String? = null,
    val no_of_books: Int? = null,
    val book_details: List<BookDetail>? = null
)
