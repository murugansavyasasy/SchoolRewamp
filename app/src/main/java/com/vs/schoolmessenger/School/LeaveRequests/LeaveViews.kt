package com.vs.schoolmessenger.School.LeaveRequests

import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.google.android.flexbox.FlexboxLayout
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.LeaveRequests.Model.LeaveData
import com.vs.schoolmessenger.School.Library.LibUtils
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.databinding.ItemLeaveDayBinding
import com.vs.schoolmessenger.databinding.ItemLeavePillBinding
import com.vs.schoolmessenger.databinding.LeaveApplicationBinding

/** Colours of the day strip. */
enum class LeaveDayLook(@ColorRes val soft: Int, @ColorRes val strong: Int) {
    WAITING(R.color.sc_primary_soft, R.color.sc_primary_strong),
    APPROVED(R.color.one_view_approved_bg, R.color.one_view_approved_text),
    REJECTED(R.color.lib_soft_box, R.color.sc_ink_secondary),
    CONFIRM(R.color.white, R.color.sc_primary_strong);

    companion object {
        fun of(tab: LeaveTab?) = when (tab) {
            LeaveTab.APPROVED -> APPROVED
            LeaveTab.REJECTED -> REJECTED
            else -> WAITING
        }
    }
}

private const val MAX_DAYS = 31

fun View.softenWith(@ColorRes color: Int) {
    backgroundTintList = ContextCompat.getColorStateList(context, color)
}

fun ImageView.tintWith(@ColorRes color: Int) {
    imageTintList = ContextCompat.getColorStateList(context, color)
}

fun TextView.colourWith(@ColorRes color: Int) = setTextColor(ContextCompat.getColor(context, color))

/** Student, number of days, dates and the day strip. The pill is filled by the caller. */
fun LeaveApplicationBinding.show(leave: LeaveData, look: LeaveDayLook) {
    val context = root.context
    val name = leave.student_name.orEmpty().trim()
    val isPink = (name.firstOrNull()?.code ?: 0) % 2 == 0 // two colours, so neighbours are easier to tell apart
    // "Sathish G" is SG, "Lakshmi" is LA
    lblInitials.text = if (name.contains(" ")) LibUtils.initials(name) else Constant.getNameInitials(name)
    lblInitials.softenWith(if (isPink) R.color.sc_leave_sick_bg else R.color.sc_primary_soft)
    lblInitials.colourWith(if (isPink) R.color.sc_leave_sick else R.color.sc_primary_strong)
    lblStudentName.text = name

    val days = leave.no_of_days.orEmpty().trim()
    lblNoOfDays.isVisible = days.isNotEmpty()
    lblNoOfDays.text = context.getString(
        if (days == Constant.one) R.string.sc_leave_one_day else R.string.sc_leave_days, days
    )

    val dates = listOf<String?>(leave.leave_from, leave.leave_to)
        .map { Constant.convertDateTimeFormat(it.orEmpty()) }
        .filter { it.isNotBlank() }
    lblDates.isVisible = dates.isNotEmpty()
    lblDates.text = if (dates.size == 2) context.getString(R.string.sc_leave_dates, dates[0], dates[1])
    else dates.firstOrNull()
    lytDays.showDays(leave, look)
}

/** Reuses the day views that are already there, so the list keeps scrolling smoothly. */
private fun FlexboxLayout.showDays(leave: LeaveData, look: LeaveDayLook) {
    val days = LeaveDays.between(
        leave.leave_from.orEmpty(), leave.leave_to.orEmpty(), MAX_DAYS, ScPickerSheet.localeOf(context)
    )
    val tiles = days.shown.size + if (days.hidden > 0) 1 else 0
    while (childCount < tiles) ItemLeaveDayBinding.inflate(LayoutInflater.from(context), this, true)
    for (index in 0 until childCount) {
        val tile = getChildAt(index)
        tile.isVisible = index < tiles
        if (index < tiles) ItemLeaveDayBinding.bind(tile).show(days.shown.getOrNull(index), days.hidden, look)
    }
}

/** One day, or "+n" for the [hidden] rest when [day] is null. */
fun ItemLeaveDayBinding.show(day: LeaveDay?, hidden: Int, look: LeaveDayLook) {
    root.softenWith(look.soft)
    lblWeekday.isVisible = day != null
    lblWeekday.text = day?.weekday
    lblWeekday.colourWith(if (day?.isSunday == true) R.color.sc_danger else R.color.sc_ink_secondary)
    lblDay.text = day?.number?.toString() ?: root.context.getString(R.string.sc_leave_more_days, hidden.toString())
    lblDay.colourWith(if (day?.isSunday == true) R.color.sc_danger else look.strong)
}

fun ItemLeavePillBinding.show(text: String, @DrawableRes icon: Int?, @ColorRes strong: Int, @ColorRes soft: Int) {
    root.isVisible = text.isNotBlank()
    root.softenWith(soft)
    lblPill.text = text
    lblPill.colourWith(strong)
    imgPill.isVisible = icon != null
    icon?.let(imgPill::setImageResource)
    imgPill.tintWith(strong)
}

/** The leave type exactly as the API names it; types without a picture of their own get a calendar. */
fun ItemLeavePillBinding.showType(leave: LeaveData) {
    val type = leave.leave_type.orEmpty().trim()
    when {
        type.contains("sick", ignoreCase = true) ->
            show(type, R.drawable.ic_sc_thermometer_bold, R.color.sc_leave_sick, R.color.sc_leave_sick_bg)
        type.contains("casual", ignoreCase = true) ->
            show(type, R.drawable.ic_sc_sun_bold, R.color.one_view_waiting_text, R.color.one_view_waiting_bg)
        else ->
            show(type, R.drawable.ic_sc_pt_cal_dots_bold, R.color.sc_primary_strong, R.color.sc_primary_soft)
    }
}

/** Approved or Rejected; nothing while waiting; a status this page does not know is shown as the API sends it. */
fun ItemLeavePillBinding.showStatus(status: String, tab: LeaveTab?) {
    when (tab) {
        LeaveTab.APPROVED ->
            show(root.context.getString(tab.label), R.drawable.ic_sc_check_bold, tab.strong, tab.soft)
        LeaveTab.REJECTED ->
            show(root.context.getString(tab.label), R.drawable.ic_sc_x_bold, tab.strong, tab.soft)
        LeaveTab.WAITING -> root.isVisible = false
        else -> show(status, null, R.color.sc_ink_secondary, R.color.lib_soft_box)
    }
}
