package com.vs.schoolmessenger.School.LeaveRequests

import android.app.Activity
import android.app.Dialog
import android.view.View
import android.view.animation.OvershootInterpolator
import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.showAsScSheet
import com.vs.schoolmessenger.databinding.ItemLeaveDayDoneBinding
import com.vs.schoolmessenger.databinding.SheetLeaveConfirmBinding
import com.vs.schoolmessenger.databinding.SheetLeaveDoneBinding

/** The question before a leave application is decided or cancelled, and the result. */
object LeaveSheets {

    private const val MAX_DONE_DAYS = 6 // one row on a small phone
    private const val POP_MILLIS = 380L
    private const val FIRST_POP_MILLIS = 120L
    private const val NEXT_POP_MILLIS = 70L
    private const val POP_FROM = 0.6f

    fun confirm(activity: Activity, leave: LeaveApplication, isApprove: Boolean, onYes: () -> Unit) {
        val dialog = Dialog(activity, R.style.ScPickerSheet)
        val sheet = SheetLeaveConfirmBinding.inflate(activity.layoutInflater)
        sheet.imgDecision.setImageResource(
            if (isApprove) R.drawable.ic_sc_check_circle_duo else R.drawable.ic_sc_x_circle_duo
        )
        sheet.imgDecision.softenWith(if (isApprove) LeaveTab.APPROVED.soft else LeaveTab.REJECTED.soft)
        sheet.lblQuestion.setText(
            if (isApprove) R.string.Are_you_sure_you_want_to_approve_this_request
            else R.string.Are_you_sure_you_want_to_reject_this_request
        )
        sheet.application.show(leave, LeaveDayLook.CONFIRM)
        sheet.application.pill.showType(leave.type)
        sheet.btnYes.setText(if (isApprove) R.string.sc_leave_yes_approve else R.string.sc_leave_yes_reject)
        sheet.btnYes.setBackgroundResource(if (isApprove) R.drawable.sc_btn_success else R.drawable.sc_btn_danger)
        sheet.btnCancel.setOnClickListener { dialog.dismiss() }
        sheet.btnYes.setOnClickListener {
            if (dialog.isShowing) { // a second tap must not send it twice
                dialog.dismiss()
                onYes()
            }
        }
        dialog.showAsScSheet(activity, sheet.root)
    }

    /** The answer of the API to a decision: the success sheet, or what went wrong. */
    fun answer(activity: Activity, leave: LeaveApplication, isApprove: Boolean, isDone: Boolean, message: String?) {
        if (isDone) done(activity, leave, isApprove, message.orEmpty())
        else Constant.showDataValidation(
            activity.getString(R.string.fail),
            message ?: activity.getString(R.string.Something_went_wrong_Please_try_again),
            activity
        )
    }

    private fun done(activity: Activity, leave: LeaveApplication, isApprove: Boolean, message: String) {
        val dialog = Dialog(activity, R.style.ScPickerSheet)
        val sheet = SheetLeaveDoneBinding.inflate(activity.layoutInflater)
        sheet.lblDoneMessage.text = message.ifBlank {
            activity.getString(if (isApprove) R.string.sc_leave_approved else R.string.sc_leave_rejected)
        }
        sheet.btnOk.setOnClickListener { dialog.dismiss() }

        val look = if (isApprove) LeaveDayLook.APPROVED else LeaveDayLook.REJECTED
        val days = LeaveDays.between(leave.from, leave.to, MAX_DONE_DAYS, ScPickerSheet.localeOf(activity))
        val tiles: List<LeaveDay?> = if (days.hidden > 0) days.shown + null else days.shown
        tiles.forEachIndexed { index, day ->
            val tile = ItemLeaveDayDoneBinding.inflate(activity.layoutInflater, sheet.lytDoneDays, true)
            tile.day.show(day, days.hidden, look)
            tile.viewStrike.isVisible = !isApprove
            tile.imgDone.isActivated = isApprove
            tile.imgDone.setImageResource(if (isApprove) R.drawable.ic_sc_check_bold else R.drawable.ic_sc_x_bold)
            tile.root.popIn(index)
        }
        dialog.showAsScSheet(activity, sheet.root)
    }

    fun askToCancel(activity: Activity, onYes: () -> Unit) = HomeworkPopups.show(activity) { popup, dialog ->
        EventPopups.showSign(popup, R.drawable.ic_sc_trash, R.color.sc_danger)
        popup.lblPopupTitle.setText(R.string.sc_lv_cancel_request)
        popup.lblPopupText.setText(R.string.are_you_sure_you_want_to_cancel_leave_request)
        popup.btnPopupCancel.setText(R.string.no)
        popup.btnPopupCancel.setOnClickListener { dialog.dismiss() }
        popup.btnPopupYes.setOnClickListener {
            dialog.dismiss()
            onYes()
        }
    }

    fun cancelled(activity: Activity, message: String?) =
        HomeworkPopups.success(activity, message.orEmpty(), { EventPopups.showSign(it, R.drawable.ic_sc_trash) }) {}

    private fun View.popIn(index: Int) {
        alpha = 0f
        scaleX = POP_FROM
        scaleY = POP_FROM
        animate().alpha(1f).scaleX(1f).scaleY(1f)
            .setStartDelay(FIRST_POP_MILLIS + index * NEXT_POP_MILLIS)
            .setDuration(POP_MILLIS)
            .setInterpolator(OvershootInterpolator())
            .start()
    }
}
