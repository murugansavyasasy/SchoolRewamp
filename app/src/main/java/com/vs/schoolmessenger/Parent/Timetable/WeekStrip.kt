package com.vs.schoolmessenger.Parent.Timetable

import android.util.TypedValue
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.children
import androidx.core.view.doOnLayout
import androidx.core.view.updateLayoutParams
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.databinding.ItemTimetableDayBinding
import java.time.LocalDate

/** Fills [box] with the [days] to pick one from. It opens at the first one, which is then the [chosen] day. */
class WeekStrip(private val box: LinearLayout, private val days: List<LocalDate>, private val onPick: () -> Unit) {

    var chosen: LocalDate = days.first()
        private set

    /** The column of the chosen day. */
    val column: Int get() = days.indexOf(chosen)

    init {
        val context = box.context
        val locale = ScPickerSheet.localeOf(context)
        val pattern = if (context.isLargeText) NARROW_NAME else SHORT_NAME
        days.forEach { day ->
            val cell = ItemTimetableDayBinding.inflate(LayoutInflater.from(context), box, false).root
            cell.text = day.format(pattern, locale).removeSuffix(".") // Tamil ends its short names with one
            cell.contentDescription = day.format("EEEE", locale)
            cell.setOnClickListener { choose(day) }
            // Not a divider of the LinearLayout: Android puts those in the wrong place in Arabic
            if (day == chosen) cell.updateLayoutParams<ViewGroup.MarginLayoutParams> { marginStart = 0 }
            box.addView(cell)
        }
        showChosen()
        box.doOnLayout { box.post(::fitNames) } // the width of a day is known after the first layout
    }

    /** Names that are wider than a day, such as long Arabic ones on a small phone, all get smaller by the same share. */
    private fun fitNames() {
        val cells = box.children.filterIsInstance<TextView>().toList()
        val room = cells.first().width - box.resources.getDimensionPixelSize(R.dimen.six)
        val widest = cells.maxOf { it.paint.measureText(it.text.toString()) }
        if (room <= 0 || widest <= room) return
        val size = cells.first().textSize * room / widest
        cells.forEach { it.setTextSize(TypedValue.COMPLEX_UNIT_PX, size) }
    }

    private fun choose(day: LocalDate) {
        if (day == chosen) return
        chosen = day
        showChosen()
        onPick()
    }

    private fun showChosen() = box.children.forEachIndexed { index, cell -> cell.isSelected = index == column }

    private companion object {
        const val SHORT_NAME = "EEE"
        const val NARROW_NAME = "EEEEE" // one letter, so seven days also fit with a large text
    }
}
