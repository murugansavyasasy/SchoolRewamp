package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils

import java.util.Calendar
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** One View APIs send dates as DD/MM/YYYY; screens show them as "2 Apr 2015". */
object OneViewDateUtil {

    private fun parse(raw: String?): Date? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null
        return try {
            SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).apply { isLenient = false }.parse(value)
        } catch (e: Exception) {
            null
        }
    }

    /** "02/04/2015" → "2 Apr 2015". Anything unparseable is returned as received. */
    fun format(raw: String?): String {
        val date = parse(raw) ?: return raw?.trim().orEmpty()
        return SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(date)
    }

    /**
     * Leave range like the design:
     *  same day → "2 Aug 2026", same month → "2–3 Jul 2026", otherwise "30 Jul 2026 – 2 Aug 2026".
     */
    fun range(from: String?, to: String?): String {
        val start = parse(from) ?: return format(from)
        val end = parse(to)
        if (end == null || from?.trim() == to?.trim()) return format(from)

        val a = Calendar.getInstance().apply { time = start }
        val b = Calendar.getInstance().apply { time = end }
        return if (a.get(Calendar.MONTH) == b.get(Calendar.MONTH) &&
            a.get(Calendar.YEAR) == b.get(Calendar.YEAR)
        ) {
            "${a.get(Calendar.DAY_OF_MONTH)}–${format(to)}"
        } else {
            "${format(from)} – ${format(to)}"
        }
    }
}
