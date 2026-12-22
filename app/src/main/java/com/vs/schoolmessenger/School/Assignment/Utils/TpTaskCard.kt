package com.vs.schoolmessenger.School.Assignment.Utils

import android.view.View
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Assignment.DataClass.AssignmentData
import com.vs.schoolmessenger.Utils.Constant

/**
 * Binds the task part of tp_task_card (subject tab, title, description, category, dates, submission progress).
 * Used by the History list (AssignmentAdapter) and the task detail hero (TaskDetail), so both look the same.
 * Every value is an AssignmentData field from the assignment report API.
 */
object TpTaskCard {

    fun bind(card: View, data: AssignmentData) {
        val context = card.context
        val lblDescription = card.findViewById<TextView>(R.id.lblDescription)
        val lblSubject = card.findViewById<TextView>(R.id.lblSubject)
        val progress = card.findViewById<ProgressBar>(R.id.progressBarAssignment)

        card.findViewById<TextView>(R.id.lblTitle).text = data.title
        lblDescription.text = data.description
        lblDescription.visibility = if (data.description.isNullOrBlank()) View.GONE else View.VISIBLE
        card.findViewById<TextView>(R.id.lblCategory).text = data.category
        lblSubject.text = data.subject
        card.findViewById<TextView>(R.id.lblassigned).text =
            Constant.convertToReadableDate1(data.created_date)
        card.findViewById<TextView>(R.id.lbldeadline).text =
            Constant.convertToReadableDate1(data.end_date)

        // Subject tab + card edge colour: fixed palette slot per subject name (API sends no colour).
        val (fg, bg) = TpPalette.subject(context, data.subject)
        card.findViewById<View>(R.id.lnrSubjectTab).background = TpPalette.tab(context, bg)
        lblSubject.setTextColor(fg)
        card.findViewById<ImageView>(R.id.imgSubject).setColorFilter(fg)
        card.findViewById<View>(R.id.headerrelative_layout).background = TpPalette.card(context, bg)

        val submitted = data.submitted_count ?: 0
        val total = data.total_count ?: 0
        card.findViewById<TextView>(R.id.lblSubmittedCount).text = "$submitted/$total"
        val done = total > 0 && submitted >= total
        progress.progressDrawable = ContextCompat.getDrawable(
            context, if (done) R.drawable.sc_tp_progress_done else R.drawable.sc_tp_progress
        )
        progress.max = total.coerceAtLeast(1)
        progress.progress = submitted
    }
}
