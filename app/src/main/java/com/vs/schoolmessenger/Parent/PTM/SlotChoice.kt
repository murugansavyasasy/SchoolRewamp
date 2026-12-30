package com.vs.schoolmessenger.Parent.PTM

import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import com.vs.schoolmessenger.Parent.PTM.DataClass.MeetingData
import com.vs.schoolmessenger.Parent.PTM.DataClass.SlotData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.PTM.Utils.PtmTime

/** What a slot is for this parent, with its text and the colour of that text. */
enum class SlotState(@StringRes val label: Int, @ColorRes val color: Int) {
    AVAILABLE(R.string.Available, R.color.sc_success),
    SELECTED(R.string.sc_selected, R.color.white),
    BOOKED(R.string.booked, R.color.sc_success),

    /** Free, but the parent already has another slot of this meeting. */
    CLOSED(R.string.Available, R.color.sc_ink_muted),
    TAKEN(R.string.not_available, R.color.sc_ink_muted),
    CONFLICT(R.string.time_conflict, R.color.sc_ob_amber);

    val isOpen get() = this == AVAILABLE || this == SELECTED
}

/** The slots the parent picks in these [meetings]: one in a meeting, and never two at the same time. */
class SlotChoice(val meetings: List<MeetingData>) {

    private val chosen = mutableMapOf<String, SlotData>()
    private val booked = meetings.flatMap { it.slots.orEmpty() }.filter { it.my_booking }

    val slotIds get() = chosen.values.map { it.id }

    fun stateOf(meeting: MeetingData, slot: SlotData): SlotState = when {
        slot.my_booking -> SlotState.BOOKED
        meeting.slots.orEmpty().any { it.my_booking } -> SlotState.CLOSED
        slot.is_booked -> SlotState.TAKEN
        (chosen.values + booked).any { it.id != slot.id && it.isAtTimeOf(slot) } -> SlotState.CONFLICT
        chosen[meeting.key]?.id == slot.id -> SlotState.SELECTED
        else -> SlotState.AVAILABLE
    }

    /** Takes an open slot instead of the one chosen before in this meeting, or gives it back. */
    fun toggle(meeting: MeetingData, slot: SlotData) {
        when (stateOf(meeting, slot)) {
            SlotState.AVAILABLE -> chosen[meeting.key] = slot
            SlotState.SELECTED -> chosen.remove(meeting.key)
            else -> return
        }
    }

    private val MeetingData.key get() = "${staff_id}_${start_time}_$event_name"

    private fun SlotData.isAtTimeOf(other: SlotData): Boolean {
        val from = PtmTime.minutes(slot_from) ?: return false
        val to = PtmTime.minutes(slot_to) ?: return false
        val otherFrom = PtmTime.minutes(other.slot_from) ?: return false
        val otherTo = PtmTime.minutes(other.slot_to) ?: return false
        return from < otherTo && otherFrom < to
    }
}
