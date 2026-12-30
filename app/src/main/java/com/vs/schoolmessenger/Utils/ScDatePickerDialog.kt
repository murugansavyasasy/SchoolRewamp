package com.vs.schoolmessenger.Utils

import android.content.Context
import android.view.View
import com.vs.schoolmessenger.R
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Calendar

/**
 * The app's date picker. Used exactly like Android's DatePickerDialog (months count from 0, [datePicker] holds the
 * limits, cancel and dismiss listeners work the same), so each screen keeps its own date rules.
 * With [startsEmpty] no day is chosen yet: it only opens at the given day, and OK asks for a day until one is tapped.
 */
class ScDatePickerDialog(
    context: Context,
    private val onDateSet: (picker: Any?, year: Int, month: Int, day: Int) -> Unit,
    year: Int, month: Int, day: Int,
    startsEmpty: Boolean = false
) : ScPickerSheet(context) {

    class Limits {
        var minDate: Long? = null
        var maxDate: Long? = null
    }

    val datePicker = Limits()

    private var picked = day(Calendar.getInstance().apply { set(year, month, day) }.timeInMillis)
    private var hasPicked = !startsEmpty
    private val grid = ScMonthGrid(getContext(), locale)

    init {
        setBody(grid)
        grid.isPicked = { hasPicked && it.timeInMillis == picked.timeInMillis }
        grid.isBand = { hasPicked && sunday(it) == sunday(picked) }
        grid.onDay = {
            picked = it
            hasPicked = true
            heading()
        }
    }

    private fun sunday(day: Calendar) = (day.clone() as Calendar).apply {
        add(Calendar.DAY_OF_MONTH, Calendar.SUNDAY - get(Calendar.DAY_OF_WEEK))
    }.timeInMillis

    override fun show() {
        grid.first = datePicker.minDate?.let { day(it) }
        grid.last = datePicker.maxDate?.let { day(it) }
        // a start day outside the limits moves to the nearest allowed one
        grid.first?.let { if (picked.before(it)) picked = it }
        grid.last?.let { if (picked.after(it)) picked = it }
        heading()
        grid.open(picked)
        super.show()
    }

    private fun heading() {
        lblTop.text = SimpleDateFormat("yyyy", locale).format(picked.time)
        lblBig.text =
            if (hasPicked) SimpleDateFormat("EEE, d MMM", locale).format(picked.time)
            else context.getString(R.string.select_date)
    }

    override fun isReady(): Boolean {
        if (!hasPicked) ToastManager.showToast(context, R.string.please_select_the_date)
        return hasPicked
    }

    override fun onOk() =
        onDateSet(null, picked.get(Calendar.YEAR), picked.get(Calendar.MONTH), picked.get(Calendar.DAY_OF_MONTH))
}

/** A period up to today. The first tap picks one day, a later second tap ends the period. */
class ScDateRangeDialog(
    context: Context, title: String, from: Long?, to: Long?,
    private val onRangeSet: (from: Long, to: Long) -> Unit
) : ScPickerSheet(context) {

    private var start: Calendar? = from?.let { day(it) }
    private var end: Calendar? = to?.let { day(it) }
    private val grid = ScMonthGrid(getContext(), locale)

    init {
        lblTop.text = title
        setBody(grid)
        val today = day(System.currentTimeMillis())
        grid.last = today
        grid.isPicked = { it == start || it == end }
        grid.isBand = { start != null && end != null && start != end && !it.before(start) && !it.after(end) }
        grid.onDay = {
            if (start == null || end != null || it.before(start)) {
                start = it
                end = null
            } else end = it
            heading()
        }
        heading()
        grid.open(end ?: start ?: today)
    }

    private fun heading() {
        val short = SimpleDateFormat("d MMM", locale)
        val s = start
        val e = end
        lblBig.text = when {
            s == null -> context.getString(R.string.select_dates)
            e == null || e == s -> short.format(s.time)
            else -> "${short.format(s.time)} – ${short.format(e.time)}"
        }
        findViewById<View>(R.id.btnPickerOk).apply {
            isEnabled = s != null
            alpha = if (s != null) 1f else 0.4f
        }
    }

    override fun onOk() {
        val s = start ?: return
        onRangeSet(s.timeInMillis, (end ?: s).timeInMillis)
    }
}

/** Asks for one day from [first] to [last], and opens at the [chosen] one. */
fun Context.pickDay(chosen: LocalDate?, first: LocalDate?, last: LocalDate, onPicked: (LocalDate) -> Unit) {
    val start = chosen ?: last
    val picker = ScDatePickerDialog(
        this, { _, year, month, day -> onPicked(LocalDate.of(year, month + 1, day)) },
        start.year, start.monthValue - 1, start.dayOfMonth
    )
    picker.datePicker.minDate = first?.toCalendar()?.timeInMillis
    picker.datePicker.maxDate = last.toCalendar().timeInMillis
    picker.show()
}
