package com.vs.schoolmessenger.Parent.Attendance.AttendanceReport

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.Attendance.AttendanceMark
import com.vs.schoolmessenger.Parent.Attendance.DayAttendance
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.LeaveRequests.colourWith
import com.vs.schoolmessenger.School.LeaveRequests.softenWith
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.toLocalDate
import com.vs.schoolmessenger.databinding.ItemAbsentDayBinding
import java.time.LocalDate

/** The days a child was absent, each with its place in the week. */
class AttendanceReportAdapter : RecyclerView.Adapter<AttendanceReportAdapter.DayHolder>() {

    private var days: List<AttendanceReportStudentData> = emptyList()

    @SuppressLint("NotifyDataSetChanged") // the search replaces the whole list
    fun show(days: List<AttendanceReportStudentData>) {
        this.days = days
        notifyDataSetChanged()
    }

    override fun getItemCount() = days.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        DayHolder(ItemAbsentDayBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: DayHolder, position: Int) = holder.bind(days[position])

    class DayHolder(private val binding: ItemAbsentDayBinding) : RecyclerView.ViewHolder(binding.root) {

        private val letters = List(DAYS_OF_WEEK) {
            (LayoutInflater.from(itemView.context).inflate(R.layout.item_week_letter, binding.lytWeek, false) as TextView)
                .also(binding.lytWeek::addView)
        }

        fun bind(day: AttendanceReportStudentData) {
            binding.lblDate.text = Constant.convertDateTimeFormat(day.date.orEmpty())
            binding.lblDay.text = listOfNotNull(day.day, absentHalf(day)).filter { it.isNotBlank() }.joinToString(", ")
            val date = day.date.toLocalDate(Constant.ddMMyyyy)
            binding.lytWeek.isVisible = date != null
            date?.let(::showWeek)
        }

        /** "Second half" when the child was there for the other half; null for a whole day. */
        private fun absentHalf(day: AttendanceReportStudentData): String? {
            val (first, second) = DayAttendance.of(day.type)
            return when {
                first == second -> null
                first == AttendanceMark.ABSENT -> itemView.context.getString(R.string.sc_atm_first_half)
                second == AttendanceMark.ABSENT -> itemView.context.getString(R.string.sc_atm_second_half)
                else -> null
            }
        }

        private fun showWeek(date: LocalDate) {
            val locale = ScPickerSheet.localeOf(itemView.context)
            val monday = date.minusDays(date.dayOfWeek.ordinal.toLong())
            letters.forEachIndexed { index, letter ->
                val weekday = monday.plusDays(index.toLong())
                val isAbsent = weekday == date
                letter.text = weekday.format("EEEEE", locale)
                letter.softenWith(if (isAbsent) R.color.sc_danger else R.color.sc_field)
                letter.colourWith(if (isAbsent) R.color.white else R.color.sc_ink_muted)
            }
        }
    }

    private companion object {
        const val DAYS_OF_WEEK = 7
    }
}
