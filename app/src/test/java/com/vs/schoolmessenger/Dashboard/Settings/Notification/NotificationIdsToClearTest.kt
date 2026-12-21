package com.vs.schoolmessenger.Dashboard.Settings.Notification

import org.junit.Assert.assertEquals
import org.junit.Test

/** "Clear all" must send only real notification ids, never the menu header rows (empty id). */
class NotificationIdsToClearTest {

    private fun row(id: String, isHeader: Boolean) = NotificationDataClass(
        id = id, type = "", title = "t", sent_on = "", content = "", sendBy = "", name = "",
        isHeader = isHeader, category = "Menu", menu_id = 1
    )

    @Test
    fun headersAreLeftOut() {
        val items = listOf(row("", true), row("11", false), row("12", false), row("", true), row("21", false))
        assertEquals(listOf("11", "12", "21"), notificationIdsToClear(items))
    }

    @Test
    fun onlyHeaders_givesNothingToClear() {
        assertEquals(emptyList<String>(), notificationIdsToClear(listOf(row("", true), row("", true))))
    }

    @Test
    fun blankIdsAreLeftOut() {
        assertEquals(listOf("5"), notificationIdsToClear(listOf(row(" ", false), row("5", false))))
    }
}
