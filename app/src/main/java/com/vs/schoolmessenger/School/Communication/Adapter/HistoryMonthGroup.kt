package com.vs.schoolmessenger.School.Communication.Adapter

import android.view.View
import android.widget.TextView
import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * "Select from history" lists: a month header and one shared card per month.
 * Dates come from the history APIs as "dd-MM-yyyy hh:mm a" (voice `sent_on`, text `date`). A row whose date
 * does not parse gets no header and shares a card only with neighbours that also don't parse.
 */
object HistoryMonthGroup {

    private fun parse(apiDate: String?): Date? = try {
        SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH).apply { isLenient = false }
            .parse(apiDate.orEmpty().trim().substringBefore(" "))
    } catch (e: Exception) {
        null
    }

    private fun monthKey(apiDate: String?): String? =
        parse(apiDate)?.let { SimpleDateFormat("yyyy-MM", Locale.ENGLISH).format(it) }

    /** Rows without lblHistoryMonth (the compose carousel cards) are left as they are. */
    fun bind(itemView: View, dates: List<String?>, position: Int) {
        val header = itemView.findViewById<TextView>(R.id.lblHistoryMonth) ?: return
        val card = itemView.findViewById<View>(R.id.lnrHistoryCard)
        val divider = itemView.findViewById<View>(R.id.viewHistoryDivider)

        val key = monthKey(dates[position])
        val first = position == 0 || monthKey(dates[position - 1]) != key
        val last = position == dates.lastIndex || monthKey(dates[position + 1]) != key
        val date = parse(dates[position])

        header.isVisible = first && date != null
        if (header.isVisible) header.text = SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(date!!)
        card.setBackgroundResource(
            when {
                first && last -> R.drawable.sc_msg_group_single
                first -> R.drawable.sc_msg_group_top
                last -> R.drawable.sc_msg_group_bottom
                else -> R.drawable.sc_msg_group_middle
            }
        )
        divider.isVisible = !last
    }
}
