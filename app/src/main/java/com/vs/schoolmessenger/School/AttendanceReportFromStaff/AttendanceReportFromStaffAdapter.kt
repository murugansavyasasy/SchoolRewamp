package com.vs.schoolmessenger.School.AttendanceReportFromStaff

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.SchoolStrength.StrengthBarView
import com.vs.schoolmessenger.School.SchoolStrength.StrengthStyle
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.databinding.ItemAttendanceCountsBinding
import com.vs.schoolmessenger.databinding.ItemAttendanceStatusBinding
import com.vs.schoolmessenger.databinding.ItemAttendanceSummaryBinding
import com.vs.schoolmessenger.databinding.ItemStaffAttendanceBinding
import com.vs.schoolmessenger.databinding.ItemStaffAttendateDateReportBinding
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale

/** One line of the report. */
sealed class AttendanceRow {
    data class Summary(val stat: StatDataClass) : AttendanceRow()
    data class Day(val date: String, val stat: StatDataClass?) : AttendanceRow()
    data class Staff(val detail: AttendanceDetailDataClass) : AttendanceRow()

    companion object {
        /** The counts are about everyone, so they are left out for one staff member. */
        fun of(data: List<AttendanceStaffDataClass>, isAllStaff: Boolean): List<AttendanceRow> {
            val days = data.flatMap { it.all_attd.orEmpty().toList() }
            if (days.isEmpty()) return emptyList()
            val summary = data.firstNotNullOfOrNull { it.overall_stat }?.takeIf { isAllStaff }
            // with a single day the summary already has the counts of that day
            val hasDayCounts = isAllStaff && (days.size > 1 || summary == null)
            return listOfNotNull(summary?.let(::Summary)) + days.flatMap { (date, attendance) ->
                listOf(Day(date, attendance.stat.takeIf { hasDayCounts })) + attendance.attd_details.orEmpty().map(::Staff)
            }
        }
    }
}

class AttendanceReportFromStaffAdapter(
    context: Context,
    private val onPresentStaff: (AttendanceDetailDataClass) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val style = StrengthStyle(context)
    private val apiFormat = SimpleDateFormat(AttendanceDays.API_PATTERN, Locale.ENGLISH)
    private val dayFormat = SimpleDateFormat("EEE, MMM d, yyyy", ScPickerSheet.localeOf(context))
    private var rows = emptyList<AttendanceRow>()

    fun show(rows: List<AttendanceRow>) {
        this.rows = rows
        notifyDataSetChanged()
    }

    override fun getItemCount() = rows.size

    override fun getItemViewType(position: Int) = when (rows[position]) {
        is AttendanceRow.Summary -> TYPE_SUMMARY
        is AttendanceRow.Day -> TYPE_DAY
        is AttendanceRow.Staff -> TYPE_STAFF
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            TYPE_SUMMARY -> SummaryHolder(ItemAttendanceSummaryBinding.inflate(inflater, parent, false))
            TYPE_DAY -> DayHolder(ItemStaffAttendateDateReportBinding.inflate(inflater, parent, false))
            else -> StaffHolder(ItemStaffAttendanceBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is AttendanceRow.Summary -> (holder as SummaryHolder).bind(row.stat)
            is AttendanceRow.Day -> (holder as DayHolder).bind(row)
            is AttendanceRow.Staff -> (holder as StaffHolder).bind(row.detail)
        }
    }

    private fun showCounts(counts: ItemAttendanceCountsBinding, stat: StatDataClass) {
        val context = counts.root.context
        style.showCount(counts.lblPresent, context.getString(R.string.present), stat.present.toString(), colorOf(context, R.color.sc_success))
        style.showCount(counts.lblAbsent, context.getString(R.string.absent), stat.absent.toString(), colorOf(context, R.color.sc_danger))
        style.showCount(counts.lblNotMarked, context.getString(R.string.sc_sar_not_marked), stat.not_marked.toString(), style.other)
    }

    private fun colorOf(context: Context, color: Int) = ContextCompat.getColor(context, color)

    inner class SummaryHolder(private val binding: ItemAttendanceSummaryBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(stat: StatDataClass) {
            val context = binding.root.context
            showCounts(binding.counts, stat)
            binding.barSummary.setParts(
                StrengthBarView.Part(stat.present, colorOf(context, R.color.sc_success)),
                StrengthBarView.Part(stat.absent, colorOf(context, R.color.sc_danger)),
                StrengthBarView.Part(stat.not_marked, style.other)
            )
        }
    }

    inner class DayHolder(private val binding: ItemStaffAttendateDateReportBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(row: AttendanceRow.Day) {
            binding.lblDate.text = displayDate(row.date)
            binding.counts.root.isVisible = row.stat != null
            row.stat?.let { showCounts(binding.counts, it) }
        }

        private fun displayDate(date: String): String = try {
            apiFormat.parse(date)?.let(dayFormat::format) ?: date
        } catch (_: ParseException) {
            date // shown as the API sent it
        }
    }

    inner class StaffHolder(private val binding: ItemStaffAttendanceBinding) : RecyclerView.ViewHolder(binding.root) {

        private val context = binding.root.context

        fun bind(detail: AttendanceDetailDataClass) {
            val name = detail.name.orEmpty().trim()
            binding.lblInitials.text = Constant.getFirstLetters(name)
            binding.lblStaffName.text = name
            binding.lblStaffRole.text = detail.title
            binding.lblStaffRole.isVisible = detail.title.isNotBlank()
            showValue(binding.lblCheckIn, R.string.sc_sar_check_in, detail.in_time)
            showValue(binding.lblCheckOut, R.string.sc_sar_check_out, detail.out_time)
            showValue(binding.lblDuration, R.string.Duration, durationOf(detail.working_hours))

            val sessions = detail.attendance_type.orEmpty()
            binding.lnrStatus.removeAllViews()
            sessions.forEach { (session, status) -> addStatus(session, status, sessions.size) }
            // only someone who was present has punches to show
            val isPresent = sessions.values.any { it.equals(PRESENT, ignoreCase = true) }
            binding.root.setOnClickListener(if (isPresent) { _ -> onPresentStaff(detail) } else null)
            binding.root.isClickable = isPresent
        }

        private fun showValue(view: TextView, label: Int, value: String?) {
            view.isVisible = !value.isNullOrBlank()
            view.text = style.withBold("${context.getString(label)} ", value.orEmpty())
        }

        private fun durationOf(hours: String?): String? {
            val isPlainNumber = (hours?.trim()?.toDoubleOrNull() ?: 0.0) > 0
            return if (isPlainNumber) context.getString(R.string.sc_sar_hours, hours) else hours
        }

        private fun addStatus(session: String, status: String, sessionCount: Int) {
            val tag = ItemAttendanceStatusBinding.inflate(LayoutInflater.from(context), binding.lnrStatus, true)
            val color = colorOf(
                context, when {
                    status.equals(PRESENT, ignoreCase = true) -> R.color.sc_success
                    status.equals(ABSENT, ignoreCase = true) -> R.color.sc_danger
                    else -> R.color.sc_ink_secondary
                }
            )
            tag.lblSession.text = session
            tag.lblSession.setBackgroundColor(color)
            tag.lblStatus.text = status
            tag.lblStatus.setTextColor(color)
            tag.root.background = GradientDrawable().apply {
                cornerRadius = context.resources.getDimension(R.dimen.eight)
                setColor(ColorUtils.setAlphaComponent(color, SOFT_ALPHA))
            }
            tag.root.clipToOutline = true
            if (binding.lnrStatus.childCount < sessionCount) {
                tag.root.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                    marginEnd = context.resources.getDimensionPixelSize(R.dimen.six)
                }
            }
        }
    }

    private companion object {
        const val TYPE_SUMMARY = 0
        const val TYPE_DAY = 1
        const val TYPE_STAFF = 2
        const val SOFT_ALPHA = 24

        // attendance_type values of the API
        const val PRESENT = "Present"
        const val ABSENT = "Absent"
    }
}
