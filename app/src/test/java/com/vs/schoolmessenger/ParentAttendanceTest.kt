package com.vs.schoolmessenger

import com.vs.schoolmessenger.Parent.Attendance.AttendanceMark
import com.vs.schoolmessenger.Parent.Attendance.DayAttendance
import com.vs.schoolmessenger.Parent.Attendance.Model.getWeeekStatusData
import com.vs.schoolmessenger.Parent.Attendance.WeekDay
import com.vs.schoolmessenger.Parent.RequestLeave.DayHalf
import com.vs.schoolmessenger.Parent.RequestLeave.LeavePeriod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ParentAttendanceTest {

    private val monday = LocalDate.of(2026, 12, 14)

    @Test
    fun codesOfTheApiAreReadAsHalves() {
        assertEquals("P", DayAttendance.of("P/P").sign)
        assertEquals("P/A", DayAttendance.of("p/a").sign)
        assertEquals(AttendanceMark.ABSENT, DayAttendance.of("P~/A").main)
        assertEquals("H", DayAttendance.of("H").sign)
        listOf(null, "", "-", "-/-", "??").forEach { assertEquals("-", DayAttendance.of(it).sign) }
    }

    @Test
    fun weekStartsOnTheDateOfTheApi() {
        val week = getWeeekStatusData("2026-12-14", "2026-12-20", "", listOf("P/P", "A/A"))
        val days = WeekDay.weekOf(week, monday)
        assertEquals(7, days.size)
        assertEquals(monday, days.first().date)
        assertEquals(AttendanceMark.NOT_MARKED, days.last().attendance.first)
        assertEquals(monday, WeekDay.weekOf(week.copy(start = "soon"), monday.plusDays(3)).first().date)
        assertTrue(WeekDay.weekOf(week.copy(att_list = emptyList()), monday).isEmpty())
        assertTrue(WeekDay.weekOf(null, monday).isEmpty())
    }

    @Test
    fun halfDaysAreCountedInALeave() {
        assertEquals(1.0, LeavePeriod(monday, monday).days)
        assertEquals(0.5, LeavePeriod(monday, monday, DayHalf.FIRST, DayHalf.FIRST).days)
        assertEquals(3.0, LeavePeriod(monday, monday.plusDays(2)).days)
        assertEquals(2.0, LeavePeriod(monday, monday.plusDays(2), DayHalf.SECOND, DayHalf.FIRST).days)
    }

    @Test
    fun aWrongPeriodHasNoDays() {
        val halvesTurned = LeavePeriod(monday, monday, DayHalf.SECOND, DayHalf.FIRST)
        assertTrue(halvesTurned.halfEndsBeforeItStarts)
        assertNull(halvesTurned.days)
        assertTrue(LeavePeriod(monday, monday.minusDays(1)).endsBeforeItStarts)
        assertNull(LeavePeriod(from = monday).days)
    }
}
