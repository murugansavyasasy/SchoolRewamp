package com.vs.schoolmessenger.School.Homework

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.text.bold
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.view.isVisible
import com.vs.schoolmessenger.Dashboard.School.SchoolDashboard
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.PTM.Utils.PtmPopups
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.databinding.HomeworkPopupBinding

/** The notebook popups of a homework: the question before it is sent, and the answer of the API after it. */
object HomeworkPopups {

    /** [question] is "Are you sure…", or the note about a past academic year. */
    fun confirm(activity: Activity, pick: HomeworkPick, question: String, onYes: () -> Unit) =
        show(activity) { popup, dialog ->
            val count = pick.sections.size
            popup.lblPopupTitle.setText(R.string.confirmation)
            popup.lblPopupText.text = buildSpannedString {
                append(activity.getString(R.string.sc_tp_selected_target)).append(" ")
                color(ContextCompat.getColor(activity, R.color.sc_ink)) {
                    bold { append(activity.resources.getQuantityString(R.plurals.sc_msg_n_sections, count, count)) }
                }
            }
            popup.lytTarget.isVisible = true
            popup.lblPopupSections.text = pick.classText
            popup.lblPopupSubject.text = pick.subject.name
            popup.lblPopupQuestion.text = question
            popup.btnPopupCancel.setOnClickListener { dialog.dismiss() }
            popup.btnPopupYes.setOnClickListener {
                dialog.dismiss()
                onYes()
            }
        }

    /** Sent or updated: [message] of the API, then back to the dashboard. [decorate] can change the picture. */
    fun done(
        activity: Activity, message: String, decorate: (HomeworkPopupBinding) -> Unit = {}
    ) = success(activity, message, decorate) {
        Constant.isAwsUploadedFiles.clear()
        Constant.selectedFiles.clear()
        Constant.isCommunicationType = 1
        activity.startActivity(
            Intent(activity, SchoolDashboard::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        )
    }

    /** [message] of the API; [onOk] goes on from there. */
    fun success(
        activity: Activity, message: String, decorate: (HomeworkPopupBinding) -> Unit = {}, onOk: () -> Unit
    ) = show(activity) { popup, dialog ->
        dialog.setCancelable(false)
        decorate(popup)
        popup.imgSent.isVisible = true
        popup.lblPopupTitle.setText(R.string.sc_tp_success_title)
        popup.lblPopupText.text = message
        popup.btnPopupCancel.isVisible = false
        popup.btnPopupYes.setText(R.string.OK_2)
        popup.btnPopupYes.setOnClickListener {
            dialog.dismiss()
            onOk()
        }
    }

    /** Opens the popup after [fill] has written in it. */
    fun show(activity: Activity, fill: (HomeworkPopupBinding, Dialog) -> Unit) {
        val (dialog, view) = PtmPopups.dialog(activity, R.layout.homework_popup)
        fill(HomeworkPopupBinding.bind(view), dialog)
        val widest = activity.resources.getDimensionPixelSize(R.dimen.sc_picker_max_w)
        dialog.window?.setLayout(
            minOf(activity.resources.displayMetrics.widthPixels, widest), ViewGroup.LayoutParams.WRAP_CONTENT
        )
        dialog.show()
    }
}

/** "LKG – flower, rose" */
val HomeworkPick.classText: String
    get() = standard.name + " – " + sections.joinToString(", ") { it.name }
