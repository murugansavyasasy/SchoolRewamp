package com.vs.schoolmessenger.School.InteractionWithStudent

import android.app.Activity
import android.app.Dialog
import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.InteractionWithStudent.Model.BlockApiResponse
import com.vs.schoolmessenger.School.InteractionWithStudent.Model.BlockedStudent
import com.vs.schoolmessenger.School.InteractionWithStudent.Response.BlockedStudentsResponse
import com.vs.schoolmessenger.School.PTM.Utils.PtmPopups
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.askReason
import com.vs.schoolmessenger.Utils.showAsScSheet
import com.vs.schoolmessenger.databinding.BlockInteractionStudentItemBinding
import com.vs.schoolmessenger.databinding.SheetPunchLocationsBinding

/** Bottom sheets to block a student and to unblock one again. */
object BlockedStudentsSheets {

    /** The blocked students of [answer], or why there are none. */
    fun list(activity: Activity, answer: BlockedStudentsResponse?, onUnblock: (BlockedStudent) -> Unit) {
        val students = answer?.takeIf { it.status }?.data.orEmpty()
        val dialog = Dialog(activity, R.style.ScPickerSheet)
        val sheet = SheetPunchLocationsBinding.inflate(activity.layoutInflater)
        sheet.lblSheetTitle.setText(R.string.sc_iw_blocked_students)
        sheet.imgSheetBack.setOnClickListener { dialog.dismiss() }
        sheet.lnrEmpty.isVisible = students.isEmpty()
        sheet.imgEmpty.setImageResource(R.drawable.ic_sc_users_three_duo)
        sheet.lblEmpty.text = when {
            answer == null -> activity.getString(R.string.something_went_wrong_please_try_again_later)
            answer.status || answer.message.isNullOrBlank() -> activity.getString(R.string.no_blocked_students_found)
            else -> answer.message
        }
        students.forEach { student ->
            val row = BlockInteractionStudentItemBinding.inflate(activity.layoutInflater, sheet.lnrLocations, true)
            row.show(student)
            row.btnUnblock.setOnClickListener {
                confirmUnblock(activity) {
                    dialog.dismiss()
                    onUnblock(student)
                }
            }
        }
        dialog.showAsScSheet(activity, sheet.root)
    }

    private fun BlockInteractionStudentItemBinding.show(student: BlockedStudent) {
        val context = root.context
        lblInitials.showInitials(student.name, student.id)
        lblStudent.text = student.name
        lblClass.text = listOf(student.class_name, student.section_name).filterNot { it.isNullOrBlank() }.joinToString(" - ")
        lblReason.isVisible = !student.reason.isNullOrBlank()
        lblReason.text = "${context.getString(R.string.reason)}: ${student.reason}"
        lblBlockedOn.isVisible = !student.blocked_on.isNullOrBlank()
        lblBlockedOn.text = "${context.getString(R.string.Blocked_on).trim()} ${Constant.formatChatDate(student.blocked_on.orEmpty())}"
    }

    fun confirmUnblock(activity: Activity, onYes: () -> Unit) = PtmPopups.confirm(
        activity, activity.getString(R.string.unblock_student),
        activity.getString(R.string.are_you_sure_you_want_to_unblock_this_student), onYes = onYes
    )

    fun askReason(activity: Activity, studentName: String, onBlock: (reason: String) -> Unit) =
        activity.askReason("${activity.getString(R.string.block)} $studentName", R.string.block, onReason = onBlock)

    /** What the API says after a student is blocked or unblocked. */
    fun showResult(activity: Activity, answer: BlockApiResponse?, onDone: () -> Unit = {}) {
        Constant.hideLoading(activity)
        if (answer?.status == true) HomeworkPopups.success(
            activity, answer.message?.ifBlank { null } ?: activity.getString(R.string.updated_successfully),
            decorate = { EventPopups.showSign(it, R.drawable.ic_sc_users_three_bold) }, onOk = onDone
        ) else EventPopups.failed(activity, answer?.message?.ifBlank { null }) {}
    }
}
