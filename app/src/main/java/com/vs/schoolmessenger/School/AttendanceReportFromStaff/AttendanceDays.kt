package com.vs.schoolmessenger.School.AttendanceReportFromStaff

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

/** Days are counted back from today: 0 is today, 1 is yesterday. */
class AttendanceDays(private val today: Calendar = Calendar.getInstance()) {

    private val apiFormat = SimpleDateFormat(API_PATTERN, Locale.ENGLISH)

    fun at(daysAgo: Int): Calendar = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -daysAgo) }

    fun apiDate(daysAgo: Int): String = apiFormat.format(at(daysAgo).time)

    fun daysAgo(year: Int, month: Int, day: Int): Int =
        (dayNumber(today.get(Calendar.YEAR), today.get(Calendar.MONTH), today.get(Calendar.DAY_OF_MONTH)) -
                dayNumber(year, month, day)).toInt().coerceAtLeast(0)

    /** Counted in UTC, where every day has 24 hours. */
    private fun dayNumber(year: Int, month: Int, day: Int): Long =
        TimeUnit.MILLISECONDS.toDays(Calendar.getInstance(TimeZone.getTimeZone("UTC"), Locale.ENGLISH).apply {
            clear()
            set(year, month, day)
        }.timeInMillis)

    companion object {
        const val API_PATTERN = "dd-MM-yyyy"
    }
}

/** The chosen days, counted back from today, so [from] is never smaller than [to]. */
data class DayRange(val from: Int = 0, val to: Int = 0, val isPickingFrom: Boolean = true) {

    val isOneDay get() = from == to

    /** False when the from date would come after the to date. */
    fun allows(daysAgo: Int) = if (isPickingFrom) daysAgo >= to else daysAgo <= from

    /** Sets only the date that is being picked; the other one stays as it is. */
    fun pick(daysAgo: Int) = if (isPickingFrom) copy(from = daysAgo) else copy(to = daysAgo)
}
