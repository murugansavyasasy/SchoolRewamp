package com.vs.schoolmessenger.School.MarkYourAttendance

import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.MarkYourAttendance.DataClass.StaffAttendanceReportData
import com.vs.schoolmessenger.School.MarkYourAttendance.DataClass.StaffAttendanceReportResponse
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.databinding.PunchMyAttendanceBinding

/** Year and month on top, then the days of that month. [onMonth] is called for every pick and for "Try again". */
class MyAttendancePage(
    private val binding: PunchMyAttendanceBinding,
    academicYears: List<AcademicYear>,
    private val onMonth: () -> Unit,
    onDay: (StaffAttendanceReportData) -> Unit
) {
    private val context = binding.root.context
    private val months = AttendanceMonths(academicYears, ScPickerSheet.localeOf(context))
    private val dayAdapter = AttendanceDayAdapter(context, onDay)

    val title get() = months.title
    val request get() = months.request

    init {
        binding.lnrHalves.clipToOutline = true
        binding.rcyDays.adapter = dayAdapter
        binding.lblTryAgain.setOnClickListener { onMonth() }
        binding.lnrYear.setOnClickListener { field ->
            ScDropdown.show(field, months.years, months.years.indexOf(months.year)) {
                months.year = months.years[it]
                onPicked()
            }
        }
        binding.lnrMonth.setOnClickListener { field ->
            ScDropdown.show(field, months.names, months.month) {
                months.month = it
                onPicked()
            }
        }
        showMonth()
    }

    private fun onPicked() {
        showMonth()
        onMonth()
    }

    private fun showMonth() {
        binding.lblYear.showPick(months.year, R.string.sc_pa_year)
        binding.lblMonth.showPick(months.names[months.month], R.string.sc_pa_month)
    }

    private fun TextView.showPick(value: String, @StringRes label: Int) {
        text = value
        contentDescription = "${context.getString(label)}, $value"
    }

    fun clear() {
        dayAdapter.show(emptyList())
        binding.lnrDays.isVisible = false
        binding.lnrEmpty.isVisible = false
    }

    fun show(response: StaffAttendanceReportResponse?) {
        val days = response?.takeIf { it.status }?.data.orEmpty()
        dayAdapter.show(days)
        binding.lnrDays.isVisible = days.isNotEmpty()
        binding.lnrEmpty.isVisible = days.isEmpty()
        binding.lblTryAgain.isVisible = response == null
        binding.lblEmptyHelp.isVisible = response != null
        binding.lblEmptyHelp.text = listOf(response?.message.orEmpty().trim(), context.getString(R.string.sc_pa_pick_month))
            .filter { it.isNotEmpty() }.joinToString("\n")
        binding.lblEmpty.text = if (response == null) context.getString(R.string.Something_went_wrong_Please_try_again)
        else context.getString(R.string.sc_pa_none_in, months.title)
    }
}
