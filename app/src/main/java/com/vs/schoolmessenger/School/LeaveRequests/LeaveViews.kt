package com.vs.schoolmessenger.School.LeaveRequests

import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.RecyclerView
import com.google.android.flexbox.FlexboxLayout
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Library.LibUtils
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.databinding.ItemLeaveDayBinding
import com.vs.schoolmessenger.databinding.ItemLeavePillBinding
import com.vs.schoolmessenger.databinding.LeaveApplicationBinding
import com.vs.schoolmessenger.databinding.LeaveRequestListItemBinding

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

/** What can be done with an application that waits: decide about it, or change the own one. */
enum class LeaveButtons(
    @StringRes val firstLabel: Int, @DrawableRes val firstIcon: Int,
    @StringRes val mainLabel: Int, @DrawableRes val mainIcon: Int, @DrawableRes val mainLook: Int
) {
    DECIDE(R.string.reject, R.drawable.ic_sc_x_bold, R.string.approve, R.drawable.ic_sc_check_bold, R.drawable.sc_btn_success),
    CHANGE(
        R.string.sc_lv_cancel_request, R.drawable.ic_sc_trash,
        R.string.sc_lv_edit_request, R.drawable.ic_sc_pencil_simple, R.drawable.sc_btn_primary
    )
}

private const val MAX_DAYS = 31

fun View.softenWith(@ColorRes color: Int) {
    backgroundTintList = ContextCompat.getColorStateList(context, color)
}

fun ImageView.tintWith(@ColorRes color: Int) {
    imageTintList = ContextCompat.getColorStateList(context, color)
}

/** Moves to the card at [position] and marks it for a moment; -1 when the list does not have it. */
fun RecyclerView.pointOut(position: Int) {
    if (position == -1) return
    scrollToPosition(position)
    post {
        val card = findViewHolderForAdapterPosition(position)?.itemView ?: return@post
        card.softenWith(R.color.light_yellow_5)
        card.postDelayed({ card.backgroundTintList = null }, Constant.TIME_OUT)
    }
}

fun TextView.colourWith(@ColorRes color: Int) = setTextColor(ContextCompat.getColor(context, color))

/** The whole card: the application, with its [buttons] while it waits or its status. */
fun LeaveRequestListItemBinding.show(
    leave: LeaveApplication,
    buttons: LeaveButtons,
    onButton: (LeaveApplication, Boolean) -> Unit,
    onOpen: ((LeaveApplication) -> Unit)?
) {
    application.show(leave, LeaveDayLook.of(leave.tab))
    if (leave.canDecide) application.pill.root.isVisible = false else application.pill.showStatus(leave)
    type.showType(leave.type)
    lytReason.isVisible = leave.reason.isNotEmpty()
    lblReason.text = leave.reason
    lytTypeReason.isVisible = leave.reason.isNotEmpty() || leave.type.isNotEmpty()
    lytDecide.isVisible = leave.canDecide
    lblFirst.setText(buttons.firstLabel)
    imgFirst.setImageResource(buttons.firstIcon)
    btnFirst.setOnClickListener { onButton(leave, false) }
    lblMain.setText(buttons.mainLabel)
    imgMain.setImageResource(buttons.mainIcon)
    btnMain.setBackgroundResource(buttons.mainLook)
    btnMain.setOnClickListener { onButton(leave, true) }
    lblDetails.isVisible = onOpen != null
    lblDetails.setOnClickListener { onOpen?.invoke(leave) }
    // the link brings its own room
    root.updatePadding(bottom = root.resources.getDimensionPixelSize(if (onOpen == null) R.dimen.fourteen else R.dimen.four))
}

/** "Sathish G" is SG, "Lakshmi" is LA */
fun TextView.showInitials(name: String) {
    val isPink = (name.firstOrNull()?.code ?: 0) % 2 == 0 // two colours, so neighbours are easier to tell apart
    text = if (name.contains(" ")) LibUtils.initials(name) else Constant.getNameInitials(name)
    softenWith(if (isPink) R.color.sc_leave_sick_bg else R.color.sc_primary_soft)
    colourWith(if (isPink) R.color.sc_leave_sick else R.color.sc_primary_strong)
}

/** Who asks, number of days, dates and the day strip. The pill is filled by the caller. */
fun LeaveApplicationBinding.show(leave: LeaveApplication, look: LeaveDayLook) {
    val context = root.context
    val name = leave.name
    lblInitials.showInitials(name)
    lblName.text = if (leave.isOwn) "$name (${context.getString(R.string.you)})" else name
    lblRole.isVisible = leave.role.isNotEmpty()
    lblRole.text = leave.role
    lblNoOfDays.isVisible = leave.days.isNotEmpty()
    lblNoOfDays.text = context.getString(
        if (leave.days == Constant.one) R.string.sc_leave_one_day else R.string.sc_leave_days, leave.days
    )
    lblDates.showDates(leave)
    lytDays.showDays(leave, look)
}

/** "12 Nov 2026 – 18 Nov 2026"; hidden when the API sent no date. */
fun TextView.showDates(leave: LeaveApplication) {
    val dates = listOf(leave.from, leave.to).filter { it.isNotBlank() }.map(Constant::convertDateTimeFormat)
    isVisible = dates.isNotEmpty()
    text = if (dates.size == 2) context.getString(R.string.sc_leave_dates, dates[0], dates[1]) else dates.firstOrNull()
}

/** Reuses the day views that are already there, so the list keeps scrolling smoothly. */
private fun FlexboxLayout.showDays(leave: LeaveApplication, look: LeaveDayLook) {
    val days = LeaveDays.between(leave.from, leave.to, MAX_DAYS, ScPickerSheet.localeOf(context))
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
fun ItemLeavePillBinding.showType(type: String) {
    when {
        type.contains("sick", ignoreCase = true) ->
            show(type, R.drawable.ic_sc_thermometer_bold, R.color.sc_leave_sick, R.color.sc_leave_sick_bg)
        type.contains("casual", ignoreCase = true) ->
            show(type, R.drawable.ic_sc_sun_bold, R.color.one_view_waiting_text, R.color.one_view_waiting_bg)
        else ->
            show(type, R.drawable.ic_sc_pt_cal_dots_bold, R.color.sc_primary_strong, R.color.sc_primary_soft)
    }
}

/** A status this app does not know is shown as the API sends it. */
fun ItemLeavePillBinding.showStatus(leave: LeaveApplication) {
    when (val tab = leave.tab) {
        LeaveTab.APPROVED ->
            show(root.context.getString(tab.label), R.drawable.ic_sc_check_bold, tab.strong, tab.soft)
        LeaveTab.REJECTED ->
            show(root.context.getString(tab.label), R.drawable.ic_sc_x_bold, tab.strong, tab.soft)
        LeaveTab.WAITING ->
            show(root.context.getString(tab.label), tab.icon, tab.strong, tab.soft)
        else -> show(leave.status, null, R.color.sc_ink_secondary, R.color.lib_soft_box)
    }
}
