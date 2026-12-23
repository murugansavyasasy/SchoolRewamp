package com.vs.schoolmessenger.School.PTM.Utils

import android.app.Activity
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import com.google.android.flexbox.FlexboxLayout
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.ScMonthGrid
import com.vs.schoolmessenger.Utils.ScPickerSheet
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Select Dates sheet: several days can be picked, from today up to [lastDay] when there is one.
 * Dates go in and out as dd-MM-yyyy, the format of the APIs.
 */
class PtmDatesDialog(
    private val activity: Activity, current: List<String>, lastDay: Calendar? = null,
    private val onDone: (List<String>) -> Unit
) : ScPickerSheet(activity) {

    private val picked = current.toMutableSet()
    private val grid = ScMonthGrid(context, locale)

    init {
        lblTop.visibility = View.GONE
        lblBig.setText(R.string.select_dates)
        setBody(grid)
        val today = day(System.currentTimeMillis())
        grid.first = today
        grid.last = lastDay?.let { day(it.timeInMillis) }
        grid.isPicked = { API.format(it.time) in picked }
        grid.onDay = {
            val key = API.format(it.time)
            if (!picked.remove(key)) picked.add(key)
            showChips()
        }
        showChips()
        // opens on the first picked month
        grid.open(current.mapNotNull { parse(it) }.minOrNull()?.let { day(it.time) } ?: today)
    }

    private fun showChips() {
        chips.visibility = if (picked.isEmpty()) View.GONE else View.VISIBLE
        fillChips(activity, chips, sorted(picked), null)
    }

    override fun onOk() = onDone(sorted(picked))

    companion object {
        // Locale.ENGLISH: the API needs western digits
        private val API = SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH)

        fun parse(date: String): Date? = runCatching { API.parse(date) }.getOrNull()

        fun sorted(dates: Collection<String>): List<String> = dates.sortedBy { parse(it)?.time ?: 0L }

        fun display(date: String): String =
            parse(date)?.let { SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(it) } ?: date

        /** Date chips, with a remove button when [onRemove] is given. */
        fun fillChips(activity: Activity, box: FlexboxLayout, dates: List<String>, onRemove: ((String) -> Unit)?) {
            box.removeAllViews()
            for (date in dates) {
                val chip = LayoutInflater.from(activity).inflate(R.layout.ptm_date_chip, box, false)
                val label = display(date)
                chip.findViewById<TextView>(R.id.lblChipDate).text = label
                val remove = chip.findViewById<View>(R.id.imgChipRemove)
                if (onRemove == null) {
                    remove.visibility = View.GONE
                    chip.setPaddingRelative(
                        chip.paddingStart, 0, activity.resources.getDimensionPixelSize(R.dimen.twele), 0
                    )
                } else {
                    remove.contentDescription = activity.getString(R.string.sc_pt_remove_date, label)
                    remove.setOnClickListener { onRemove(date) }
                }
                box.addView(chip)
            }
        }
    }
}
