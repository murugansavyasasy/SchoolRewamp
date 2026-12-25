package com.vs.schoolmessenger.School.MarkYourAttendance

import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** The years of the academic years ("2025-2026" gives two), and the month picked in one of them. */
class AttendanceMonths(academicYears: List<AcademicYear>, locale: Locale) {

    /** The current year first. */
    val years: List<String>
    val names: List<String>
    var year: String
    var month: Int

    init {
        val today = Calendar.getInstance()
        val thisYear = today.get(Calendar.YEAR).toString()
        val periods = academicYears.map { it to it.year.orEmpty().split("-") }.filter { (_, years) -> years.size == 2 }
        val current = periods.lastOrNull { (period, _) -> period.current_academic_year }
            ?.let { (_, years) -> if (thisYear == years.last()) years.last() else years.first() }
        years = (listOfNotNull(current) + periods.flatMap { (_, years) -> years }).distinct().ifEmpty { listOf(thisYear) }
        year = years.first()
        month = today.get(Calendar.MONTH)

        val format = SimpleDateFormat("LLLL", locale)
        val firstDay = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }
        names = (Calendar.JANUARY..Calendar.DECEMBER).map {
            firstDay.set(Calendar.MONTH, it)
            format.format(firstDay.time)
        }
    }

    val title get() = "${names[month]} $year"

    /** As the report API expects it, for example 2026-12. */
    val request get() = String.format(Locale.ENGLISH, "%s-%02d", year, month + 1)
}
