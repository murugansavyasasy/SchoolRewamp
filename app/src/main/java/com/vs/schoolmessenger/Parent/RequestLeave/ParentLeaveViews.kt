package com.vs.schoolmessenger.Parent.RequestLeave

import androidx.annotation.StringRes
import androidx.core.text.bold
import androidx.core.text.buildSpannedString
import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.LeaveRequests.LeaveApplication
import com.vs.schoolmessenger.School.LeaveRequests.LeaveTab
import com.vs.schoolmessenger.School.LeaveRequests.colourWith
import com.vs.schoolmessenger.School.LeaveRequests.softenWith
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.databinding.ItemParentLeaveBinding
import com.vs.schoolmessenger.databinding.LayoutLeaveDatesBinding
import com.vs.schoolmessenger.databinding.LayoutLeaveNoneBinding

/** "17 Sep 2026 — 3 days application — 19 Sep 2026" */
fun LayoutLeaveDatesBinding.show(from: String, to: String, days: String) {
    lblFrom.text = Constant.convertDateTimeFormat(from)
    lblTo.text = Constant.convertDateTimeFormat(to)
    lblDays.isVisible = days.isNotEmpty()
    lblDays.text =
        root.context.getString(if (days == Constant.one) R.string.sc_leave_one_day else R.string.sc_leave_days, days)
    if (root.context.isLargeText) {
        root.stackOnLargeText()
        listOf(viewLineBefore, viewLineAfter).forEach { it.isVisible = false }
    }
}

/** One application; [onMore] is null when nothing can be done with it. */
fun ItemParentLeaveBinding.show(leave: LeaveApplication, onMore: (() -> Unit)?) {
    root.background = null // it can still have the mark of a notification
    dates.show(leave.from, leave.to, leave.days)
    lblReason.text = buildSpannedString {
        bold { append(leave.type) }
        if (leave.type.isNotEmpty() && leave.reason.isNotEmpty()) append("\n")
        append(leave.reason)
    }
    showStatus(leave)
    imgMore.isVisible = onMore != null
    imgMore.setOnClickListener { onMore?.invoke() }
    lytDetails.stackOnLargeText()
}

/** A status this app does not know is shown as the API sends it. */
private fun ItemParentLeaveBinding.showStatus(leave: LeaveApplication) {
    val tab = leave.tab
    @StringRes val name = if (tab == LeaveTab.WAITING) R.string.awaiting else tab?.label
    lblStatus.text = name?.let(root.context::getString) ?: leave.status
    lblStatus.isVisible = lblStatus.text.isNotBlank()
    lblStatus.softenWith(tab?.soft ?: R.color.lib_soft_box)
    lblStatus.colourWith(tab?.strong ?: R.color.sc_ink_secondary)
    if (tab == LeaveTab.WAITING) lblStatus.showStartIcon(tab.icon, tab.strong, R.dimen.fourteen)
    else lblStatus.setCompoundDrawablesRelative(null, null, null, null)
}

/** [onTryAgain] is for when the server gave no answer. */
fun LayoutLeaveNoneBinding.show(message: String, onTryAgain: (() -> Unit)? = null) {
    lblNone.text = message
    btnTryAgain.isVisible = onTryAgain != null
    btnTryAgain.setOnClickListener { onTryAgain?.invoke() }
    root.isVisible = true
}
