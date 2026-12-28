package com.vs.schoolmessenger.Dashboard.Fragments

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.os.bundleOf
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Parent.EventsHolidays.CalendarDay
import com.vs.schoolmessenger.Parent.EventsHolidays.HolidayActivity.Adapter.HolidayAdapter
import com.vs.schoolmessenger.Parent.EventsHolidays.HolidayActivity.Model.Holiday
import com.vs.schoolmessenger.Parent.EventsHolidays.HolidayMonthAdapter
import com.vs.schoolmessenger.Parent.EventsHolidays.HolidayMonthAdapter.Companion.DAYS_OF_WEEK
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.nameAndClass
import com.vs.schoolmessenger.databinding.ParentHolidaysFragmentBinding
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Holidays of the parent on a month calendar: a tab of the dashboard, or a page under a header of its own
 * ([underHeader]). The school side has [HolidaysFragment].
 */
class ParentHolidaysFragment : Fragment() {
    private var _binding: ParentHolidaysFragmentBinding? = null
    private val binding get() = checkNotNull(_binding)
    private lateinit var appViewModel: App
    private val monthAdapter = HolidayMonthAdapter()
    private val month = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }

    // Null until the server has answered
    private var holidays: List<Holiday>? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = ParentHolidaysFragmentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.lytHeading.isVisible = arguments?.getBoolean(UNDER_HEADER) != true
        binding.lblChild.text = SharedPreference.getChildDetails(requireContext())?.nameAndClass(requireContext())
        showWeekdays()
        binding.rcyDays.adapter = monthAdapter
        binding.imgPreviousMonth.setOnClickListener { moveMonth(-1) }
        binding.imgNextMonth.setOnClickListener { moveMonth(1) }
        showMonth()

        appViewModel = ViewModelProvider(this)[App::class.java].apply { init() }
        appViewModel.IsGetHolidayReport?.observe(viewLifecycleOwner) { answer ->
            holidays = answer?.data.orEmpty().takeIf { answer != null }
            showMonth()
            if (answer == null) showNoAnswer()
            parentFragmentManager.setFragmentResult(LOADED, Bundle.EMPTY)
        }
        loadHolidays()
    }

    override fun onDestroyView() {
        binding.rcyDays.adapter = null
        _binding = null
        super.onDestroyView()
    }

    private fun loadHolidays() {
        binding.lytEmpty.root.isVisible = false
        val token = SharedPreference.getChildDetails(requireContext())?.access_token ?: return
        appViewModel.IsGetHolidayReport(token, requireActivity())
    }

    private fun showWeekdays() {
        val names = DateFormatSymbols(Locale.getDefault()).shortWeekdays
        for (day in Calendar.SUNDAY..Calendar.SATURDAY) {
            val label = layoutInflater.inflate(R.layout.item_holiday_weekday, binding.lnrWeekdays, false) as TextView
            label.text = names[day]
            if (day == Calendar.SUNDAY) label.setTextColor(ContextCompat.getColor(requireContext(), R.color.sc_danger))
            binding.lnrWeekdays.addView(label)
        }
    }

    private fun moveMonth(months: Int) {
        month.add(Calendar.MONTH, months)
        showMonth()
    }

    private fun showMonth() {
        val name = SimpleDateFormat(Constant.MMMM_yyyy, Locale.getDefault()).format(month.time)
        val ofMonth = holidays.orEmpty().mapNotNull { holiday -> dayInMonth(holiday.date)?.let { it to holiday } }
            .sortedBy { it.first }
        binding.lblMonth.text = name
        monthAdapter.show(daysOfMonth(name, ofMonth.groupBy({ it.first }, { it.second.name })))
        binding.lblHolidays.isVisible = holidays != null
        binding.lblHolidays.text = getString(if (ofMonth.isEmpty()) R.string.sc_hol_none else R.string.sc_hol_in, name)
        binding.rcyHolidays.adapter = HolidayAdapter(ofMonth.map { it.second })
    }

    /** Whole weeks: empty boxes stand before the first and after the last day. */
    private fun daysOfMonth(monthName: String, holidays: Map<Int, List<String>>): List<CalendarDay> {
        val today = Calendar.getInstance()
        val isThisMonth = isInMonth(today)
        val emptyBefore = month.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val lastDay = month.getActualMaximum(Calendar.DAY_OF_MONTH)
        val weeks = (emptyBefore + lastDay + DAYS_OF_WEEK - 1) / DAYS_OF_WEEK
        return List(weeks * DAYS_OF_WEEK) { box ->
            val number = (box - emptyBefore + 1).takeIf { it in 1..lastDay }
            CalendarDay(
                number = number,
                label = number?.let { "$it $monthName" }.orEmpty(),
                isToday = isThisMonth && number == today.get(Calendar.DAY_OF_MONTH),
                holidays = holidays[number].orEmpty()
            )
        }
    }

    /** The day of an API date (yyyy-MM-dd) in the shown month, else null. */
    private fun dayInMonth(date: String?): Int? {
        val parsed = runCatching { SimpleDateFormat(Constant.yyyy_MM_dd, Locale.ENGLISH).parse(date.orEmpty()) }.getOrNull()
            ?: return null
        val day = Calendar.getInstance().apply { time = parsed }
        return day.get(Calendar.DAY_OF_MONTH).takeIf { isInMonth(day) }
    }

    private fun isInMonth(day: Calendar) =
        day.get(Calendar.YEAR) == month.get(Calendar.YEAR) && day.get(Calendar.MONTH) == month.get(Calendar.MONTH)

    private fun showNoAnswer() {
        binding.lytEmpty.showSign(
            getString(R.string.something_went_wrong_please_try_again_later),
            icon = R.drawable.ic_sc_calendar_star_duo, onTryAgain = ::loadHolidays
        )
    }

    companion object {
        /** Fragment result: the server has answered. */
        const val LOADED = "holidays_loaded"
        private const val UNDER_HEADER = "under_header"

        /** Without the title and the child's name, which stand in the header of the page. */
        fun underHeader() = ParentHolidaysFragment().apply { arguments = bundleOf(UNDER_HEADER to true) }
    }
}
