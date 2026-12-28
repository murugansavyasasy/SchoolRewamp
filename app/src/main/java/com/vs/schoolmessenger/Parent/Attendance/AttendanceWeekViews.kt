package com.vs.schoolmessenger.Parent.Attendance

import android.content.Context
import android.text.style.RelativeSizeSpan
import android.text.style.SuperscriptSpan
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.text.bold
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.text.inSpans
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.LeaveRequests.colourWith
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.databinding.AttendanceWeekBinding
import com.vs.schoolmessenger.databinding.ItemAttendanceDayBinding
import java.time.LocalDate
import java.util.Locale

private const val SUFFIX_SIZE = 0.46f
private const val LAST_DAY_WITH_ROOM_AFTER = 3 // later in the week the text stands before the column of today
private const val OPEN_MS = 220L

/** This week, with [today] as a column in the brand colour. */
fun AttendanceWeekBinding.showWeek(week: List<WeekDay>, today: LocalDate) {
    val locale = ScPickerSheet.localeOf(root.context)
    val cells = listOf(day1, day2, day3, day4, day5, day6, day7)
    val todayAt = week.indexOfFirst { it.date == today }
    week.zip(cells).forEachIndexed { index, (day, cell) ->
        cell.show(day, index == todayAt, locale)
        // the column of today needs no lines at its sides
        cell.viewLine.isVisible = index > 0 && index != todayAt && index - 1 != todayAt
    }
    val hasToday = todayAt >= 0
    viewToday.isVisible = hasToday
    lblDate.isVisible = hasToday
    lblWeekday.text = today.format("EEEE", locale)
    lblMonth.text = today.format(if (hasToday) "MMMM yyyy" else "d MMMM yyyy", locale)
    if (hasToday) {
        lblDate.text = dateWithEnding(today.dayOfMonth, locale)
        viewToday.putInColumnOf(cells[todayAt])
        lblDate.putInColumnOf(cells[todayAt])
        putTextBeside(cells[todayAt], isAfter = todayAt <= LAST_DAY_WITH_ROOM_AFTER)
    }
    showSigns(week)
    imgInfo.setOnClickListener { toggleSigns() }
}

private fun ItemAttendanceDayBinding.show(day: WeekDay, isToday: Boolean, locale: Locale) {
    val attendance = day.attendance
    val isHoliday = attendance.first == AttendanceMark.HOLIDAY
    lblLetter.text = day.date.format("EEEEE", locale)
    lblLetter.colourWith(
        when {
            isToday -> R.color.white
            isHoliday -> attendance.first.colour
            else -> R.color.sc_ink_secondary
        }
    )
    lblSign.text = attendance.sign
    lblSign.colourWith(if (isToday) R.color.white else attendance.main.colour)
    val size = if (attendance.isWholeDay) R.dimen.nineteen_sp else R.dimen.fourteen_sp
    lblSign.setTextSize(TypedValue.COMPLEX_UNIT_PX, root.resources.getDimension(size))
    root.setBackgroundResource(if (isHoliday && !isToday) R.color.sc_leave_sick_bg else android.R.color.transparent)
    val meaning = attendance.marks.joinToString(" / ") { root.context.getString(it.meaning) }
    root.contentDescription = "${day.date.format("EEEE", locale)}: $meaning"
}

/** "15th"; only English has such an ending. */
private fun dateWithEnding(day: Int, locale: Locale): CharSequence = buildSpannedString {
    append(day.toString())
    if (locale.language == Locale.ENGLISH.language) {
        inSpans(RelativeSizeSpan(SUFFIX_SIZE), SuperscriptSpan()) { append(Constant.getDaySuffix(day)) }
    }
}

private fun View.putInColumnOf(cell: ItemAttendanceDayBinding) =
    updateLayoutParams<ConstraintLayout.LayoutParams> {
        startToStart = cell.root.id
        endToEnd = cell.root.id
    }

private fun AttendanceWeekBinding.putTextBeside(cell: ItemAttendanceDayBinding, isAfter: Boolean) =
    lytDate.updateLayoutParams<ConstraintLayout.LayoutParams> {
        val gap = root.resources.getDimensionPixelSize(R.dimen.sixteen)
        val none = ConstraintLayout.LayoutParams.UNSET
        val page = ConstraintLayout.LayoutParams.PARENT_ID
        startToStart = if (isAfter) none else page
        startToEnd = if (isAfter) cell.root.id else none
        endToEnd = if (isAfter) page else none
        endToStart = if (isAfter) none else cell.root.id
        marginStart = if (isAfter) gap else 0
        marginEnd = if (isAfter) 0 else gap
    }

/** What the signs of this week mean. */
private fun AttendanceWeekBinding.showSigns(week: List<WeekDay>) {
    val context = root.context
    lytSigns.removeAllViews()
    week.flatMap { it.attendance.marks }.distinct().sorted().forEach {
        addSign(context.signMeans(it.sign, context.getString(it.meaning), it.colour))
    }
    week.firstOrNull { !it.attendance.isWholeDay }?.attendance?.let {
        val halves = listOf(R.string.sc_atm_first_half, R.string.sc_atm_second_half).joinToString(" / ", transform = context::getString)
        addSign(context.signMeans(it.sign, halves, it.main.colour))
    }
}

private fun Context.signMeans(sign: String, meaning: String, @ColorRes colour: Int): CharSequence = buildSpannedString {
    bold { color(ContextCompat.getColor(this@signMeans, colour)) { append(sign) } }
    append("  ").append(meaning)
}

private fun AttendanceWeekBinding.addSign(text: CharSequence) {
    val label = LayoutInflater.from(root.context).inflate(R.layout.item_attendance_sign, lytSigns, false) as TextView
    label.text = text
    lytSigns.addView(label)
}

private fun AttendanceWeekBinding.toggleSigns() {
    lytSigns.isVisible = !lytSigns.isVisible
    if (!lytSigns.isVisible) return
    lytSigns.alpha = 0f
    lytSigns.translationY = -root.resources.getDimension(R.dimen.six)
    lytSigns.animate().alpha(1f).translationY(0f).setDuration(OPEN_MS).start()
}
