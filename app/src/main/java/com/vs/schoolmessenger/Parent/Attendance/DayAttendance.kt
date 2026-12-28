package com.vs.schoolmessenger.Parent.Attendance

import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import com.vs.schoolmessenger.Parent.Attendance.Model.getWeeekStatusData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.toLocalDate
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import java.util.Locale

/** What the attendance API can say about half a day; [sign] is its code. */
enum class AttendanceMark(val sign: String, @StringRes val meaning: Int, @ColorRes val colour: Int) {
    PRESENT("P", R.string.present, R.color.one_view_approved_text),
    ABSENT("A", R.string.absent, R.color.sc_danger),
    LATE("P~", R.string.late_comer, R.color.one_view_waiting_text),
    ON_DUTY("OD", R.string.on_duty, R.color.sc_primary_strong),
    HOLIDAY("H", R.string.holiday2, R.color.sc_leave_sick),
    NOT_MARKED("-", R.string.sc_sar_not_marked, R.color.sc_ink_secondary);

    companion object {
        fun of(sign: String): AttendanceMark = values().firstOrNull { it.sign == sign.trim() } ?: NOT_MARKED
    }
}

/** One day of the API: "P/A" is the first and the second half, "H" the whole day. */
data class DayAttendance(val first: AttendanceMark, val second: AttendanceMark) {
    val marks: List<AttendanceMark> get() = listOf(first, second).distinct()
    val isWholeDay: Boolean get() = first == second
    val sign: String get() = marks.joinToString("/") { it.sign }

    /** Being absent is what a parent must see, also for half a day. */
    val main: AttendanceMark get() = if (AttendanceMark.ABSENT in marks) AttendanceMark.ABSENT else first

    companion object {
        fun of(code: String?): DayAttendance {
            val halves = code.orEmpty().uppercase(Locale.ENGLISH).split("/").map(AttendanceMark::of)
            return DayAttendance(halves.first(), halves.last())
        }
    }
}

data class WeekDay(val date: LocalDate, val attendance: DayAttendance) {
    companion object {
        private const val DAYS = 7
        private const val API_PATTERN = "yyyy-MM-dd"

        /** The seven days of the API's week; empty when it sent none. Without a start date it is the week of [today]. */
        fun weekOf(week: getWeeekStatusData?, today: LocalDate): List<WeekDay> {
            // Gson leaves a field null when the API does not send it
            val codes = week?.att_list.orEmpty()
            if (codes.isEmpty()) return emptyList()
            val start = week?.start.toLocalDate(API_PATTERN)
                ?: today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            return List(DAYS) { WeekDay(start.plusDays(it.toLong()), DayAttendance.of(codes.getOrNull(it))) }
        }
    }
}
