package com.vs.schoolmessenger.School.DailyCollection

import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScPickerSheet
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

/** The first and last day of a collection report, each as the start of that day in milliseconds. */
data class FeeCollectionDates(val from: Long, val to: Long) {

    /** Both days count; rounded, as a day of a clock change is not 24 hours long. */
    val dayCount: Int
        get() = ((to - from) / TimeUnit.DAYS.toMillis(1).toDouble()).roundToInt() + 1

    /** Short text for the receipt: "15 Dec", "9–15 Dec", "28 Nov – 4 Dec", with years when they differ. */
    fun shortText(locale: Locale): String {
        val isSameYear = text(from, YEAR, locale) == text(to, YEAR, locale)
        val isSameMonth = isSameYear && text(from, MONTH, locale) == text(to, MONTH, locale)
        return when {
            from == to -> text(to, DAY_MONTH, locale)
            isSameMonth -> "${text(from, DAY, locale)}–${text(to, DAY_MONTH, locale)}"
            isSameYear -> "${text(from, DAY_MONTH, locale)} – ${text(to, DAY_MONTH, locale)}"
            else -> "${text(from, FULL, locale)} – ${text(to, FULL, locale)}"
        }
    }

    companion object {
        const val FULL = "d MMM yyyy"
        const val WEEKDAY = "EEEE"
        private const val DAY = "d"
        private const val DAY_MONTH = "d MMM"
        private const val MONTH = "M"
        private const val YEAR = "yyyy"

        fun text(day: Long, pattern: String, locale: Locale): String =
            SimpleDateFormat(pattern, locale).format(day)

        /** The date format of the daily-collection API. */
        fun apiText(day: Long): String = text(day, Constant.ddMMyyyy, Locale.ENGLISH)

        fun today() = lastDays(1)

        fun yesterday(): FeeCollectionDates {
            val day = daysAgo(1)
            return FeeCollectionDates(day, day)
        }

        fun lastDays(count: Int) = FeeCollectionDates(daysAgo(count - 1), daysAgo(0))

        fun thisMonth(): FeeCollectionDates {
            val firstDay = ScPickerSheet.day(System.currentTimeMillis()).apply { set(Calendar.DAY_OF_MONTH, 1) }
            return FeeCollectionDates(firstDay.timeInMillis, daysAgo(0))
        }

        private fun daysAgo(count: Int): Long =
            ScPickerSheet.day(System.currentTimeMillis()).apply { add(Calendar.DAY_OF_MONTH, -count) }.timeInMillis
    }
}
