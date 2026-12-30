package com.vs.schoolmessenger.Parent.PTM.Adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.PTM.DataClass.MeetingData
import com.vs.schoolmessenger.Parent.PTM.DataClass.SlotData
import com.vs.schoolmessenger.Parent.PTM.SlotChoice
import com.vs.schoolmessenger.Parent.PTM.SlotState
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.databinding.SlotTimingItemBinding

/** The slots of one meeting. [onChanged] is told when the parent takes one or gives it back. */
class ParentSlotTimingAdapter(private val onChanged: () -> Unit) :
    RecyclerView.Adapter<ParentSlotTimingAdapter.SlotHolder>() {

    private var choice: SlotChoice? = null
    private var meeting: MeetingData? = null

    @SuppressLint("NotifyDataSetChanged") // the row shows another meeting, or another choice
    fun show(choice: SlotChoice, meeting: MeetingData) {
        this.choice = choice
        this.meeting = meeting
        notifyDataSetChanged()
    }

    override fun getItemCount() = meeting?.slots?.size ?: 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        SlotHolder(SlotTimingItemBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: SlotHolder, position: Int) {
        val choice = choice ?: return
        val meeting = meeting ?: return
        val slot = meeting.slots?.getOrNull(position) ?: return
        holder.show(slot, choice.stateOf(meeting, slot))
        holder.itemView.setOnClickListener {
            choice.toggle(meeting, slot)
            onChanged()
        }
    }

    class SlotHolder(private val item: SlotTimingItemBinding) : RecyclerView.ViewHolder(item.root) {

        fun show(slot: SlotData, state: SlotState) {
            val context = itemView.context
            val stateColor = ContextCompat.getColor(context, state.color)
            val isPale = state == SlotState.TAKEN || state == SlotState.CLOSED
            val isSelected = state == SlotState.SELECTED
            itemView.isSelected = isSelected
            itemView.isActivated = state == SlotState.BOOKED
            itemView.isEnabled = state.isOpen
            item.tvSlotFrom.text = leftToRight(slot.slot_from)
            item.tvSlotTo.text = context.getString(R.string.sc_ptm_to, leftToRight(slot.slot_to).orEmpty())
            item.tvSlotStatus.setText(state.label)
            item.tvSlotFrom.setTextColor(
                if (isSelected || isPale) stateColor else ContextCompat.getColor(context, R.color.sc_ink)
            )
            item.tvSlotTo.setTextColor(
                if (isSelected) stateColor else ContextCompat.getColor(context, R.color.sc_ink_secondary)
            )
            item.tvSlotStatus.setTextColor(stateColor)
        }
    }
}
