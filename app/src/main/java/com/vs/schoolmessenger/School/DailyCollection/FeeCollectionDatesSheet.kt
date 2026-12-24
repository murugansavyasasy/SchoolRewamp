package com.vs.schoolmessenger.School.DailyCollection

import android.content.Context
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.ScMonthGrid
import com.vs.schoolmessenger.Utils.ScPickerSheet

/** Both dates of the report in one calendar, with quick ranges. Days after today can't be picked. */
class FeeCollectionDatesSheet(
    context: Context,
    private var dates: FeeCollectionDates,
    private var isPickingTo: Boolean,
    private val onShow: (FeeCollectionDates) -> Unit
) : ScPickerSheet(context, R.layout.sheet_fee_collection_dates) {

    private val grid = ScMonthGrid(getContext(), locale, isPeriodLook = true)
    private val quickRanges = mapOf(
        R.id.lblRangeToday to FeeCollectionDates.today(),
        R.id.lblRangeYesterday to FeeCollectionDates.yesterday(),
        R.id.lblRangeWeek to FeeCollectionDates.lastDays(7),
        R.id.lblRangeMonth to FeeCollectionDates.thisMonth()
    )

    init {
        setBody(grid)
        grid.last = day(FeeCollectionDates.today().to)
        grid.isPicked = { it.timeInMillis == dates.from || it.timeInMillis == dates.to }
        grid.isBand = { dates.from != dates.to && it.timeInMillis in dates.from..dates.to }
        grid.onDay = { pick(it.timeInMillis) }
        findViewById<View>(R.id.lnrFrom).setOnClickListener { pickNext(to = false) }
        findViewById<View>(R.id.lnrTo).setOnClickListener { pickNext(to = true) }
        quickRanges.forEach { (chipId, range) ->
            findViewById<View>(chipId).setOnClickListener {
                dates = range
                isPickingTo = false
                showDates()
                grid.open(day(range.to))
            }
        }
        showDates()
        grid.open(day(if (isPickingTo) dates.to else dates.from))
    }

    private fun pickNext(to: Boolean) {
        isPickingTo = to
        showDates()
    }

    /** The first day starts a new period; a day before it does the same instead of ending the period. */
    private fun pick(day: Long) {
        val endsPeriod = isPickingTo && day >= dates.from
        dates = if (endsPeriod) dates.copy(to = day) else FeeCollectionDates(day, day)
        isPickingTo = !endsPeriod
        showDates()
    }

    private fun showDates() {
        lblBig.text = FeeCollectionDates.text(dates.from, FeeCollectionDates.FULL, locale)
        findViewById<TextView>(R.id.lblToDate).text = FeeCollectionDates.text(dates.to, FeeCollectionDates.FULL, locale)
        styleEnd(R.id.lnrFrom, R.id.lblFrom, R.id.viewFromLine, isOn = !isPickingTo)
        styleEnd(R.id.lnrTo, R.id.lblTo, R.id.viewToLine, isOn = isPickingTo)
        quickRanges.forEach { (chipId, range) -> findViewById<View>(chipId).isSelected = range == dates }
    }

    private fun styleEnd(endId: Int, labelId: Int, lineId: Int, isOn: Boolean) {
        findViewById<View>(endId).isSelected = isOn
        findViewById<TextView>(labelId)
            .setTextColor(ContextCompat.getColor(context, if (isOn) R.color.sc_primary_strong else R.color.sc_ink_secondary))
        findViewById<View>(lineId)
            .setBackgroundColor(ContextCompat.getColor(context, if (isOn) R.color.sc_primary_strong else R.color.sc_tile_stroke))
    }

    override fun onOk() = onShow(dates)
}
