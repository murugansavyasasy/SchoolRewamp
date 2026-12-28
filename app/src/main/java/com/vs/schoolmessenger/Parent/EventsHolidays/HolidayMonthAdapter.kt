package com.vs.schoolmessenger.Parent.EventsHolidays

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.databinding.ItemHolidayDayBinding

/** A box of the calendar; [number] is null before the first and after the last day of the month. */
class CalendarDay(val number: Int?, val label: String, val isToday: Boolean, val holidays: List<String>)

/** One month of the parent's holiday calendar, seven boxes per row, Sunday first. */
class HolidayMonthAdapter : RecyclerView.Adapter<HolidayMonthAdapter.DayHolder>() {
    private var days: List<CalendarDay> = emptyList()

    fun show(days: List<CalendarDay>) {
        this.days = days
        notifyDataSetChanged()
    }

    override fun getItemCount() = days.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        DayHolder(ItemHolidayDayBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: DayHolder, position: Int) =
        holder.bind(days[position], isSunday = position % DAYS_OF_WEEK == 0)

    class DayHolder(private val binding: ItemHolidayDayBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(day: CalendarDay, isSunday: Boolean) = with(binding) {
            val isHoliday = day.holidays.isNotEmpty()
            lblDay.text = day.number?.toString()
            lblDay.contentDescription = (listOf(day.label) + day.holidays).joinToString(", ")
            lblDay.setBackgroundResource(if (day.isToday) R.drawable.sc_art_r6 else 0)
            lblDay.setTextColor(
                color(
                    when {
                        day.isToday -> R.color.white
                        isSunday || isHoliday -> R.color.sc_danger
                        else -> R.color.sc_ink
                    }
                )
            )
            imgHoliday.isVisible = isHoliday
            lnrDay.setBackgroundColor(
                color(
                    when {
                        isHoliday -> R.color.color_fdf1f0
                        isSunday -> R.color.sc_hol_sunday
                        else -> R.color.white
                    }
                )
            )
            // No line on the outer side of the first column
            lnrDay.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                marginStart = if (isSunday) 0 else topMargin
            }
        }

        private fun color(id: Int) = ContextCompat.getColor(itemView.context, id)
    }

    companion object {
        const val DAYS_OF_WEEK = 7
    }
}
