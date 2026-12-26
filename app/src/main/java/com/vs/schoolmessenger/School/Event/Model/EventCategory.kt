package com.vs.schoolmessenger.School.Event.Model

data class EventCategory(
    val id: Int,
    val name: String,
    val url: String? // its picture; empty or null when it has none
)
