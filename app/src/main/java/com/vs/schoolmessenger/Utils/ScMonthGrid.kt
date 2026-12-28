package com.vs.schoolmessenger.Utils

import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.annotation.LayoutRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.vs.schoolmessenger.R
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * The month calendar inside every date sheet: month arrows, Sunday-first days and a quick jump (tap the month name,
 * then pick a year and a month). The sheet decides what is picked, asked through [isPicked] and [isBand].
 * [isPeriodLook]: for a period, with a brand coloured band that starts and ends inside the picked days.
 * [layoutId]: where the month name and the arrows stand; the page look is sc_month_grid_inline.
 */
class ScMonthGrid(
    context: Context,
    private val locale: Locale,
    private val isPeriodLook: Boolean = false,
    @LayoutRes private val layoutId: Int = R.layout.sc_month_grid
) : LinearLayout(context) {

    /** First and last day that can be picked; null = open. */
    var first: Calendar? = null
    var last: Calendar? = null

    var isPicked: (Calendar) -> Boolean = { false }

    /** Days on the soft band: the picked day's week, or the days inside a period. */
    var isBand: (Calendar) -> Boolean = { false }
    var onDay: (Calendar) -> Unit = {}

    private enum class Page { DAYS, YEARS, MONTHS }

    private var page = Page.DAYS
    private val today = ScPickerSheet.day(System.currentTimeMillis())
    private var shown = monthOf(today)

    private val prev: View
    private val next: View
    private val title: TextView
    private val caret: View
    private val weekDays: LinearLayout
    private val days: LinearLayout
    private val jumpScroll: ScrollView
    private val jump: LinearLayout

    init {
        orientation = VERTICAL
        LayoutInflater.from(context).inflate(layoutId, this, true)
        prev = findViewById(R.id.imgGridPrev)
        next = findViewById(R.id.imgGridNext)
        title = findViewById(R.id.lblGridMonth)
        caret = findViewById(R.id.imgGridCaret)
        weekDays = findViewById(R.id.lnrGridWeek)
        days = findViewById(R.id.lnrGridDays)
        jumpScroll = findViewById(R.id.scrGridJump)
        jump = findViewById(R.id.lnrGridJump)
        prev.setOnClickListener { step(-1) }
        next.setOnClickListener { step(1) }
        findViewById<View>(R.id.lnrGridMonth).setOnClickListener {
            page = if (page == Page.DAYS) Page.YEARS else Page.DAYS
            render()
        }
        buildWeekDays()
        if (isPeriodLook && layoutId == R.layout.sc_month_grid) applyPeriodLook()
    }

    private fun applyPeriodLook() {
        caret.visibility = View.GONE
        listOf(prev, next).forEach { arrow ->
            arrow.setBackgroundResource(R.drawable.sc_atm_round_soft)
            (arrow as ImageView).setColorFilter(color(R.color.sc_primary_strong))
        }
    }

    /** Shows the month of [day]. */
    fun open(day: Calendar) {
        shown = inLimits(monthOf(day))
        render()
    }

    private fun monthOf(day: Calendar) = (day.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }

    /** [month], or the nearest month with a day that can be picked. */
    private fun inLimits(month: Calendar): Calendar {
        val from = first?.let { monthOf(it) }
        val to = last?.let { monthOf(it) }
        return when {
            to != null && month.after(to) -> to
            from != null && month.before(from) -> from
            else -> month
        }
    }

    private fun moved(by: Int) = (shown.clone() as Calendar).apply {
        add(if (page == Page.MONTHS) Calendar.YEAR else Calendar.MONTH, by)
    }

    private fun step(by: Int) {
        shown = inLimits(moved(by))
        render()
    }

    private fun color(id: Int) = ContextCompat.getColor(context, id)
    private fun px(id: Int) = resources.getDimensionPixelSize(id)

    private fun label(value: String, size: Float, font: Int, colour: Int) = TextView(context).apply {
        gravity = Gravity.CENTER
        includeFontPadding = false
        maxLines = 1
        text = value
        textSize = size
        typeface = ResourcesCompat.getFont(context, font)
        setTextColor(color(colour))
    }

    private fun buildWeekDays() {
        val names = SimpleDateFormat(if (isPeriodLook) "EEE" else "EEEEE", locale)
        val cal = Calendar.getInstance()
        for (i in 0 until 7) {
            cal.set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY + i)
            val colour = if (i == 0 && !isPeriodLook) R.color.sc_pt_sunday else R.color.sc_ink_secondary
            weekDays.addView(
                label(names.format(cal.time), 12.5f, R.font.app_font_bold, colour),
                LayoutParams(0, LayoutParams.MATCH_PARENT, 1f)
            )
        }
    }

    fun render() {
        val onDays = page == Page.DAYS
        title.text = SimpleDateFormat(if (page == Page.MONTHS) "yyyy" else "MMMM yyyy", locale).format(shown.time)
        caret.rotation = if (onDays) 0f else 180f
        weekDays.visibility = if (onDays) View.VISIBLE else View.GONE
        days.visibility = weekDays.visibility
        jumpScroll.visibility = if (onDays) View.GONE else View.VISIBLE
        arrow(prev, first, -1)
        arrow(next, last, 1)
        when (page) {
            Page.DAYS -> renderDays()
            Page.YEARS -> renderYears()
            Page.MONTHS -> renderMonths()
        }
    }

    /** An arrow is off when nothing past [limit] can be picked; the year list needs no arrows. */
    private fun arrow(view: View, limit: Calendar?, by: Int) {
        val to = moved(by)
        val open = when {
            limit == null -> true
            page == Page.MONTHS -> (to.get(Calendar.YEAR) - limit.get(Calendar.YEAR)) * by <= 0
            else -> to.compareTo(monthOf(limit)) * by <= 0
        }
        view.isEnabled = open
        view.alpha = if (open) 1f else 0.3f
        view.visibility = if (page == Page.YEARS) View.INVISIBLE else View.VISIBLE
    }

    private fun renderDays() {
        val blank = shown.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
        val count = shown.getActualMaximum(Calendar.DAY_OF_MONTH)
        val rowH = px(R.dimen.sc_pt_day_h)
        val size = px(R.dimen.sc_pt_day)
        val edge = px(R.dimen.four)
        val spoken = SimpleDateFormat("d MMMM yyyy", locale)

        days.removeAllViews()
        for (r in 0 until (blank + count + 6) / 7) {
            val row = FrameLayout(context)
            val cells = LinearLayout(context).apply { setPadding(edge, 0, edge, 0) }
            var bandFrom = -1
            var bandTo = -1
            var isStartInRow = false
            var isEndInRow = false
            for (c in 0 until 7) {
                val cell = FrameLayout(context)
                cells.addView(cell, LayoutParams(0, rowH, 1f))
                val d = r * 7 + c - blank + 1
                if (d !in 1..count) continue
                val day = (shown.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, d) }
                val open = first?.after(day) != true && last?.before(day) != true
                val on = isPicked(day)
                val isToday = day.timeInMillis == today.timeInMillis
                val inBand = isBand(day)
                if (inBand) {
                    if (bandFrom < 0) {
                        bandFrom = c
                        isStartInRow = on
                    }
                    bandTo = c
                    isEndInRow = on
                }
                val isInsidePeriod = isPeriodLook && inBand && !on
                val number = label(
                    d.toString(), 15.5f,
                    if (on || isToday || isInsidePeriod) R.font.app_font_bold else R.font.app_font_medium,
                    when {
                        on -> R.color.white
                        !open -> R.color.sc_pt_day_past
                        isToday || isInsidePeriod -> R.color.sc_primary_strong
                        c == 0 && !isPeriodLook -> R.color.sc_pt_sunday
                        else -> R.color.sc_ink
                    }
                )
                if (on) number.setBackgroundResource(R.drawable.sc_pt_day_on)
                else if (isToday) number.setBackgroundResource(R.drawable.sc_pt_day_today)
                cell.addView(number, FrameLayout.LayoutParams(size, size, Gravity.CENTER))
                cell.contentDescription = spoken.format(day.time)
                cell.isSelected = on
                cell.isEnabled = open
                if (open) cell.setOnClickListener {
                    onDay(day)
                    render()
                }
            }
            if (bandFrom >= 0 && isPeriodLook) {
                row.addView(
                    periodBand(bandFrom, bandTo, isStartInRow, isEndInRow, edge),
                    FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, size, Gravity.CENTER_VERTICAL)
                )
            } else if (bandFrom >= 0) row.addView(band(bandFrom, bandTo, edge))
            row.addView(cells, FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, rowH))
            days.addView(row, LayoutParams(LayoutParams.MATCH_PARENT, rowH))
        }
    }

    /** Soft band under the cells [from]..[to] of a row. */
    private fun band(from: Int, to: Int, edge: Int) = LinearLayout(context).apply {
        setPadding(if (from == 0) 0 else edge, 0, if (to == 6) 0 else edge, 0)
        if (from > 0) addView(View(context), LayoutParams(0, 1, from.toFloat()))
        addView(
            View(context).apply { setBackgroundResource(R.drawable.sc_pt_week_band) },
            LayoutParams(0, LayoutParams.MATCH_PARENT, (to - from + 1).toFloat())
        )
        if (to < 6) addView(View(context), LayoutParams(0, 1, (6 - to).toFloat()))
    }

    /** The band of a period: from the middle of its first day to the middle of its last, or the whole row between. */
    private fun periodBand(from: Int, to: Int, isStart: Boolean, isEnd: Boolean, edge: Int) = LinearLayout(context).apply {
        val before = from + if (isStart) 0.5f else 0f
        val after = 6 - to + if (isEnd) 0.5f else 0f
        setPadding(if (before == 0f) 0 else edge, 0, if (after == 0f) 0 else edge, 0)
        addView(View(context), LayoutParams(0, 1, before))
        addView(
            View(context).apply { setBackgroundResource(R.drawable.sc_pt_week_band) },
            LayoutParams(0, LayoutParams.MATCH_PARENT, 7 - before - after)
        )
        addView(View(context), LayoutParams(0, 1, after))
    }

    private fun renderYears() {
        val now = shown.get(Calendar.YEAR)
        val from = first?.get(Calendar.YEAR) ?: minOf(now, today.get(Calendar.YEAR) - YEARS_BACK)
        val to = last?.get(Calendar.YEAR) ?: maxOf(now, today.get(Calendar.YEAR) + YEARS_AHEAD)
        val years = (from..to).toList()
        fillJump(4, years.map { it.toString() }, { true }, now - from) {
            shown = inLimits((shown.clone() as Calendar).apply { set(Calendar.YEAR, years[it]) })
            page = Page.MONTHS
            render()
        }
    }

    private fun renderMonths() {
        val months = (0..11).map { (shown.clone() as Calendar).apply { set(Calendar.MONTH, it) } }
        val name = SimpleDateFormat("LLL", locale)
        fillJump(3, months.map { name.format(it.time) }, { inLimits(months[it]) === months[it] }, shown.get(Calendar.MONTH)) {
            shown = months[it]
            page = Page.DAYS
            render()
        }
    }

    private fun fillJump(columns: Int, names: List<String>, open: (Int) -> Boolean, on: Int, onPick: (Int) -> Unit) {
        val rowH = px(R.dimen.sc_picker_jump_h)
        val gap = px(R.dimen.four)
        jump.removeAllViews()
        for (r in 0 until (names.size + columns - 1) / columns) {
            val row = LinearLayout(context)
            for (c in 0 until columns) {
                val i = r * columns + c
                val lp = LayoutParams(0, rowH - 2 * gap, 1f).apply { setMargins(gap, gap, gap, gap) }
                if (i >= names.size) {
                    row.addView(View(context), lp)
                    continue
                }
                val can = open(i)
                val name = label(
                    names[i], 15.5f, if (i == on) R.font.app_font_bold else R.font.app_font_medium,
                    if (i == on) R.color.white else if (can) R.color.sc_ink else R.color.sc_pt_day_past
                )
                name.setBackgroundResource(if (i == on) R.drawable.sc_picker_on else R.drawable.sc_picker_touch)
                name.isSelected = i == on
                name.isEnabled = can
                if (can) name.setOnClickListener { onPick(i) }
                row.addView(name, lp)
            }
            jump.addView(row, LayoutParams(LayoutParams.MATCH_PARENT, rowH))
        }
        // the current one in the middle of the list
        jumpScroll.post { jumpScroll.scrollTo(0, (on / columns) * rowH - (jumpScroll.height - rowH) / 2) }
    }

    private companion object {
        const val YEARS_BACK = 100
        const val YEARS_AHEAD = 20
    }
}
