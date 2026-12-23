package com.vs.schoolmessenger.School.PTM.Adapter

import android.graphics.Paint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.PTM.DataClass.AvailableSlotGroup
import com.vs.schoolmessenger.School.PTM.DataClass.SlotAvailability
import com.vs.schoolmessenger.School.PTM.Utils.PtmSlotRail
import com.vs.schoolmessenger.School.PTM.Utils.PtmTime
import com.vs.schoolmessenger.Utils.Constant

/**
 * Slots to open (approved PTM-Slots design): every slot of the validation response on a time rail. An available slot
 * can be deleted and brought back; a slot that is not available is shown but never sent.
 */
class CheckAvailableSlotsDate(
    private val groups: List<AvailableSlotGroup>,
    private val onUpdate: () -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private sealed class Row {
        class Head(val date: String) : Row()
        class Gap(val from: String, val to: String, val minutes: Int) : Row()
        class Item(
            val date: String, val slot: SlotAvailability, val first: Boolean, val last: Boolean,
            var removed: Boolean = false
        ) : Row()
    }

    private val rows: List<Row> = groups.flatMap { group ->
        val list = ArrayList<Row>()
        if (groups.size > 1) list.add(Row.Head(group.date))
        group.slots.forEachIndexed { i, slot ->
            if (i > 0) {
                val previous = group.slots[i - 1]
                val gap = PtmTime.gap(previous.slot_to, slot.slot_from)
                if (gap > 0) list.add(Row.Gap(previous.slot_to, slot.slot_from, gap))
            }
            list.add(Row.Item(group.date, slot, i == 0, i == group.slots.lastIndex))
        }
        list
    }

    private fun isAvailable(slot: SlotAvailability) = slot.slot_availablity.equals("Available", true)

    private fun opens(row: Row.Item) = !row.removed && isAvailable(row.slot)

    /** (date, slot) pairs that will be created. */
    fun slotsToOpen(): List<Pair<String, SlotAvailability>> =
        rows.filterIsInstance<Row.Item>().filter { opens(it) }.map { it.date to it.slot }

    /** For the confirm summary: per date, which slots will be opened. */
    fun openState(date: String): List<Boolean> =
        rows.filterIsInstance<Row.Item>().filter { it.date == date }.map { opens(it) }

    override fun getItemCount() = rows.size

    override fun getItemViewType(position: Int) = when (rows[position]) {
        is Row.Head -> R.layout.ptm_slot_date_row
        is Row.Gap -> R.layout.ptm_slot_break_row
        is Row.Item -> R.layout.ptm_slot_open_row
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder =
        object : RecyclerView.ViewHolder(LayoutInflater.from(parent.context).inflate(viewType, parent, false)) {}

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val v = holder.itemView
        when (val row = rows[position]) {
            is Row.Head -> (v as TextView).apply {
                text = Constant.formatDatepostedby(row.date)
                setPadding(0, if (position == 0) 0 else resources.getDimensionPixelSize(R.dimen.twenty_two), 0, paddingBottom)
            }

            is Row.Gap -> {
                v.findViewById<TextView>(R.id.lblBreak).text = v.context.getString(R.string.sc_pt_break_row, row.minutes)
                v.findViewById<PtmSlotRail>(R.id.vwRail)
                    .setRow(row.from, row.to, false, false, R.color.sc_pt_green_line, 0)
            }

            is Row.Item -> bindSlot(holder, v, row)
        }
    }

    private fun bindSlot(holder: RecyclerView.ViewHolder, v: View, row: Row.Item) {
        val context = v.context
        val slot = row.slot
        val time = "${slot.slot_from} \u2013 ${slot.slot_to}"
        val available = isAvailable(slot)
        val line = if (row.removed) R.color.sc_pt_pill_line else R.color.sc_pt_green
        v.findViewById<PtmSlotRail>(R.id.vwRail).setRow(slot.slot_from, slot.slot_to, row.first, row.last, line, 0)

        v.findViewById<View>(R.id.lnrKept).apply {
            visibility = if (row.removed) View.GONE else View.VISIBLE
            setBackgroundResource(if (available) R.drawable.sc_pt_slot_green else R.drawable.sc_pt_slot_grey)
        }
        v.findViewById<TextView>(R.id.lblTiming).text = time
        val colour = ContextCompat.getColor(context, if (available) R.color.sc_pt_green else R.color.sc_pt_red)
        v.findViewById<TextView>(R.id.lblSlotStatus).apply {
            // the API's own word for anything but "Available"
            text = if (available) context.getString(R.string.sc_pt_available) else slot.slot_availablity
            setTextColor(colour)
        }
        ViewCompat.setBackgroundTintList(
            v.findViewById(R.id.vwDot), android.content.res.ColorStateList.valueOf(colour)
        )
        v.findViewById<View>(R.id.imgRemove).apply {
            visibility = if (available) View.VISIBLE else View.GONE
            contentDescription = context.getString(R.string.sc_pt_delete_slot, time)
            setOnClickListener { setRemoved(holder, row, true) }
        }

        v.findViewById<View>(R.id.lnrGone).visibility = if (row.removed) View.VISIBLE else View.GONE
        v.findViewById<TextView>(R.id.lblGone).apply {
            text = time
            paintFlags = paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
        }
        v.findViewById<View>(R.id.btnUndo).setOnClickListener { setRemoved(holder, row, false) }
    }

    private fun setRemoved(holder: RecyclerView.ViewHolder, row: Row.Item, removed: Boolean) {
        row.removed = removed
        val position = holder.bindingAdapterPosition
        if (position != RecyclerView.NO_POSITION) notifyItemChanged(position)
        onUpdate()
    }
}
