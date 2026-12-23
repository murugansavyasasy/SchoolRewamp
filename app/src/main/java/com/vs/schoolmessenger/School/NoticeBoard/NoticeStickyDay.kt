package com.vs.schoolmessenger.School.NoticeBoard

import android.view.View
import androidx.core.view.children
import androidx.recyclerview.widget.RecyclerView

/**
 * Notice history: each day's date shows once, in the column at the left, and stays in view while that day's
 * notices scroll. Every row holds its date; the first visible row of a day shows it, moved down to the top of
 * the list but never past the day's last visible row. Needs clipChildren="false" on the list and the rows.
 */
class NoticeStickyDay(private val list: RecyclerView) {

    fun attach() {
        list.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) = place()
        })
        list.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> place() }
    }

    private fun place() {
        val rows = list.children.map { list.getChildViewHolder(it) }.filterIsInstance<NoticeHistoryHolder>()
            .sortedBy { it.itemView.top }.toList()
        rows.forEachIndexed { i, row ->
            val date = row.dateColumn
            if (i > 0 && rows[i - 1].dayKey == row.dayKey) {
                date.visibility = View.INVISIBLE
                return@forEachIndexed
            }
            date.visibility = View.VISIBLE
            val lastOfDay = rows.drop(i).takeWhile { it.dayKey == row.dayKey }.last()
            val top = row.itemView.top + row.dateTop
            val lowest = lastOfDay.itemView.bottom - date.height
            date.translationY = (0 - top).coerceAtMost(lowest - top).coerceAtLeast(0).toFloat()
        }
    }
}
