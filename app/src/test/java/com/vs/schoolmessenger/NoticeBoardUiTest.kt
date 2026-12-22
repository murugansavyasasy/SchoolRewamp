package com.vs.schoolmessenger

import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.Utils.FileType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Module 5 notice board: the date and file-type helpers behind the period panel, edit mode and history. */
class NoticeBoardUiTest {

    @Test
    fun apiDateConvertsToAppDate() {
        // Edit mode: visible_from / visible_to from the API ("dd-MM-yyyy") fill the date pickers
        assertEquals("15 Dec 2026", NoticeBoardUi.apiToAppDate("15-12-2026"))
        assertNull(NoticeBoardUi.apiToAppDate(""))
        assertNull(NoticeBoardUi.apiToAppDate("2026-12-15"))
        assertNull(NoticeBoardUi.apiToAppDate("32-12-2026"))
    }

    @Test
    fun createdOnReadsTheDatePart() {
        val date = NoticeBoardUi.parseCreatedOn("21-12-2026 10:30 AM")!!
        assertEquals(date, NoticeBoardUi.parseApiDate("21-12-2026"))
        assertNull(NoticeBoardUi.parseCreatedOn(null))
    }

    @Test
    fun daysBetweenCountsWholeDaysWithMinimumOne() {
        val from = NoticeBoardUi.parseAppDate("15 Dec 2026")!!
        assertEquals(30, NoticeBoardUi.daysBetween(from, NoticeBoardUi.parseAppDate("14 Jan 2027")!!))
        assertEquals(1, NoticeBoardUi.daysBetween(from, from))
        // Across the March daylight-saving change in zones that have one
        assertEquals(
            31,
            NoticeBoardUi.daysBetween(
                NoticeBoardUi.parseAppDate("15 Mar 2027")!!, NoticeBoardUi.parseAppDate("15 Apr 2027")!!
            )
        )
    }

    @Test
    fun fileTypeMatchesApiNamesIgnoringCase() {
        assertEquals(FileType.PDF, NoticeBoardUi.fileType("pdf"))
        assertEquals(FileType.IMAGE, NoticeBoardUi.fileType("IMAGE"))
        assertEquals(FileType.OTHER, NoticeBoardUi.fileType("zip"))
        assertEquals(FileType.OTHER, NoticeBoardUi.fileType(null))
    }
}
