package com.vs.schoolmessenger

import com.vs.schoolmessenger.School.AttendanceReportFromStaff.AttendanceDays
import com.vs.schoolmessenger.School.AttendanceReportFromStaff.DayRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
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
    fun `picking one date leaves the other one as it is`() {
        assertEquals(DayRange(5, 0, isPickingFrom = true), DayRange().pick(5))
        assertEquals(DayRange(5, 2, isPickingFrom = false), DayRange(5, 0, isPickingFrom = false).pick(2))
    }

    @Test
    fun `the from date cannot come after the to date`() {
        val from = DayRange(5, 3, isPickingFrom = true)
        assertTrue(from.allows(3))
        assertFalse(from.allows(2))
        val to = from.copy(isPickingFrom = false)
        assertTrue(to.allows(5))
        assertFalse(to.allows(6))
    }
}
