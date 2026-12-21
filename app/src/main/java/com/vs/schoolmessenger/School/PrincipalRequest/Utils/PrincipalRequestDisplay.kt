package com.vs.schoolmessenger.School.PrincipalRequest.Utils

import android.content.Context
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.PrincipalRequest.Model.Details.ParentConcernDetails
import com.vs.schoolmessenger.School.PrincipalRequest.Model.RequestList.PrincipalRequestItem
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestKeys as K

// Student leave and staff leave send the same things under different names; read both the same way.
data class LeaveInfo(
    val appliedOn: String?,
    val from: String?,
    val to: String?,
    val fromSession: String?,
    val toSession: String?,
    val noOfDays: String?,
    val leaveType: String?,
    val reason: String?,
    val approvedBy: String?,
    val updatedOn: String?
)

// What a request card shows (list card, dialog, action taken summary)
data class RequestCardInfo(
    val type: PrincipalRequestStyle.TypeStyle,
    val typeLabel: String,
    val onShort: String,
    val by: String,
    val pill: String,
    val meta: String,
    val isLeave: Boolean,
    val primary: String,
    val secondary: String,
    val text: String,
    val note: String,
    @DrawableRes val noteIcon: Int,
    @ColorRes val noteColor: Int,
    val actions: List<String>
)

object PrincipalRequestDisplay {

    fun leave(item: PrincipalRequestItem): LeaveInfo? = when (item.request_type) {
        K.TYPE_STUDENT_LEAVE -> item.studentLeave()?.let {
            LeaveInfo(
                it.applied_on, it.leave_from, it.leave_to, it.from_session, it.to_session,
                it.no_of_days, it.leave_type, it.reason, it.approved_by, it.updated_on
            )
        }

        K.TYPE_STAFF_LEAVE -> item.staffLeave()?.let {
            LeaveInfo(
                it.applied_on, it.from_date, it.to_date, it.from_session, it.to_session,
                it.no_of_days, it.leave_type, it.reason, it.approved_by, it.updated_on
            )
        }

        else -> null
    }

    fun concern(item: PrincipalRequestItem): ParentConcernDetails? =
        if (item.request_type == K.TYPE_PARENT_CONCERN) item.parentConcern() else null

    // "3 days · Casual Leave"
    fun daysAndType(context: Context, leave: LeaveInfo): String =
        listOf(PrincipalRequestFormat.days(context, leave.noOfDays), leave.leaveType.orEmpty())
            .filter { it.isNotBlank() }.joinToString(" · ")

    fun leaveRange(context: Context, leave: LeaveInfo): String =
        PrincipalRequestFormat.range(context, leave.from, leave.to, leave.fromSession, leave.toSession)

    fun card(context: Context, item: PrincipalRequestItem): RequestCardInfo {
        val type = PrincipalRequestStyle.type(item.request_type)
        val leave = leave(item)
        val concern = concern(item)
        val isLeave = leave != null

        val primary: String
        val secondary: String
        val text: String
        if (leave != null) {
            primary = leaveRange(context, leave)
            secondary = daysAndType(context, leave)
            text = leave.reason.orEmpty().trim()
        } else {
            primary = concern?.type_name ?: item.sub_title.orEmpty()
            val files = concern?.file_path.orEmpty().size
            secondary = if (files > 0) PrincipalRequestFormat.attachments(context, files) else ""
            text = concern?.description.orEmpty().trim()
        }

        // Decision line under the text, from the request_details of the request
        var note = ""
        var noteIcon = R.drawable.ic_pr_check
        var noteColor = R.color.pr_approved_fg
        when (item.status_key) {
            K.KEY_APPROVED -> if (leave != null) {
                note = joinNote(context.getString(R.string.pr_approved_by, leave.approvedBy.orEmpty()), leave.updatedOn)
            }

            K.KEY_REJECTED -> if (leave != null) {
                note = joinNote(context.getString(R.string.pr_rejected_by, leave.approvedBy.orEmpty()), leave.updatedOn)
                noteIcon = R.drawable.ic_pr_close
                noteColor = R.color.pr_rejected_fg
            }

            K.KEY_ACKNOWLEDGED -> if (concern != null) {
                note = joinNote(
                    context.getString(R.string.pr_acknowledged_by, concern.acknowledged_by.orEmpty()),
                    concern.acknowledged_on
                )
                noteIcon = R.drawable.ic_pr_eye
                noteColor = R.color.pr_ack_fg
            }

            K.KEY_ACTION_TAKEN -> if (concern != null) {
                note = joinNote(
                    context.getString(R.string.pr_action_taken_by, concern.action_taken_by.orEmpty()),
                    concern.action_taken_on
                )
            }
        }

        return RequestCardInfo(
            type = type,
            typeLabel = item.request_type_label ?: context.getString(type.label),
            onShort = PrincipalRequestFormat.date(item.requested_on, withYear = false),
            by = item.requested_by.orEmpty(),
            pill = PrincipalRequestStyle.statusLabel(context, item.status_key, item.status),
            meta = item.sub_title.orEmpty(),
            isLeave = isLeave,
            primary = primary,
            secondary = secondary,
            text = text,
            note = note,
            noteIcon = noteIcon,
            noteColor = noteColor,
            actions = PrincipalRequestStyle.sortedActions(item.actions)
        )
    }

    private fun joinNote(who: String, on: String?): String {
        val date = PrincipalRequestFormat.date(on)
        return if (date.isBlank()) who else "$who · $date"
    }
}
