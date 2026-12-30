package com.vs.schoolmessenger

import com.vs.schoolmessenger.Parent.PTM.DataClass.MeetingData
import com.vs.schoolmessenger.Parent.PTM.DataClass.SlotData
import com.vs.schoolmessenger.Parent.PTM.SlotChoice
import com.vs.schoolmessenger.Parent.PTM.SlotState
import org.junit.Assert.assertEquals
import org.junit.Test

class SlotChoiceTest {

    private fun slot(id: String, from: String, to: String, isTaken: Boolean = false, isMine: Boolean = false) = SlotData(
        id, from, to, is_booked = isTaken || isMine, staff_id = "", staff_name = "", subject_name = null,
        event_name = "", event_mode = null, event_link = "", my_booking = isMine
    )

    private fun meeting(staff: String, vararg slots: SlotData) =
        MeetingData(staff, staff, "PTM", "10:00 AM", "01:00 PM", slots.toList())

    private fun SlotChoice.states(meeting: MeetingData) = meeting.slots.orEmpty().map { stateOf(meeting, it) }

    @Test
    fun `one slot of a meeting replaces the other, and a second tap gives it back`() {
        val first = slot("1", "10:00 AM", "10:15 AM")
        val second = slot("2", "10:15 AM", "10:30 AM")
        val meeting = meeting("A", first, second)
        val choice = SlotChoice(listOf(meeting))
        choice.toggle(meeting, first)
        choice.toggle(meeting, second)
        assertEquals(listOf("2"), choice.slotIds)
        assertEquals(listOf(SlotState.AVAILABLE, SlotState.SELECTED), choice.states(meeting))
        choice.toggle(meeting, second)
        assertEquals(emptyList<String>(), choice.slotIds)
    }

    @Test
    fun `a slot at the time of a chosen or booked one cannot be taken`() {
        val chosen = slot("1", "11:50 AM", "12:05 PM")
        val same = slot("2", "12:00 PM", "12:15 PM")
        val mine = slot("3", "10:00 AM", "10:20 AM", isMine = true)
        val early = slot("4", "10:10 AM", "10:30 AM")
        val a = meeting("A", chosen)
        val b = meeting("B", same, early)
        val c = meeting("C", mine, slot("5", "12:30 PM", "12:45 PM"))
        val choice = SlotChoice(listOf(a, b, c))
        choice.toggle(a, chosen)
        choice.toggle(b, same)
        assertEquals(listOf("1"), choice.slotIds)
        assertEquals(listOf(SlotState.CONFLICT, SlotState.CONFLICT), choice.states(b))
        assertEquals(listOf(SlotState.BOOKED, SlotState.CLOSED), choice.states(c))
    }

    @Test
    fun `a slot of another parent is not available`() {
        val taken = slot("1", "10:00 AM", "10:15 AM", isTaken = true)
        val meeting = meeting("A", taken)
        val choice = SlotChoice(listOf(meeting))
        choice.toggle(meeting, taken)
        assertEquals(listOf(SlotState.TAKEN), choice.states(meeting))
        assertEquals(emptyList<String>(), choice.slotIds)
    }
}
