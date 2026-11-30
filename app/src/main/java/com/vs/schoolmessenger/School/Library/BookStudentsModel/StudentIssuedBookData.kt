package com.vs.schoolmessenger.School.Library.BookStudentsModel

data class StudentIssuedBookData (
    val student_id: String? = null,
    val admission_no: String? = null,
    val student_name: String? = null,
    val class_name: String? = null,
    val section_name: String? = null,
    val no_of_books: Int? = null,
    val book_details: List<StudentBookDetail>? = null
)
