package com.vs.schoolmessenger.School.LeaveRequests

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.Constant

/** Tabs of the leave page; [status] is the value the leave API sends, null for all applications. */
enum class LeaveTab(
    val status: String?,
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
    @ColorRes val strong: Int,
    @ColorRes val soft: Int,
    @StringRes val empty: Int
) {
    ALL(
        null, R.string.all, R.drawable.ic_sc_stack_bold,
        R.color.sc_primary_strong, R.color.sc_primary_soft, R.string.sc_leave_none
    ),
    APPROVED(
        Constant.approved, R.string.approved, R.drawable.ic_sc_lw_check_circle,
        R.color.one_view_approved_text, R.color.one_view_approved_bg, R.string.sc_leave_none_approved
    ),
    REJECTED(
        Constant.rejected, R.string.rejected, R.drawable.ic_sc_x_circle_bold,
        R.color.one_view_rejected_text, R.color.color_fdecea, R.string.sc_leave_none_rejected
    ),
    WAITING(
        Constant.waiting_for_approval, R.string.one_view_att_waiting, R.drawable.ic_sc_tp_hourglass,
        R.color.one_view_waiting_text, R.color.one_view_waiting_bg, R.string.sc_leave_none_waiting
    );

    fun holds(leaveStatus: String): Boolean = status == null || status.equals(leaveStatus, ignoreCase = true)

    companion object {
        /** The tab of one application, or null for a status this page does not know. */
        fun of(leaveStatus: String): LeaveTab? = values().firstOrNull { it != ALL && it.holds(leaveStatus) }
    }
}
