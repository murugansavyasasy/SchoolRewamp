package com.vs.schoolmessenger.School.AbsenteesMarking

import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.vs.schoolmessenger.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Module 7 redesign: feature-local month calendar of the Mark attendance screen (replaces the shared
 * CustomCalendarFragment there, which is left untouched).
 *
 * - Month title + previous / next month buttons (free month navigation, like the old calendar).
 * - 7 day columns, Sunday first (the design's order); the Sunday column has the soft red background and
 *   red weekday / day numbers. Weekday and month names follow the device locale.
 * - Days outside [minDate]..[maxDate] (AttendanceMark passes today minus 1 year .. today) are grey and
 *   can't be picked. Selected day = brand circle, today = brand ring.
 * - [onDateSelected] is called when the user picks an enabled day.
 */
class AttendanceMarkCalendar(
    private val monthTitle: TextView,
    prevButton: View,
    nextButton: View,
    private val grid: LinearLayout,
    private val minDate: LocalDate,
    private val maxDate: LocalDate,
    selected: LocalDate,
    private val onDateSelected: (LocalDate) -> Unit
) {
    private val context = grid.context
    private val today: LocalDate = LocalDate.now()
    private val locale: Locale = Locale.getDefault()
    private val monthFormatter = DateTimeFormatter.ofPattern("MMMM yyyy", locale)
    private val spokenDateFormatter = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale)

    private val colorInk = ContextCompat.getColor(context, R.color.sc_ink)
    private val colorSunday = ContextCompat.getColor(context, R.color.sc_danger)
    private val colorDisabled = ContextCompat.getColor(context, R.color.sc_atm_day_disabled)
    private val colorWhite = ContextCompat.getColor(context, R.color.white)
    private val fontBold: Typeface? = ResourcesCompat.getFont(context, R.font.anek_latin_bold)
    private val fontMedium: Typeface? = ResourcesCompat.getFont(context, R.font.anek_latin_medium)
    private val selectedElevation = context.resources.getDimension(R.dimen.four)

    /** 6 rows x 7 columns, index = row * 7 + column (column 0 = Sunday). */
    private val cells = arrayOfNulls<View>(CELLS)

    var selectedDate: LocalDate = selected
        private set
    private var visibleMonth: YearMonth = YearMonth.from(selected)

    init {
        buildGrid()
        prevButton.setOnClickListener {
            visibleMonth = visibleMonth.minusMonths(1)
            render()
        }
        nextButton.setOnClickListener {
            visibleMonth = visibleMonth.plusMonths(1)
            render()
        }
        render()
    }

    private fun buildGrid() {
        grid.removeAllViews()
        val inflater = LayoutInflater.from(context)
        for (col in 0 until 7) {
            val column = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                clipChildren = false
                clipToPadding = false
                if (col == 0) setBackgroundResource(R.drawable.sc_atm_sunday_column)
            }
            val weekday = inflater.inflate(R.layout.item_atm_calendar_weekday, column, false) as TextView
            // Locale short weekday name; column 0 = Sunday
            weekday.text = DayOfWeek.SUNDAY.plus(col.toLong()).getDisplayName(TextStyle.SHORT, locale)
            if (col == 0) weekday.setTextColor(colorSunday)
            column.addView(weekday)
            for (row in 0 until ROWS) {
                val cell = inflater.inflate(R.layout.item_atm_calendar_day, column, false)
                column.addView(cell)
                cells[row * 7 + col] = cell
            }
            grid.addView(column, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
        }
    }

    private fun render() {
        monthTitle.text = visibleMonth.format(monthFormatter)
        val offset = visibleMonth.atDay(1).dayOfWeek.value % 7 // Sunday = 0
        val days = visibleMonth.lengthOfMonth()
        val rows = (offset + days + 6) / 7

        for (i in 0 until CELLS) {
            val cell = cells[i] ?: continue
            val dayText = cell.findViewById<TextView>(R.id.txtAtmDay)
            cell.visibility = if (i / 7 < rows) View.VISIBLE else View.GONE

            val day = i - offset + 1
            if (day < 1 || day > days) {
                // empty slot before the 1st / after the last day
                dayText.visibility = View.INVISIBLE
                cell.setOnClickListener(null)
                cell.isClickable = false
                cell.contentDescription = null
                cell.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                continue
            }

            val date = visibleMonth.atDay(day)
            val enabled = !date.isBefore(minDate) && !date.isAfter(maxDate)
            val isSelected = date == selectedDate
            val isToday = date == today
            val isSunday = i % 7 == 0

            dayText.visibility = View.VISIBLE
            dayText.text = day.toString()
            when {
                isSelected -> dayText.setBackgroundResource(R.drawable.sc_atm_day_selected)
                isToday -> dayText.setBackgroundResource(R.drawable.sc_atm_day_today)
                else -> dayText.background = null
            }
            dayText.elevation = if (isSelected) selectedElevation else 0f
            dayText.setTextColor(
                when {
                    isSelected -> colorWhite
                    !enabled -> colorDisabled
                    isSunday -> colorSunday
                    else -> colorInk
                }
            )
            dayText.typeface = if (isSelected || isToday) fontBold else fontMedium

            // Accessibility: "Tuesday 15 December 2026[, today][, not available]" + selected / disabled state
            var spoken = date.format(spokenDateFormatter)
            if (isToday) spoken = context.getString(R.string.sc_atm_day_today, spoken)
            if (!enabled) spoken = context.getString(R.string.sc_atm_day_unavailable, spoken)
            cell.importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
            cell.contentDescription = spoken
            cell.isSelected = isSelected
            cell.isEnabled = enabled
            if (enabled) {
                cell.setOnClickListener { select(date) }
            } else {
                cell.setOnClickListener(null)
                cell.isClickable = false
            }
        }
    }

    // Picking the same day again fires the callback again, like the old calendar (Reports tab reloads)
    private fun select(date: LocalDate) {
        selectedDate = date
        render()
        onDateSelected(date)
    }

    private companion object {
        const val ROWS = 6
        const val CELLS = ROWS * 7
    }
}
