package com.vs.schoolmessenger.School.MarkYourAttendance

import android.content.Context
import android.text.SpannableStringBuilder
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.text.inSpans
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.AttendanceReportFromStaff.AttendanceDays
import com.vs.schoolmessenger.School.AttendanceReportFromStaff.AttendanceStatus
import com.vs.schoolmessenger.School.LeaveRequests.softenWith
import com.vs.schoolmessenger.School.MarkYourAttendance.DataClass.StaffAttendanceReportData
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.databinding.ItemPunchDayBinding
import com.vs.schoolmessenger.databinding.ItemPunchDayTimeBinding
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** The days of a month with their sessions and times; a tap opens the punches of that day. */
class AttendanceDayAdapter(context: Context, private val onDay: (StaffAttendanceReportData) -> Unit) :
    RecyclerView.Adapter<AttendanceDayAdapter.DayHolder>() {

    private val apiFormat = SimpleDateFormat(AttendanceDays.API_PATTERN, Locale.ENGLISH)
    private val dayFormat = SimpleDateFormat("dd", ScPickerSheet.localeOf(context))
    private val weekdayFormat = SimpleDateFormat("EEE", ScPickerSheet.localeOf(context))
    private var days = emptyList<StaffAttendanceReportData>()

    fun show(days: List<StaffAttendanceReportData>) {
        this.days = days
        notifyDataSetChanged()
    }

    override fun getItemCount() = days.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        DayHolder(ItemPunchDayBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: DayHolder, position: Int) = holder.bind(days[position])

    private fun dateOf(date: String): Date? = try {
        apiFormat.parse(date)
    } catch (_: ParseException) {
        null // the tile then shows the date as the API sent it
    }

    inner class DayHolder(private val binding: ItemPunchDayBinding) : RecyclerView.ViewHolder(binding.root) {

        private val context = binding.root.context

        init {
            binding.lnrHalves.clipToOutline = true
            binding.checkIn.label(R.drawable.ic_sc_sign_in_bold, R.string.sc_sar_check_in)
            binding.checkOut.label(R.drawable.ic_sc_sign_out_bold, R.string.sc_sar_check_out)
            binding.duration.label(R.drawable.ic_sc_pt_timer, R.string.Duration)
        }

        fun bind(day: StaffAttendanceReportData) {
            val apiDate = day.date.orEmpty()
            val date = dateOf(apiDate)
            binding.lblDay.text = date?.let(dayFormat::format) ?: apiDate
            binding.lblWeekday.text = date?.let(weekdayFormat::format)
            binding.lblWeekday.isVisible = date != null
            binding.lblName.text = day.name.orEmpty().trim()
            binding.lblRole.text = day.role
            binding.lblRole.isVisible = day.role.orEmpty().isNotBlank()
            showSessions(day.attendance_type.orEmpty())
            binding.checkIn.lblTime.showOrDash(day.in_time.orEmpty())
            binding.checkOut.lblTime.showOrDash(day.out_time.orEmpty())
            binding.duration.lblTime.showOrDash(AttendanceStatus.hoursOf(context, day.working_hours))
            binding.root.setOnClickListener { onDay(day) }
        }

        private fun ItemPunchDayTimeBinding.label(@DrawableRes icon: Int, @StringRes label: Int) {
            imgTime.setImageResource(icon)
            lblTimeLabel.setText(label)
        }

        private fun TextView.showOrDash(value: String) {
            text = value.trim().ifEmpty { NO_TIME }
        }

        /** Two halves of a day, or one full bar for the full day and for a session that is added later. */
        private fun showSessions(sessions: Map<String, String>) {
            val fullDay = sessions.entries.firstOrNull { it.key != FIRST_HALF && it.key != SECOND_HALF }
            binding.lnrStatus.isVisible = sessions.isNotEmpty()
            binding.lblSecondHalf.isVisible = fullDay == null
            if (fullDay != null) {
                binding.lblFirstHalf.showSession(fullDay.key, fullDay.value)
            } else {
                binding.lblFirstHalf.showSession(FIRST_HALF, sessions[FIRST_HALF])
                binding.lblSecondHalf.showSession(SECOND_HALF, sessions[SECOND_HALF])
            }
            binding.lblStatus.text = statusText(if (fullDay != null) listOf(fullDay.value) else sessions.values.distinct())
        }

        private fun TextView.showSession(code: String, status: String?) {
            text = if (status == null) "" else code
            softenWith(if (status == null) R.color.sc_tp_track else AttendanceStatus.colorOf(status))
        }

        private fun statusText(statuses: List<String>) = SpannableStringBuilder().apply {
            statuses.forEach { status ->
                if (isNotEmpty()) append("\n")
                val color = ContextCompat.getColor(context, AttendanceStatus.colorOf(status))
                inSpans(ForegroundColorSpan(color)) { append(status) }
            }
        }
    }

    private companion object {
        // attendance_type keys of the API; the full day is "FD"
        const val FIRST_HALF = "FH"
        const val SECOND_HALF = "SH"
        const val NO_TIME = "-"
    }
}
