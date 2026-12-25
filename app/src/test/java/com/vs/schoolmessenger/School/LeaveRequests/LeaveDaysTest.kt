package com.vs.schoolmessenger.School.LeaveRequests

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class LeaveDaysTest {

    private fun days(from: String, to: String, limit: Int = 31) = LeaveDays.between(from, to, limit, Locale.ENGLISH)

    @Test
    fun showsEveryDayAndMarksSunday() {
        val days = days("14-11-2026", "16-11-2026").shown
        assertEquals(listOf("Sat 14", "Sun 15", "Mon 16"), days.map { "${it.weekday} ${it.number}" })
        assertEquals(listOf(false, true, false), days.map { it.isSunday })
    }

    @Test
    fun goesOverTheEndOfTheYear() {
        assertEquals(listOf(30, 31, 1, 2), days("30-12-2026", "02-01-2027").shown.map { it.number })
    }

    @Test
    fun countsTheDaysThatDoNotFit() {
        val days = days("01-01-2026", "31-12-2026", limit = 6)
        assertEquals(6, days.shown.size)
        assertEquals(359, days.hidden)
    }

    @Test
    fun oneDayWhenTheEndIsMissingOrEarlier() {
        assertEquals(1, days("12-11-2026", "").shown.size)
        assertEquals(1, days("12-11-2026", "10-11-2026").shown.size)
    }

    @Test
    fun nothingWithoutAValidDate() {
        assertTrue(days("", "12-11-2026").shown.isEmpty())
        assertTrue(days("soon", "later").shown.isEmpty())
    }
}
