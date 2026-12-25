package com.vs.schoolmessenger.School.LeaveRequests

import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

data class LeaveDay(val number: Int, val weekday: String, val isSunday: Boolean)

/** Calendar days of a leave; [hidden] is how many more there are than shown. */
class LeaveDays private constructor(val shown: List<LeaveDay>, val hidden: Int) {

    companion object {
        private const val API_PATTERN = "dd-MM-yyyy"
        private val UTC = TimeZone.getTimeZone("UTC") // every day has 24 hours there

        /** Every day from [from] to [to], both included, at most [limit]. Empty when the API sent no valid date. */
        fun between(from: String, to: String, limit: Int, locale: Locale): LeaveDays {
            val start = parse(from) ?: return LeaveDays(emptyList(), 0)
            val end = parse(to)?.takeIf { it.after(start) } ?: start
            val count = TimeUnit.MILLISECONDS.toDays(end.time - start.time).toInt() + 1
            val weekday = SimpleDateFormat("EEE", locale).apply { timeZone = UTC }
            val day = Calendar.getInstance(UTC, Locale.ENGLISH).apply { time = start }
            val shown = List(minOf(count, limit)) {
                LeaveDay(
                    day.get(Calendar.DAY_OF_MONTH), weekday.format(day.time),
                    day.get(Calendar.DAY_OF_WEEK) == Calendar.SUNDAY
                ).also { day.add(Calendar.DAY_OF_MONTH, 1) }
            }
            return LeaveDays(shown, count - shown.size)
        }

        private fun parse(date: String): Date? = try {
            SimpleDateFormat(API_PATTERN, Locale.ENGLISH).apply { timeZone = UTC }.parse(date)
        } catch (e: ParseException) {
            null // the dates are still shown as text
        }
    }
}
