package com.vs.schoolmessenger.School.Event

import android.app.Activity
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.ImageView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.text.bold
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.databinding.HomeworkPopupBinding

/** The popups of an event: the question before it is sent or changed, and the answer of the API after it. */
object EventPopups {

    /** [target] is "2 standards" or "Entire School". */
    fun confirmSend(activity: Activity, target: String, question: String, onYes: () -> Unit) =
        ask(activity, onYes) { popup ->
            popup.lblPopupText.text = buildSpannedString {
                append(activity.getString(R.string.sc_tp_selected_target)).append(" ")
                color(ContextCompat.getColor(activity, R.color.sc_ink)) { bold { append(target) } }
            }
            popup.lytTarget.isVisible = true
            popup.lblPopupSections.isVisible = false
            popup.lblPopupSubject.isVisible = false
            popup.lblPopupQuestion.text = question
        }

    fun confirmUpdate(activity: Activity, onYes: () -> Unit) =
        confirm(activity, R.string.are_you_sure_want_to_update_this_event, onYes = onYes)

    fun confirm(
        activity: Activity, @StringRes question: Int, @DrawableRes icon: Int = R.drawable.ic_sc_paper_plane_tilt_bold,
        onYes: () -> Unit
    ) = confirm(activity, activity.getString(question), icon, onYes)

    fun confirm(activity: Activity, question: String, @DrawableRes icon: Int, onYes: () -> Unit) =
        ask(activity, onYes, icon) { popup -> popup.lblPopupText.text = question }

    private fun ask(
        activity: Activity, onYes: () -> Unit, @DrawableRes icon: Int = R.drawable.ic_sc_paper_plane_tilt_bold,
        fill: (HomeworkPopupBinding) -> Unit
    ) =
        HomeworkPopups.show(activity) { popup, dialog ->
            showSign(popup, icon)
            popup.lblPopupTitle.setText(R.string.confirmation)
            fill(popup)
            popup.btnPopupCancel.setOnClickListener { dialog.dismiss() }
            popup.btnPopupYes.setOnClickListener {
                dialog.dismiss()
                onYes()
            }
        }

    /** Sent or updated: [message] of the API, then back to the dashboard. */
    fun done(activity: Activity, message: String) = HomeworkPopups.done(activity, message, ::showPlane)

    /** Not sent, for example because the title exists. [message] is null when the server gave no answer. */
    fun failed(activity: Activity, message: String?, onOk: () -> Unit) =
        HomeworkPopups.show(activity) { popup, dialog ->
            dialog.setCancelable(false)
            showSign(popup, R.drawable.ic_sc_warning_bold, R.color.sc_ob_amber, R.drawable.sc_ev_round_amber)
            popup.lblPopupTitle.setText(R.string.Oops)
            popup.lblPopupText.text =
                message ?: activity.getString(R.string.something_went_wrong_please_try_again_later)
            popup.btnPopupCancel.isVisible = false
            popup.btnPopupYes.setText(R.string.OK_2)
            popup.btnPopupYes.setOnClickListener {
                dialog.dismiss()
                onOk()
            }
        }

    private fun showPlane(popup: HomeworkPopupBinding) = showSign(popup, R.drawable.ic_sc_paper_plane_tilt_bold)

    /** A round sign in place of the notebook. */
    fun showSign(
        popup: HomeworkPopupBinding, @DrawableRes icon: Int, @ColorRes tint: Int = R.color.sc_primary_strong,
        @DrawableRes circle: Int = R.drawable.sc_msg_round_soft
    ) {
        popup.imgNotebook.isVisible = false
        val resources = popup.root.resources
        val size = resources.getDimensionPixelSize(R.dimen.fifty_six)
        val inside = resources.getDimensionPixelSize(R.dimen.fourteen)
        val sign = ImageView(popup.root.context).apply {
            setBackgroundResource(circle)
            setImageResource(icon)
            setColorFilter(ContextCompat.getColor(context, tint))
            setPadding(inside, inside, inside, inside)
        }
        popup.lytArt.addView(sign, 0, FrameLayout.LayoutParams(size, size, Gravity.CENTER))
    }
}
