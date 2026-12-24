package com.vs.schoolmessenger.School.AbsenteesReport

import android.content.Context
import android.os.Build
import android.util.AttributeSet
import android.util.TypedValue
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.widget.AppCompatTextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

/**
 * Calendar of the absenteeism report: a month that folds to one week, Sunday first. Days with absentees have a
 * red dot. Its child views are in absentees_report.xml.
 */
class AbsenteesCustomCalender(context: Context, attrs: AttributeSet? = null) : LinearLayout(context, attrs) {

    private val locale = Locale.getDefault()
    private val today = LocalDate.now()
    private val spokenDate = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", locale)

    private lateinit var title: TextView
    private lateinit var previous: View
    private lateinit var next: View
    private lateinit var foldLabel: TextView
    private lateinit var foldIcon: ImageView
    private val rows = mutableListOf<LinearLayout>()

    private var firstDay = LocalDate.MIN
    private var recordDays: Set<LocalDate> = emptySet()
    private var onDayPicked: (LocalDate) -> Unit = {}
    private var onMonthsShown: (Set<YearMonth>) -> Unit = {}

    var selectedDate: LocalDate = today
        private set
    private var isWeek = false
    private var month = YearMonth.from(today)
    private var weekStart = sundayOf(today)

    override fun onFinishInflate() {
        super.onFinishInflate()
        title = findViewById(R.id.lblCalendarTitle)
        previous = findViewById(R.id.imgCalendarPrevious)
        next = findViewById(R.id.imgCalendarNext)
        foldLabel = findViewById(R.id.lblCalendarFold)
        foldIcon = findViewById(R.id.imgCalendarFold)
        previous.setOnClickListener { move(-1) }
        next.setOnClickListener { move(1) }
        findViewById<View>(R.id.lnrCalendarFold).setOnClickListener { fold() }
        addWeekdays(findViewById(R.id.lnrCalendarWeekdays))
        addDays(findViewById(R.id.lnrCalendarDays))
        render()
    }

    /** Days before [firstDay] and after today can't be picked. [onMonthsShown] is called now and on every move. */
    fun setup(firstDay: LocalDate, onDayPicked: (LocalDate) -> Unit, onMonthsShown: (Set<YearMonth>) -> Unit) {
        this.firstDay = firstDay
        this.onDayPicked = onDayPicked
        this.onMonthsShown = onMonthsShown
        show()
    }

    fun setRecordDays(days: Set<LocalDate>) {
        recordDays = days
        render()
    }

    /** Selects [date] and brings it into view. */
    fun select(date: LocalDate) {
        selectedDate = date
        month = YearMonth.from(date)
        weekStart = sundayOf(date)
        show()
        onDayPicked(date)
    }

    private fun sundayOf(date: LocalDate) = date.minusDays((date.dayOfWeek.value % DAYS).toLong())

    private fun move(by: Long) {
        if (isWeek) weekStart = weekStart.plusWeeks(by) else month = month.plusMonths(by)
        show()
    }

    private fun fold() {
        if (isWeek) {
            val inWeek = selectedDate in weekStart..weekStart.plusDays(DAYS - 1L)
            month = YearMonth.from(if (inWeek) selectedDate else weekStart.plusDays(DAYS / 2L))
        } else {
            weekStart = sundayOf(if (YearMonth.from(selectedDate) == month) selectedDate else month.atDay(1))
        }
        isWeek = !isWeek
        show()
    }

    private fun show() {
        render()
        onMonthsShown(
            if (isWeek) setOf(YearMonth.from(weekStart), YearMonth.from(weekStart.plusDays(DAYS - 1L)))
            else setOf(month)
        )
    }

    /** A long weekday name, or a large font size, gets smaller to stay inside its column. */
    private fun addWeekdays(row: LinearLayout) {
        for (column in 0 until DAYS) {
            val label = AppCompatTextView(context).apply {
                text = DayOfWeek.SUNDAY.plus(column.toLong()).getDisplayName(TextStyle.SHORT, locale)
                typeface = ResourcesCompat.getFont(context, R.font.app_font_bold)
                gravity = Gravity.CENTER
                textAlignment = TEXT_ALIGNMENT_CENTER
                includeFontPadding = false
                maxLines = 1
                setAutoSizeTextTypeUniformWithConfiguration(
                    resources.getDimensionPixelSize(R.dimen.six),
                    resources.getDimensionPixelSize(R.dimen.thirteen_sp), 1, TypedValue.COMPLEX_UNIT_PX
                )
                setTextColor(color(if (column == 0) R.color.sc_danger else R.color.sc_ink_secondary))
            }
            row.addView(label, LayoutParams(0, resources.getDimensionPixelSize(R.dimen.thirty), 1f))
        }
    }

    private fun addDays(grid: LinearLayout) {
        val inflater = LayoutInflater.from(context)
        repeat(MAX_ROWS) {
            val row = LinearLayout(context).apply { clipChildren = false }
            repeat(DAYS) { inflater.inflate(R.layout.calendar_day_item_absentees_red, row, true) }
            grid.addView(row)
            rows.add(row)
        }
    }

    private fun render() {
        val start = if (isWeek) weekStart else sundayOf(month.atDay(1))
        val lastDay = if (isWeek) weekStart.plusDays(DAYS - 1L) else month.atEndOfMonth()
        title.text = if (isWeek) weekTitle(start, lastDay) else month.format(pattern("MMMM yyyy"))
        previous.contentDescription =
            context.getString(if (isWeek) R.string.sc_ab_previous_week else R.string.sc_atm_previous_month)
        next.contentDescription =
            context.getString(if (isWeek) R.string.sc_ab_next_week else R.string.sc_atm_next_month)
        foldLabel.setText(if (isWeek) R.string.sc_ab_show_month else R.string.sc_ab_show_week)
        foldIcon.rotation = if (isWeek) 0f else 180f

        rows.forEachIndexed { index, row ->
            val rowStart = start.plusDays(index * DAYS.toLong())
            row.isVisible = rowStart <= lastDay
            for (column in 0 until DAYS) {
                val date = rowStart.plusDays(column.toLong())
                bindDay(row.getChildAt(column), date, isShown = isWeek || YearMonth.from(date) == month)
            }
        }
    }

    private fun pattern(text: String) = DateTimeFormatter.ofPattern(text, locale)

    private fun weekTitle(start: LocalDate, end: LocalDate): String = when {
        start.month == end.month -> start.format(pattern("MMMM yyyy"))
        start.year == end.year -> "${start.format(pattern("MMM"))} – ${end.format(pattern("MMM yyyy"))}"
        else -> "${start.format(pattern("MMM yyyy"))} – ${end.format(pattern("MMM yyyy"))}"
    }

    private fun bindDay(cell: View, date: LocalDate, isShown: Boolean) {
        cell.isInvisible = !isShown
        if (!isShown) return
        val isOpen = date in firstDay..today
        val isSelected = date == selectedDate
        val isToday = date == today
        val hasRecord = date in recordDays

        cell.findViewById<TextView>(R.id.lblDay).apply {
            text = date.dayOfMonth.toString()
            typeface = ResourcesCompat.getFont(
                context, if (isSelected || isToday) R.font.app_font_bold else R.font.app_font_medium
            )
            setTextColor(
                color(
                    when {
                        isSelected -> R.color.white
                        !isOpen -> R.color.sc_atm_day_disabled
                        date.dayOfWeek == DayOfWeek.SUNDAY -> R.color.sc_danger
                        else -> R.color.sc_ink
                    }
                )
            )
            when {
                isSelected -> setBackgroundResource(R.drawable.sc_ob_r12)
                isToday -> setBackgroundResource(R.drawable.sc_ab_today_ring)
                else -> background = null
            }
            backgroundTintList =
                if (isSelected) ContextCompat.getColorStateList(context, R.color.sc_primary_strong) else null
            elevation = if (isSelected) resources.getDimension(R.dimen.four) else 0f
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                outlineSpotShadowColor = color(R.color.sc_primary_strong)
            }
        }
        cell.findViewById<View>(R.id.viewDayDot).apply {
            isVisible = hasRecord
            backgroundTintList =
                ContextCompat.getColorStateList(context, if (isSelected) R.color.white else R.color.sc_danger)
        }

        var spoken = date.format(spokenDate)
        if (hasRecord) spoken = context.getString(R.string.sc_ab_day_recorded_cd, spoken)
        if (isToday) spoken = context.getString(R.string.sc_atm_day_today, spoken)
        if (!isOpen) spoken = context.getString(R.string.sc_atm_day_unavailable, spoken)
        cell.contentDescription = spoken
        cell.isSelected = isSelected
        cell.setOnClickListener { select(date) }
        cell.isEnabled = isOpen
    }

    private fun color(id: Int) = ContextCompat.getColor(context, id)

    private companion object {
        const val DAYS = 7
        const val MAX_ROWS = 6
    }
}
