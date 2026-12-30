package com.vs.schoolmessenger.School.QuizExam

import android.app.Activity
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.text.HtmlCompat
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.view.marginEnd
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.databinding.HomeworkPopupBinding

/** The questions that only a quiz asks; the others use PtmPopups and EventPopups. */
object QuizPopups {

    /** A new quiz has no questions yet: add them now, or send the quiz first. */
    fun askAddQuestions(activity: Activity, onLater: () -> Unit, onAddNow: () -> Unit) =
        HomeworkPopups.show(activity) { popup, dialog ->
            EventPopups.showSign(popup, R.drawable.ic_sc_list_plus_bold)
            popup.lblPopupTitle.setText(R.string.alert)
            popup.lblPopupText.setText(
                R.string.you_haven_t_added_questions_to_this_quiz_yet_would_you_like_to_add_them_now_or_do_it_later
            )
            popup.btnPopupLater.isVisible = true
            popup.btnPopupYes.setText(R.string.add_now)
            popup.btnPopupCancel.background = null
            popup.btnPopupCancel.setTextColor(ContextCompat.getColor(activity, R.color.sc_ink_secondary))
            popup.fitThreeButtons()

            popup.btnPopupCancel.setOnClickListener { dialog.dismiss() }
            popup.btnPopupLater.setOnClickListener {
                dialog.dismiss()
                onLater()
            }
            popup.btnPopupYes.setOnClickListener {
                dialog.dismiss()
                onAddNow()
            }
        }

    /** Only [made] of the [total] questions are there: students do not see the quiz until all are. */
    fun askIncomplete(activity: Activity, made: Int, total: Int, onSend: () -> Unit) =
        HomeworkPopups.show(activity) { popup, dialog ->
            val resources = activity.resources
            val left = total - made
            EventPopups.showSign(popup, R.drawable.ic_sc_seal_check_duo)
            popup.lblPopupTitle.setText(R.string.confirmation)
            popup.lblPopupText.text = HtmlCompat.fromHtml(
                resources.getQuantityString(R.plurals.sc_qz_created, total, made, total) + " " +
                        resources.getQuantityString(R.plurals.sc_qz_left, left, left),
                HtmlCompat.FROM_HTML_MODE_COMPACT
            )
            popup.lblPopupNote.isVisible = true
            popup.lblPopupNote.setText(
                R.string.note_the_quiz_will_be_visible_to_students_only_after_all_questions_are_filled
            )
            popup.btnPopupYes.setText(R.string.send)
            popup.btnPopupCancel.setOnClickListener { dialog.dismiss() }
            popup.btnPopupYes.setOnClickListener {
                dialog.dismiss()
                onSend()
            }
        }

    /** The child sends the answers; [unanswered] questions have none. */
    fun askSubmit(activity: Activity, unanswered: Int, onSubmit: () -> Unit) =
        HomeworkPopups.show(activity) { popup, dialog ->
            dialog.setCancelable(false)
            EventPopups.showSign(popup, R.drawable.ic_sc_paper_plane_tilt_bold)
            popup.lblPopupTitle.setText(R.string.confirmation)
            popup.lblPopupText.text =
                if (unanswered == 0) activity.getString(R.string.Are_you_sure_you_want_to_submit_the_quiz)
                else activity.resources.getQuantityString(R.plurals.sc_qz_unanswered, unanswered, "$unanswered")
            popup.btnPopupYes.setText(if (unanswered == 0) R.string.submit else R.string.anyway_submit)
            popup.btnPopupCancel.setOnClickListener { dialog.dismiss() }
            popup.btnPopupYes.setOnClickListener {
                dialog.dismiss()
                onSubmit()
            }
        }

    /** Side by side with less space at their sides; below each other with a large text. */
    private fun HomeworkPopupBinding.fitThreeButtons() {
        val side = root.resources.getDimensionPixelSize(R.dimen.six)
        lytPopupButtons.children.forEach { button ->
            button.updatePadding(left = side, right = side)
            if (button.marginEnd > 0) button.updateLayoutParams<LinearLayout.LayoutParams> { marginEnd = side }
        }
        lytPopupButtons.stackOnLargeText()
        if (lytPopupButtons.orientation == LinearLayout.VERTICAL) lytPopupButtons.children.forEach {
            it.updateLayoutParams { height = ViewGroup.LayoutParams.WRAP_CONTENT }
        }
    }
}
