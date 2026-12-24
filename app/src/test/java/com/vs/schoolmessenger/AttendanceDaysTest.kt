package com.vs.schoolmessenger

import com.vs.schoolmessenger.School.AttendanceReportFromStaff.AttendanceDays
import com.vs.schoolmessenger.School.AttendanceReportFromStaff.DayRange
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar

class AttendanceDaysTest {

    private val days = AttendanceDays(GregorianCalendar(2026, Calendar.MARCH, 1, 23, 59))

    @Test
    fun `days are counted back over month and year ends`() {
        assertEquals("01-03-2026", days.apiDate(0))
        assertEquals("28-02-2026", days.apiDate(1))
        assertEquals("31-12-2025", days.apiDate(60))
        assertEquals(60, days.daysAgo(2025, Calendar.DECEMBER, 31))
        assertEquals(0, days.daysAgo(2026, Calendar.MARCH, 9))
    }

    @Test
    fun `the from date goes first and the to date follows it`() {
        val picked = DayRange().pick(5)
        assertEquals(DayRange(5, 0, isPickingFrom = false), picked)
        assertEquals(DayRange(5, 2, isPickingFrom = true), picked.pick(2))
        assertEquals(DayRange(8, 8, isPickingFrom = true), picked.pick(8))
        assertEquals(DayRange(1, 1, isPickingFrom = false), DayRange(5, 3).pick(1))
    }
}
