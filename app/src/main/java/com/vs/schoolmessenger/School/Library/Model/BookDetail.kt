package com.vs.schoolmessenger.School.Library.Model

data class BookDetail (
    val book_name: String? = null,
    val book_id: String? = null,
    val book_ref: String? = null,
    val validity_date: String? = null,   // dd-MM-yyyy
    val issued_on: String? = null,       // dd-MM-yyyy
    val due_days: Int? = null,
    val category_name: String? = null,
    val author: String? = null,
    val publisher: String? = null,
    val shelf_number: String? = null,
    val edition: String? = null,
    val book_cost: String? = null,
    val classification: String? = null,
    val language_name: String? = null
)
