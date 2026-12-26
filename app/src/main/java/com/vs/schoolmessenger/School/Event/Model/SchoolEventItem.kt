package com.vs.schoolmessenger.School.Event.Model

import com.vs.schoolmessenger.Parent.EventsHolidays.EventActivty.RewampModelEvent.FilePath

/** One event of the report. Texts and files are nullable: Gson leaves what the API does not send as null. */
data class SchoolEventItem(
    val id: String?,
    val title: String?,
    val category: String?,
    val description: String?,
    val date: String?,
    val time: String?,
    val venue: String?,
    val sent_by: String?,
    val iframe: String?,
    val file_size: String?,
    val thumbnail: String?,
    val can_edit: Boolean,
    val can_delete: Boolean,
    val file_path: List<FilePath>?
)
