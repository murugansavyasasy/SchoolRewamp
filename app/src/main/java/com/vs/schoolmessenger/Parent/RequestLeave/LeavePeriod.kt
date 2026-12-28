package com.vs.schoolmessenger.Parent.RequestLeave

import androidx.annotation.StringRes
import com.vs.schoolmessenger.R
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Half a day: [apiName] is what the leave list sends, [apiCode] is what is sent back. */
enum class DayHalf(val apiName: String, val apiCode: String, @StringRes val label: Int) {
    FIRST("First Half", "FH", R.string.sc_pa_first_half),
    SECOND("Second Half", "SH", R.string.sc_pa_second_half);

    companion object {
        fun of(apiName: String?): DayHalf? = values().firstOrNull { it.apiName.equals(apiName?.trim(), ignoreCase = true) }
    }
}

/** From the [fromHalf] of [from] to the [toHalf] of [to]; a date is null until it is picked. */
data class LeavePeriod(
    val from: LocalDate? = null,
    val to: LocalDate? = null,
    val fromHalf: DayHalf = DayHalf.FIRST,
    val toHalf: DayHalf = DayHalf.SECOND
) {
    val isComplete: Boolean get() = from != null && to != null
    val endsBeforeItStarts: Boolean get() = from != null && to != null && to < from
    val halfEndsBeforeItStarts: Boolean get() = from != null && from == to && toHalf < fromHalf

    /** 3.0, or 2.5 when the first or the last day is only half; null while the dates or halves are not right. */
    val days: Double?
        get() {
            if (from == null || to == null || endsBeforeItStarts || halfEndsBeforeItStarts) return null
            val wholeDays = ChronoUnit.DAYS.between(from, to) + 1
            val startsLate = if (fromHalf == DayHalf.SECOND) HALF else 0.0
            val endsEarly = if (toHalf == DayHalf.FIRST) HALF else 0.0
            return wholeDays - startsLate - endsEarly
        }

    fun holds(day: LocalDate): Boolean = from != null && to != null && day >= from && day <= to

    private companion object {
        const val HALF = 0.5
    }
}
