package com.vs.schoolmessenger.School.SchoolRaiseConcern

import com.vs.schoolmessenger.Parent.LSRW.Model.FilePath
import com.vs.schoolmessenger.Parent.LSRW.toFileItems
import com.vs.schoolmessenger.Parent.RaiseConcern.ParentConcernlistModel.ConcernFile
import com.vs.schoolmessenger.Parent.RaiseConcern.ParentConcernlistModel.ParentConcern
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem

/** A concern of a parent as the pages show it. */
data class Concern(
    val id: String,
    val studentId: String,
    val studentName: String,
    /** "III - A" */
    val className: String,
    val type: String,
    val description: String,
    val status: String,
    val raisedOn: String,
    val files: List<FileItem>,
    val acknowledgement: ConcernStep?,
    val action: ConcernStep?,
    /** The API decides what the person who is signed in may do. */
    val buttons: Set<ConcernButton>
) {
    private val searchText = listOf(studentName, className, type, description, status, raisedOn).joinToString(" ")

    fun matches(words: List<String>) = words.all { searchText.contains(it, ignoreCase = true) }
}

/** What can be done with a concern. */
enum class ConcernButton { ACKNOWLEDGE, TAKE_ACTION, DELETE }

/** What the school did about a concern: acknowledged it, or took an action. */
data class ConcernStep(val by: String, val on: String, val text: String, val files: List<FileItem>)

// Gson leaves a field null when the API does not send it
fun ParentConcern.asConcern() = Concern(
    id = id.orEmpty(),
    studentId = student_id.orEmpty(),
    studentName = student_name.orEmpty().trim(),
    className = listOf(class_name, section_name).filterNot { it.isNullOrBlank() }.joinToString(" - "),
    type = type_name.orEmpty().trim(),
    description = description.orEmpty().trim(),
    status = status.orEmpty().trim(),
    raisedOn = concernTime(raised_on),
    files = file_path.asFileItems(),
    acknowledgement = stepOf(acknowledged_by, acknowledged_on, acknowledgement),
    action = stepOf(action_taken_by, action_taken_on, action_taken, action_file_path),
    buttons = setOfNotNull(
        ConcernButton.ACKNOWLEDGE.takeIf { is_acknowledged },
        ConcernButton.TAKE_ACTION.takeIf { is_action },
        ConcernButton.DELETE.takeIf { can_delete }
    )
)

/** Null while nothing is known about it. */
private fun stepOf(by: String?, on: String?, text: String?, files: List<ConcernFile>? = null): ConcernStep? {
    val step = ConcernStep(by.orEmpty().trim(), concernTime(on), text.orEmpty().trim(), files.asFileItems())
    return step.takeIf { it.by.isNotEmpty() || it.on.isNotEmpty() || it.text.isNotEmpty() }
}

private fun List<ConcernFile>?.asFileItems() = orEmpty().map { FilePath(it.url, it.type) }.toFileItems()

/** "22-08-2026 10:22 AM" as "22 Aug 2026, 10:22 AM". */
private fun concernTime(sent: String?): String {
    val text = sent.orEmpty().trim()
    val day = Constant.convertDateTimeFormat(text.substringBefore(' '))
    return if (' ' in text) "$day, ${text.substringAfter(' ')}" else day
}
