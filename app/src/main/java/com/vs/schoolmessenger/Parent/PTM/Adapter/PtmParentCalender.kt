package com.vs.schoolmessenger.Parent.PTM.Adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isInvisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.databinding.ParentPtmCalenderItemBinding
import java.time.LocalDate

/** The ruler of [days] to choose one from, with how many slots each day has. */
class PtmParentCalender(
    private val days: List<LocalDate>, private var chosen: LocalDate, private val onPick: (LocalDate) -> Unit
) : RecyclerView.Adapter<PtmParentCalender.DayHolder>() {

    private var slotCounts = emptyMap<LocalDate, Int>()

    @SuppressLint("NotifyDataSetChanged") // the counts of all days are new
    fun show(slotCounts: Map<LocalDate, Int>) {
        this.slotCounts = slotCounts
        notifyDataSetChanged()
    }

    override fun getItemCount() = days.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        DayHolder(ParentPtmCalenderItemBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: DayHolder, position: Int) = holder.show(days[position], TICK_AT_ONCE)

    override fun onBindViewHolder(holder: DayHolder, position: Int, payloads: List<Any>) =
        holder.show(days[position], if (payloads.isEmpty()) TICK_AT_ONCE else TICK_MILLIS)

    private fun choose(day: LocalDate) {
        val before = days.indexOf(chosen)
        chosen = day
        notifyItemChanged(before, CHOICE)
        notifyItemChanged(days.indexOf(day), CHOICE)
        onPick(day)
    }

    inner class DayHolder(private val item: ParentPtmCalenderItemBinding) : RecyclerView.ViewHolder(item.root) {

        fun show(day: LocalDate, tickMillis: Long) {
            val context = itemView.context
            val count = slotCounts[day] ?: 0
            item.tvMonth.text = day.format("MMM", ScPickerSheet.localeOf(context))
            item.tvDay.text = day.dayOfMonth.toString()
            item.tvSlotCount.text = context.resources.getQuantityString(R.plurals.sc_pt_slot_count, count, count)
            item.tvSlotCount.isInvisible = count == 0 // keeps its room, so all days are as high
            itemView.isSelected = day == chosen
            itemView.setOnClickListener { choose(day) }
            showTick(tickMillis)
        }

        /** The tick of the chosen day grows out of the line under the days. */
        private fun showTick(millis: Long) {
            val size = if (itemView.isSelected) 1f else HALF
            item.viewTick.pivotX = itemView.resources.getDimension(R.dimen.two)
            item.viewTick.pivotY = itemView.resources.getDimension(R.dimen.eighteen)
            item.viewTick.animate().scaleX(size).scaleY(size).setDuration(millis).start()
        }
    }

    private companion object {
        const val CHOICE = "choice"
        const val HALF = 0.5f
        const val TICK_AT_ONCE = 0L
        const val TICK_MILLIS = 160L
    }
}
