package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils

import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import com.vs.schoolmessenger.R
import java.math.BigDecimal
import kotlin.math.roundToInt

/**
 * Blue / orange / green "paid · pending · discount" bar used on the One View fee cards.
 *
 * The APIs send formatted amounts only, so each share is worked out as amount ÷ total with
 * exact BigDecimal maths ([OneViewMoneySum] reads any currency format). If the amounts cannot
 * be read safely (blank, unreadable, mixed currency) or the total is 0, [split] returns null
 * and the bar is hidden — it never shows a wrong split.
 */
object OneViewFeeBar {

    /** Share of the total for each part, in % with 2 decimals (e.g. 66.67, 30.00, 3.33). */
    class Split(val paid: BigDecimal, val pending: BigDecimal, val discount: BigDecimal)

    fun split(total: String?, paid: String?, pending: String?, discount: String?): Split? {
        val v = OneViewMoneySum.values(listOf(total, paid, pending, discount)) ?: return null
        val t = v[0]
        if (t.signum() <= 0) return null
        if (v.drop(1).any { it.signum() < 0 }) return null
        return Split(
            paid = OneViewMoneySum.percent(v[1], t),
            pending = OneViewMoneySum.percent(v[2], t),
            discount = OneViewMoneySum.percent(v[3], t)
        )
    }

    /**
     * Sizes the three segments of [bar] by [split]. A part with 0% is removed; the "x%" label
     * shows on a labelled segment only when it has room (≥ 12%). Null → bar hidden.
     */
    fun bind(bar: View, paid: View, pending: View, discount: View, split: Split?, showLabels: Boolean) {
        if (split == null ||
            (split.paid.signum() <= 0 && split.pending.signum() <= 0 && split.discount.signum() <= 0)
        ) {
            bar.visibility = View.GONE
            return
        }
        bar.visibility = View.VISIBLE
        val paidPct = split.paid.toFloat()
        val pendingPct = split.pending.toFloat()
        val discountPct = split.discount.toFloat()
        segment(paid, paidPct, isFirst = true, showLabels)
        segment(pending, pendingPct, isFirst = paidPct <= 0f, showLabels)
        segment(discount, discountPct, isFirst = paidPct <= 0f && pendingPct <= 0f, showLabels)
    }

    private fun segment(view: View, percent: Float, isFirst: Boolean, showLabel: Boolean) {
        if (percent <= 0f) {
            view.visibility = View.GONE
            return
        }
        view.visibility = View.VISIBLE
        val params = view.layoutParams as LinearLayout.LayoutParams
        params.weight = percent
        params.marginStart = if (isFirst) 0 else (2 * view.resources.displayMetrics.density).roundToInt()
        view.layoutParams = params
        if (view is TextView) {
            view.text = if (showLabel && percent >= 12f) {
                view.context.getString(R.string.one_view_percent, percent.roundToInt().toString())
            } else ""
        }
    }
}
