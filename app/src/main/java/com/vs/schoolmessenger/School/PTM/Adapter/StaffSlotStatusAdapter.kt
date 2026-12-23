package com.vs.schoolmessenger.School.PTM.Adapter

import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.google.android.material.imageview.ShapeableImageView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.PTM.DataClass.Slot
import com.vs.schoolmessenger.School.PTM.InterFace.StaffSlotCancelReOpenClickListener
import com.vs.schoolmessenger.School.PTM.Utils.PtmSlotRail
import com.vs.schoolmessenger.School.PTM.Utils.PtmTime
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Every slot of one meeting on the time rail (same look as the create flow), with the breaks between them. */
class StaffSlotStatusAdapter(
    itemList: List<Slot>?,
    private val context: Context,
    private val listener: StaffSlotCancelReOpenClickListener
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private class Gap(val from: String, val to: String, val minutes: Int)

    private val slots = itemList.orEmpty()
    private val rows: List<Any> = slots.flatMapIndexed { i, slot ->
        val gap = if (i > 0) PtmTime.gap(slots[i - 1].to_time, slot.from_time) else 0
        if (gap > 0) listOf(Gap(slots[i - 1].to_time, slot.from_time, gap), slot) else listOf(slot)
    }
    private var expanded: Slot? = null

    override fun getItemCount() = rows.size

    override fun getItemViewType(position: Int) =
        if (rows[position] is Gap) R.layout.ptm_slot_break_row else R.layout.staff_slot_status_item

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val view = LayoutInflater.from(parent.context).inflate(viewType, parent, false)
        return if (viewType == R.layout.staff_slot_status_item) SlotHolder(view)
        else object : RecyclerView.ViewHolder(view) {}
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        val row = rows[position]
        if (row is Gap) {
            holder.itemView.findViewById<TextView>(R.id.lblBreak).text =
                context.getString(R.string.sc_pt_break_row, row.minutes)
            holder.itemView.findViewById<PtmSlotRail>(R.id.vwRail)
                .setRow(row.from, row.to, false, false, R.color.sc_pt_pill_line, 0)
        } else if (holder is SlotHolder) {
            holder.bind(row as Slot, position == 0, position == rows.lastIndex)
        }
    }

    inner class SlotHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val rail: PtmSlotRail = itemView.findViewById(R.id.vwRail)
        private val rytSlots: View = itemView.findViewById(R.id.rytSlots)
        private val lblTime: TextView = itemView.findViewById(R.id.lblTime)
        private val lblStatus: TextView = itemView.findViewById(R.id.lblStatus)
        private val vwDot: View = itemView.findViewById(R.id.vwDot)
        private val imgDot: View = itemView.findViewById(R.id.imgDot)
        private val rltBookedBy: View = itemView.findViewById(R.id.rltBookedBy)
        private val lblAvatar: TextView = itemView.findViewById(R.id.lblAvatar)
        private val imgUser: ShapeableImageView = itemView.findViewById(R.id.imgUser)
        private val lblBookedName: TextView = itemView.findViewById(R.id.lblBookedName)
        private val lblClass: TextView = itemView.findViewById(R.id.lblStandardAndSection)
        private val imgExpand: View = itemView.findViewById(R.id.imgExpand)
        private val imgExpandTouch: View = itemView.findViewById(R.id.imgExpandTouch)
        private val conParentName: View = itemView.findViewById(R.id.conParentName)
        private val lblFather: View = itemView.findViewById(R.id.lblFatherName)
        private val txtFather: TextView = itemView.findViewById(R.id.txtFatherName)
        private val lblMother: View = itemView.findViewById(R.id.lblMotherName)
        private val txtMother: TextView = itemView.findViewById(R.id.txtMotherName)

        fun bind(data: Slot, first: Boolean, last: Boolean) {
            lblTime.text = "${data.from_time} \u2013 ${data.to_time}"

            // status and can_cancel come from the slot API; the options rules are unchanged
            when (data.status) {
                "Available" -> state(
                    context.getString(R.string.sc_pt_waiting), R.color.sc_primary_strong,
                    R.drawable.sc_pt_slot_blue, data.can_cancel, false
                )

                "Cancelled" -> state(
                    context.getString(R.string.sc_pt_slot_cancelled), R.color.sc_pt_red,
                    R.drawable.sc_pt_slot_red, data.can_cancel, false
                )

                "Expired" -> state(
                    context.getString(R.string.sc_pt_slot_expired), R.color.sc_pt_grey,
                    R.drawable.sc_pt_slot_grey, false, false
                )

                "Completed" -> state(
                    context.getString(R.string.completed), R.color.sc_pt_green,
                    R.drawable.sc_pt_slot_green, false, true
                )

                "Booked" -> state(
                    context.getString(R.string.booked), R.color.sc_pt_green,
                    R.drawable.sc_pt_slot_green, data.can_cancel, true
                )

                "Upcoming" -> state(
                    context.getString(R.string.booked), R.color.sc_pt_green,
                    R.drawable.sc_pt_slot_green, notOver(data.date, data.to_time), true
                )

                else -> state(data.status, R.color.sc_pt_grey, R.drawable.sc_pt_slot_grey, false, false)
            }
            rail.setRow(data.from_time, data.to_time, first, last, R.color.sc_pt_pill_line, dotOf(data.status))
            imgDot.setOnClickListener {
                listener.onStaffSlotCancelReOpenClickListener(data, it, bindingAdapterPosition)
            }
            bindParent(data)
        }

        private fun dotOf(status: String?) = when (status) {
            "Available" -> R.color.sc_primary_strong
            "Cancelled" -> R.color.sc_pt_red
            "Completed", "Booked", "Upcoming" -> R.color.sc_pt_green
            else -> R.color.sc_pt_dial_major
        }

        private fun state(text: String?, colour: Int, card: Int, options: Boolean, booked: Boolean) {
            val c = ContextCompat.getColor(context, colour)
            lblStatus.text = text
            lblStatus.setTextColor(c)
            ViewCompat.setBackgroundTintList(vwDot, ColorStateList.valueOf(c))
            rytSlots.setBackgroundResource(card)
            imgDot.visibility = if (options) View.VISIBLE else View.GONE
            rltBookedBy.visibility = if (booked) View.VISIBLE else View.GONE
        }

        private fun bindParent(data: Slot) {
            lblBookedName.text = data.booked_by.orEmpty()
            lblAvatar.text = data.booked_by?.trim()?.firstOrNull()?.uppercase().orEmpty()
            lblClass.text = listOfNotNull(data.my_class, data.my_section)
                .filter { it.isNotBlank() }.joinToString(" - ")
            val url: String? = data.profile_url
            if (!url.isNullOrBlank() && url != "null") {
                imgUser.visibility = View.VISIBLE
                Glide.with(context).load(url).into(imgUser)
            } else {
                Glide.with(context).clear(imgUser)
                imgUser.visibility = View.GONE
            }

            val hasFather = !data.father_name.isNullOrBlank()
            val hasMother = !data.mother_name.isNullOrBlank()
            txtFather.text = data.father_name.orEmpty()
            txtMother.text = data.mother_name.orEmpty()
            lblFather.visibility = if (hasFather) View.VISIBLE else View.GONE
            txtFather.visibility = lblFather.visibility
            lblMother.visibility = if (hasMother) View.VISIBLE else View.GONE
            txtMother.visibility = lblMother.visibility
            val open = expanded === data
            conParentName.visibility = if (open && (hasFather || hasMother)) View.VISIBLE else View.GONE
            imgExpand.rotation = if (open) 180f else 0f
            imgExpandTouch.visibility = if (hasFather || hasMother) View.VISIBLE else View.INVISIBLE
            imgExpandTouch.setOnClickListener {
                val previous = expanded?.let { rows.indexOf(it) } ?: -1
                expanded = if (open) null else data
                if (previous >= 0) notifyItemChanged(previous)
                if (previous != bindingAdapterPosition) notifyItemChanged(bindingAdapterPosition)
            }
        }
    }

    /** A booked slot can be cancelled until its end time (dates come as dd/MM/yyyy or dd-MM-yyyy). */
    private fun notOver(slotDate: String, toTime: String): Boolean = try {
        val end = SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.ENGLISH)
            .parse("${slotDate.replace("-", "/").trim()} ${toTime.trim().uppercase(Locale.ENGLISH)}")
        end != null && Calendar.getInstance().time.before(end)
    } catch (e: Exception) {
        false
    }
}
