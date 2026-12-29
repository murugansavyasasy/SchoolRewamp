package com.vs.schoolmessenger.Parent.InteractionWithStaff.Model

/** A teacher of one subject. Gson leaves a text null when the API does not send it. */
data class Staff(
    val id: String?,
    val name: String?,
    val subject_id: String?,
    val subject_name: String?,
    val is_assigned: Boolean,
    val is_class_teacher: Boolean,
    val unread_count: String?,
    val last_msg_time: String?,
    val last_msg: String?,
    val is_blocked: Boolean,
    val blocked_on: String?,
    val reason: String?,
    val section_name: String?
) {
    val hasUnread: Boolean
        get() = (unread_count?.toIntOrNull() ?: 0) > 0
}
