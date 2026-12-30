package com.vs.schoolmessenger.Parent.PTM.Adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.PTM.DataClass.MeetingData
import com.vs.schoolmessenger.Parent.PTM.SlotChoice
import com.vs.schoolmessenger.Parent.PTM.showMode
import com.vs.schoolmessenger.Parent.PTM.staffAndSubjects
import com.vs.schoolmessenger.databinding.ParentMeetingItemBinding

/** The teachers to meet on a day, with their slots. [onChanged] is told when the parent takes or gives back a slot. */
@SuppressLint("NotifyDataSetChanged") // one slot can close slots of every other meeting
class ParentMeetingAdapter(private val onChanged: () -> Unit) :
    RecyclerView.Adapter<ParentMeetingAdapter.MeetingHolder>() {

    private var choice = SlotChoice(emptyList())

    fun show(choice: SlotChoice) {
        this.choice = choice
        notifyDataSetChanged()
    }

    override fun getItemCount() = choice.meetings.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        MeetingHolder(ParentMeetingItemBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: MeetingHolder, position: Int) = holder.show(choice.meetings[position])

    inner class MeetingHolder(private val item: ParentMeetingItemBinding) : RecyclerView.ViewHolder(item.root) {

        private val slotAdapter = ParentSlotTimingAdapter {
            notifyDataSetChanged()
            onChanged()
        }

        init {
            val screen = itemView.resources.configuration
            val slotsInRow = (screen.screenWidthDp / screen.fontScale / SLOT_WIDTH_DP).toInt()
            item.rvSlots.layoutManager =
                GridLayoutManager(itemView.context, slotsInRow.coerceIn(FEWEST_IN_ROW, MOST_IN_ROW))
            item.rvSlots.itemAnimator = null
            item.rvSlots.adapter = slotAdapter
        }

        fun show(meeting: MeetingData) {
            val slots = meeting.slots.orEmpty()
            val mode = slots.firstNotNullOfOrNull { slot -> slot.event_mode?.takeIf { it.isNotBlank() } }
            item.tvMeetingTitle.text = meeting.event_name
            item.tvStaff.text = itemView.context.staffAndSubjects(
                meeting.staff_name, slots.flatMap { it.subject_name.orEmpty() }.distinct()
            )
            item.tvMode.isVisible = mode != null
            item.tvMode.showMode(mode)
            slotAdapter.show(choice, meeting)
        }
    }

    private companion object {
        const val SLOT_WIDTH_DP = 105
        const val FEWEST_IN_ROW = 2
        const val MOST_IN_ROW = 4
    }
}
