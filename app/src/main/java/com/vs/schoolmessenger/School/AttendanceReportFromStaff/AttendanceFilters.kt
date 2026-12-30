package com.vs.schoolmessenger.School.AttendanceReportFromStaff

import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.NameAndIds
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.ScDatePickerDialog
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.ToastManager
import com.vs.schoolmessenger.databinding.StaffAttendanceFiltersBinding
import java.text.SimpleDateFormat
import java.util.Calendar

/** What the report API is asked for; no staff id means everyone. */
data class AttendanceRequest(val fromDate: String, val toDate: String, val staffId: Int?)

/** From date, to date and staff member. Every change is reported to [onChange]. */
class AttendanceFilters(
    private val binding: StaffAttendanceFiltersBinding,
    private val onChange: (AttendanceRequest) -> Unit
) {

    private val context = binding.root.context
    private val locale = ScPickerSheet.localeOf(context)
    private val days = AttendanceDays()
    private val dateFormat = SimpleDateFormat("MMM d, yyyy", locale)
    private val ribbon = DayRibbonAdapter(days, locale, ::pickDay, ::openCalendar)
    private var range = DayRange()
    private var staff: NameAndIds? = null

    /** From the staff list API; until it is loaded the menu only has "View All Staff". */
    var staffList: List<NameAndIds> = emptyList()

    val isOneDay get() = range.isOneDay

    val request
        get() = AttendanceRequest(days.apiDate(range.from), days.apiDate(range.to), staff?.id)

    init {
        showRequired(binding.lblFrom, R.string.fromdatewithman)
        showRequired(binding.lblTo, R.string.todatewithman)
        showRequired(binding.lblSelectStaff, R.string.select_staff_with_man)
        binding.rcyDays.layoutManager = LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, true)
        binding.rcyDays.itemAnimator = null
        binding.rcyDays.addItemDecoration(DayBandDecoration(context, ribbon))
        binding.rcyDays.adapter = ribbon
        // otherwise it takes the focus on opening and the page scrolls down to it
        binding.rcyDays.isFocusableInTouchMode = false
        // a day has some room around it, so the ribbon starts a little outside the page
        val side = context.resources.getDimensionPixelSize(R.dimen.sc_page_gutter) -
                context.resources.getDimensionPixelSize(R.dimen.six)
        binding.rcyDays.setPaddingRelative(side, 0, side, 0)
        binding.lnrFrom.setOnClickListener { changeDate(isFrom = true) }
        binding.lnrTo.setOnClickListener { changeDate(isFrom = false) }
        binding.lnrStaff.setOnClickListener { StaffMenu.show(it, staffList, staff, ::pickStaff) }
        showRange(range)
        showStaff()
    }

    private fun showRequired(view: TextView, @StringRes label: Int) {
        val text = SpannableString(context.getString(label))
        val red = ForegroundColorSpan(ContextCompat.getColor(context, R.color.sc_danger))
        text.setSpan(red, text.length - 1, text.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        view.text = text
    }

    private fun showRange(newRange: DayRange) {
        range = newRange
        binding.lblFromDate.text = dateFormat.format(days.at(range.from).time)
        binding.lblToDate.text = dateFormat.format(days.at(range.to).time)
        binding.lnrFrom.isSelected = range.isPickingFrom
        binding.lnrTo.isSelected = !range.isPickingFrom
        binding.lblTapDay.setText(if (range.isPickingFrom) R.string.sc_sar_tap_from else R.string.sc_sar_tap_to)
        ribbon.show(range)
    }

    private fun changeDate(isFrom: Boolean) {
        showRange(range.copy(isPickingFrom = isFrom))
        openCalendar()
    }

    private fun pickDay(daysAgo: Int) {
        if (!range.allows(daysAgo)) {
            ToastManager.showToast(
                context,
                if (range.isPickingFrom) R.string.from_date_cannot_be_after_to_date
                else R.string.to_date_cannot_be_before_from_date
            )
            return
        }
        showRange(range.pick(daysAgo))
        onChange(request)
    }

    private fun openCalendar() {
        val start = days.at(if (range.isPickingFrom) range.from else range.to)
        val picker = ScDatePickerDialog(
            context,
            { _, year, month, day ->
                val daysAgo = days.daysAgo(year, month, day)
                pickDay(daysAgo)
                binding.rcyDays.scrollToPosition(daysAgo)
            },
            start.get(Calendar.YEAR), start.get(Calendar.MONTH), start.get(Calendar.DAY_OF_MONTH),
            startsEmpty = true
        )
        // the from date cannot come after the to date
        if (!range.isPickingFrom) picker.datePicker.minDate = days.at(range.from).timeInMillis
        picker.datePicker.maxDate = days.at(if (range.isPickingFrom) range.to else 0).timeInMillis
        picker.show()
    }

    private fun pickStaff(picked: NameAndIds?) {
        staff = picked
        showStaff()
        onChange(request)
    }

    private fun showStaff() {
        binding.avatar.show(staff)
        binding.lblStaff.text = staff?.name ?: context.getString(R.string.sc_sar_all_staff)
    }
}
