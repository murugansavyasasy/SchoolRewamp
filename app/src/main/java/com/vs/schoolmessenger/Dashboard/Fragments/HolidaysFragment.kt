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
import com.vs.schoolmessenger.Parent.EventsHolidays.HolidayActivity.Adapter.HolidayOn
import com.vs.schoolmessenger.Parent.EventsHolidays.HolidayActivity.Model.Holiday
import com.vs.schoolmessenger.Parent.EventsHolidays.HolidayMonthAdapter
import com.vs.schoolmessenger.Parent.EventsHolidays.HolidayMonthAdapter.Companion.DAYS_OF_WEEK
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.nameAndClass
import com.vs.schoolmessenger.Utils.toLocalDate
import com.vs.schoolmessenger.databinding.HolidaysFragmentBinding
import java.text.DateFormatSymbols
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Calendar
import java.util.Locale

/**
 * Holidays on a month calendar, the same page for school and parent: a tab of the dashboard, or for the
 * parent also a page under a header of its own. Open it with [ofSchool] or [ofParent].
 */
class HolidaysFragment : Fragment() {
    private var _binding: HolidaysFragmentBinding? = null
    private val binding get() = checkNotNull(_binding)
    private lateinit var appViewModel: App
    private val monthAdapter = HolidayMonthAdapter()
    private val month = Calendar.getInstance().apply { set(Calendar.DAY_OF_MONTH, 1) }

    // In order of their days. Null until the server has answered
    private var holidays: List<HolidayOn>? = null

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = HolidaysFragmentBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.lytHeading.isVisible = arguments?.getBoolean(UNDER_HEADER) != true
        binding.lblOwner.text = owner().name
        showWeekdays()
        binding.rcyDays.adapter = monthAdapter
        binding.imgPreviousMonth.setOnClickListener { moveMonth(-1) }
        binding.imgNextMonth.setOnClickListener { moveMonth(1) }
        showMonth()

        appViewModel = ViewModelProvider(this)[App::class.java].apply { init() }
        appViewModel.IsGetHolidayReport?.observe(viewLifecycleOwner) { answer ->
            holidays = answer?.data.orEmpty().mapNotNull(::onItsDay).sortedBy { it.day }.takeIf { answer != null }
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
        appViewModel.IsGetHolidayReport(owner().token.orEmpty(), requireActivity())
    }

    /** Whose holidays: the child, or the school of the staff member. */
    private fun owner(): Owner {
        val context = requireContext()
        if (arguments?.getBoolean(IS_PARENT) == true) {
            val child = SharedPreference.getChildDetails(context)
            return Owner(child?.nameAndClass(context), child?.access_token)
        }
        // Staff with several schools: the first school, as the holidays are the same page for all
        val user = SharedPreference.getUserDetails(context)
        val staff = if (user?.staff_role == Constant.isStaffRole) SharedPreference.getStaffDetails(context)
        else user?.staff_details?.firstOrNull()
        return Owner(staff?.school_name, staff?.access_token)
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
        // DateTimeFormatter: the same digits as the calendar, also in Arabic
        val name = month.toLocalDate().format(DateTimeFormatter.ofPattern(Constant.MMMM_yyyy, Locale.getDefault()))
        val ofMonth = holidays.orEmpty().filter { isInMonth(it.day) }
        binding.lblMonth.text = name
        monthAdapter.show(daysOfMonth(name, ofMonth.groupBy({ it.day.get(Calendar.DAY_OF_MONTH) }, { it.name })))
        if (ofMonth.isEmpty()) showNoHolidays(name) else showHolidays(getString(R.string.sc_hol_in, name), ofMonth)
    }

    private fun showHolidays(title: String, shown: List<HolidayOn>) {
        binding.lytNoHolidays.isVisible = false
        binding.lblHolidays.isVisible = shown.isNotEmpty()
        binding.lblHolidays.text = title
        binding.rcyHolidays.adapter = HolidayAdapter(shown)
    }

    /** A month without holidays: a card that says so, and the next holiday from today. */
    private fun showNoHolidays(monthName: String) {
        val today = LocalDate.now()
        val next = holidays.orEmpty().firstOrNull { it.day.toLocalDate() >= today }
        showHolidays(getString(R.string.sc_hol_next), listOfNotNull(next))
        binding.lytNoHolidays.isVisible = holidays != null
        binding.lblNoHolidays.text = getString(R.string.sc_hol_none, monthName)
        binding.lblNoHolidaysHelp.isVisible = next == null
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

    /** The [holiday] on its API date (yyyy-MM-dd), null when the date cannot be read. */
    private fun onItsDay(holiday: Holiday): HolidayOn? {
        val date: String? = holiday.date // Gson leaves a field null when the API does not send it
        val name: String? = holiday.name
        val parsed = runCatching { SimpleDateFormat(Constant.yyyy_MM_dd, Locale.ENGLISH).parse(date.orEmpty()) }
            .getOrNull() ?: return null
        val day = Calendar.getInstance().apply { time = parsed }
        return HolidayOn(day, name.orEmpty())
    }

    private fun isInMonth(day: Calendar) =
        day.get(Calendar.YEAR) == month.get(Calendar.YEAR) && day.get(Calendar.MONTH) == month.get(Calendar.MONTH)

    private fun showNoAnswer() {
        binding.lytEmpty.showSign(
            getString(R.string.something_went_wrong_please_try_again_later),
            icon = R.drawable.ic_sc_calendar_star_duo, onTryAgain = ::loadHolidays
        )
    }

    private class Owner(val name: CharSequence?, val token: String?)

    companion object {
        /** Fragment result: the server has answered. */
        const val LOADED = "holidays_loaded"
        private const val IS_PARENT = "is_parent"
        private const val UNDER_HEADER = "under_header"

        fun ofSchool() = HolidaysFragment()

        /** [isUnderHeader]: without the title and the child's name, which stand in the header of the page. */
        fun ofParent(isUnderHeader: Boolean = false) = HolidaysFragment().apply {
            arguments = bundleOf(IS_PARENT to true, UNDER_HEADER to isUnderHeader)
        }
    }
}
