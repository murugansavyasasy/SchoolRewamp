package com.vs.schoolmessenger.School.PrincipalRequest.Utils

import android.content.Context
import com.vs.schoolmessenger.R
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Display formatting of the API values. Dates come as "dd-MM-yyyy" or "dd-MM-yyyy hh:mm a";
// when a value can't be read it is shown exactly as sent.
object PrincipalRequestFormat {

    private fun parse(raw: String?): Date? {
        val datePart = raw?.trim()?.split(" ")?.firstOrNull()?.takeIf { it.isNotEmpty() } ?: return null
        return try {
            SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH).apply { isLenient = false }.parse(datePart)
        } catch (e: Exception) {
            null
        }
    }

    private fun calendar(raw: String?): Calendar? = parse(raw)?.let { d -> Calendar.getInstance().apply { time = d } }

    // "02:53 PM" -> "2:53 PM" (time part exactly as sent otherwise)
    private fun time(raw: String?): String {
        val parts = raw?.trim()?.split(" ").orEmpty()
        if (parts.size < 2) return ""
        return parts.drop(1).joinToString(" ").removePrefix("0")
    }

    // "13 Nov 2026" / "13 Nov"
    fun date(raw: String?, withYear: Boolean = true): String {
        val d = parse(raw) ?: return raw.orEmpty()
        return SimpleDateFormat(if (withYear) "d MMM yyyy" else "d MMM", Locale.getDefault()).format(d)
    }

    // "13 Nov 2026, 2:53 PM"
    fun dateTime(raw: String?): String {
        if (parse(raw) == null) return raw.orEmpty()
        val t = time(raw)
        return if (t.isEmpty()) date(raw) else date(raw) + ", " + t
    }

    // "Wed"
    fun weekday(raw: String?): String {
        val d = parse(raw) ?: return ""
        return SimpleDateFormat("EEE", Locale.getDefault()).format(d)
    }

    // Leave range of the design, e.g. "12 – 18 Nov 2026", "14 Nov 2026 (2nd half) – 15 Nov 2026"
    fun range(context: Context, from: String?, to: String?, fromSession: String?, toSession: String?): String {
        if (from.isNullOrBlank() && to.isNullOrBlank()) return ""
        if (from == to) {
            val single = date(from)
            return if (!fromSession.isNullOrBlank() && fromSession == toSession) "$single · $fromSession" else single
        }
        val a = calendar(from)
        val b = calendar(to) ?: return "${from.orEmpty()} – ${to.orEmpty()}"
        if (a == null) return "${from.orEmpty()} – ${to.orEmpty()}"
        val sameYear = a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
        val sameMonth = sameYear && a.get(Calendar.MONTH) == b.get(Calendar.MONTH)
        val fromSecondHalf = fromSession == PrincipalRequestKeys.SESSION_SECOND_HALF
        val left = if (sameMonth && !fromSecondHalf) {
            a.get(Calendar.DAY_OF_MONTH).toString()
        } else {
            date(from, withYear = !sameYear) +
                    if (fromSecondHalf) " " + context.getString(R.string.pr_second_half_suffix) else ""
        }
        val right = date(to) + if (toSession == PrincipalRequestKeys.SESSION_FIRST_HALF) {
            " " + context.getString(R.string.pr_first_half_suffix)
        } else ""
        return "$left – $right"
    }

    // no_of_days as sent: "0.5" -> Half day, "1" -> 1 day, else "<value> days"
    fun days(context: Context, noOfDays: String?): String {
        val value = noOfDays?.trim().orEmpty()
        if (value.isEmpty()) return ""
        return when (value.toDoubleOrNull()) {
            0.5 -> context.getString(R.string.pr_half_day)
            1.0 -> context.getString(R.string.pr_one_day)
            else -> context.getString(R.string.pr_n_days, value)
        }
    }

    fun initials(name: String?): String {
        val parts = name.orEmpty().trim().split(" ").filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> ""
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
        }
    }

    // 10-digit mobile -> "93601 83031", anything else as sent
    fun phone(mobile: String?): String {
        val m = mobile?.trim().orEmpty()
        return if (m.length == 10 && m.all { it.isDigit() }) m.substring(0, 5) + " " + m.substring(5) else m
    }

    fun attachments(context: Context, count: Int): String =
        if (count == 1) context.getString(R.string.pr_one_attachment)
        else context.getString(R.string.pr_n_attachments, count)

    fun requests(context: Context, count: Int): String =
        if (count == 1) context.getString(R.string.pr_one_request)
        else context.getString(R.string.pr_n_requests, count)

    // ---------- month picker ----------

    // month 1-12
    fun monthYear(year: Int, month: Int): String {
        val cal = Calendar.getInstance().apply {
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("LLLL yyyy", Locale.getDefault()).format(cal.time)
    }

    // month_id 0 = "All months · 2026"
    fun selectionLabel(context: Context, year: Int, monthId: Int): String =
        if (monthId == PrincipalRequestKeys.MONTH_ALL) context.getString(R.string.pr_all_months_year, year.toString())
        else monthYear(year, monthId)

    // Used in the empty text: "December 2026" or just "2026" for all months
    fun selectionScope(year: Int, monthId: Int): String =
        if (monthId == PrincipalRequestKeys.MONTH_ALL) year.toString() else monthYear(year, monthId)

    fun shortMonths(): List<String> =
        DateFormatSymbols.getInstance(Locale.getDefault()).shortMonths.filter { it.isNotEmpty() }.take(12)
}
