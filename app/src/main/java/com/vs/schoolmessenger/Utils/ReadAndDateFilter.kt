package com.vs.schoolmessenger.Utils

import android.view.LayoutInflater
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.databinding.ItemLessonPlanStatusBinding
import com.vs.schoolmessenger.databinding.LayoutReadDateFilterBinding
import java.time.LocalDate

/** Shows all, the unread or the read ones, of the days from and to. Every change is told to [onChange]. */
class ReadAndDateFilter(private val binding: LayoutReadDateFilterBinding, private val onChange: () -> Unit) {

    /** [isUnread] is null for all. */
    private enum class State(@StringRes val label: Int, val isUnread: Boolean?) {
        ALL(R.string.all, null),
        UNREAD(R.string.unread, true),
        READ(R.string.read, false)
    }

    private val context = binding.root.context
    private var state = State.ALL
    private var from: LocalDate? = null
    private var to: LocalDate? = null

    private val chips: Map<State, TextView> = State.values().associateWith { item ->
        val chip = ItemLessonPlanStatusBinding.inflate(LayoutInflater.from(context), binding.lytStates, false).root
        binding.lytStates.addView(chip, item.ordinal) // the date comes last
        chip.setOnClickListener {
            state = item
            showState()
            onChange()
        }
        chip
    }

    init {
        binding.lytDateFields.stackOnLargeText()
        binding.btnDates.setOnClickListener { openDates(!binding.lytDates.isVisible) }
        binding.imgClearDates.setOnClickListener { setDates(null, null) }
        binding.lblFromDate.setOnClickListener {
            pickDay(from, first = null, last = to ?: LocalDate.now()) { setDates(it, to) }
        }
        binding.lblToDate.setOnClickListener {
            pickDay(to, first = from, last = LocalDate.now()) { setDates(from, it) }
        }
        showState()
        showDates()
    }

    fun fits(day: LocalDate?, isUnread: Boolean): Boolean {
        if (state.isUnread != null && state.isUnread != isUnread) return false
        if (from == null && to == null) return true
        return day != null && from?.isAfter(day) != true && to?.isBefore(day) != true
    }

    fun showCounts(all: Int, unread: Int) = chips.forEach { (item, chip) ->
        val count = when (item) {
            State.ALL -> all
            State.UNREAD -> unread
            State.READ -> all - unread
        }
        chip.text = context.getString(R.string.sc_lp_status_count, context.getString(item.label), count)
    }

    private fun showState() = chips.forEach { (item, chip) -> chip.isSelected = item == state }

    /** Closing it also lets go of the days. */
    private fun openDates(isOpen: Boolean) {
        binding.lytDates.isVisible = isOpen
        binding.btnDates.isSelected = isOpen
        if (!isOpen) setDates(null, null)
    }

    private fun setDates(from: LocalDate?, to: LocalDate?) {
        if (from == this.from && to == this.to) return
        this.from = from
        this.to = to
        showDates()
        onChange()
    }

    private fun showDates() {
        fun LocalDate.inWords() = format("dd MMM yyyy", ScPickerSheet.localeOf(context))
        binding.lblFromDate.text = from?.inWords() ?: context.getString(R.string.from_date)
        binding.lblToDate.text = to?.inWords() ?: context.getString(R.string.to_date)
        binding.imgClearDates.isVisible = from != null || to != null
    }

    private fun pickDay(chosen: LocalDate?, first: LocalDate?, last: LocalDate, onPicked: (LocalDate) -> Unit) {
        val start = chosen ?: last
        val picker = ScDatePickerDialog(
            context, { _, year, month, day -> onPicked(LocalDate.of(year, month + 1, day)) },
            start.year, start.monthValue - 1, start.dayOfMonth
        )
        picker.datePicker.minDate = first?.toCalendar()?.timeInMillis
        picker.datePicker.maxDate = last.toCalendar().timeInMillis
        picker.show()
    }
}
