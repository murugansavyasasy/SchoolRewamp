package com.vs.schoolmessenger.Parent.EventsHolidays.HolidayActivity.Adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.databinding.ItemHolidayBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** A holiday on its [day]. */
class HolidayOn(val day: Calendar, val name: String)

/** The holidays of one month, below the calendar of school and parent. */
class HolidayAdapter(private val holidays: List<HolidayOn>) : RecyclerView.Adapter<HolidayAdapter.HolidayHolder>() {

    override fun getItemCount() = holidays.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        HolidayHolder(ItemHolidayBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: HolidayHolder, position: Int) = holder.bind(holidays[position])

    class HolidayHolder(private val binding: ItemHolidayBinding) : RecyclerView.ViewHolder(binding.root) {

        fun bind(holiday: HolidayOn) = with(binding) {
            lblDay.text = holiday.day.get(Calendar.DAY_OF_MONTH).toString()
            lblMonth.text = holiday.day.format(Constant.MMM_)
            lblName.text = holiday.name
            lblWeekday.text = holiday.day.format(Constant.EEEE)
        }

        private fun Calendar.format(pattern: String) = SimpleDateFormat(pattern, Locale.getDefault()).format(time)
    }
}
