package com.vs.schoolmessenger.Utils

import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale

fun LocalDate.toCalendar(): Calendar = GregorianCalendar(year, monthValue - 1, dayOfMonth)

fun Calendar.toLocalDate(): LocalDate =
    LocalDate.of(get(Calendar.YEAR), get(Calendar.MONTH) + 1, get(Calendar.DAY_OF_MONTH))

/** Written with SimpleDateFormat: java.time has no one-letter names of days on Android 7. */
fun LocalDate.format(pattern: String, locale: Locale): String =
    SimpleDateFormat(pattern, locale).format(toCalendar().time)

/** The date in this text of the API, or null when it is not one. */
fun String?.toLocalDate(pattern: String): LocalDate? = try {
    LocalDate.parse(orEmpty().trim(), DateTimeFormatter.ofPattern(pattern, Locale.ENGLISH))
} catch (e: DateTimeParseException) {
    null
}
