package com.vs.schoolmessenger.School.Attachment

import android.app.Activity
import android.app.Dialog
import android.view.LayoutInflater
import androidx.core.content.ContextCompat
import androidx.core.text.bold
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.view.isVisible
import com.bumptech.glide.Glide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.School.PTM.Utils.PtmPopups
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.databinding.FilesPopupArtBinding
import com.vs.schoolmessenger.databinding.FilesPopupNamesBinding
import com.vs.schoolmessenger.databinding.HomeworkPopupBinding
import com.vs.schoolmessenger.databinding.ItemFilesPlateBinding

/** The popups of Files: the question before the files are sent, and the answer of the API after it. */
object FilesPopups {

    private const val MAX_NAMES = 12

    /** The upload empties Constant.selectedFiles while it runs; these go back in when the sending failed. */
    private var pickedFiles = emptyList<FileItem>()

    /** [count] is "2 standards", [names] are those standards, sections, groups, staff or schools. */
    fun confirmSend(activity: Activity, count: String, names: List<String>, question: String, onYes: () -> Unit) =
        HomeworkPopups.show(activity) { popup, dialog ->
            ask(activity, popup, dialog, onYes)
            popup.lblPopupText.text = buildSpannedString {
                append(activity.getString(R.string.sc_tp_selected_target)).append(" ")
                color(ContextCompat.getColor(activity, R.color.sc_ink)) { bold { append(count) } }
            }
            popup.lytTarget.isVisible = true
            popup.lblPopupSections.isVisible = false
            popup.lblPopupSubject.isVisible = false
            popup.lblPopupQuestion.text = question
            showNames(activity, popup, names)
        }

    fun confirmUpdate(activity: Activity, onYes: () -> Unit) = HomeworkPopups.show(activity) { popup, dialog ->
        ask(activity, popup, dialog, onYes)
        popup.lblPopupText.setText(R.string.are_you_sure_want_to_update_this_attachment)
    }

    private fun ask(activity: Activity, popup: HomeworkPopupBinding, dialog: Dialog, onYes: () -> Unit) {
        // the first one is the "+" picture of the picking screen
        showArt(activity, popup, Constant.selectedFiles.drop(1))
        popup.lblPopupTitle.setText(R.string.confirmation)
        popup.btnPopupCancel.setOnClickListener { dialog.dismiss() }
        popup.btnPopupYes.setOnClickListener {
            dialog.dismiss()
            pickedFiles = Constant.selectedFiles.toList()
            onYes()
        }
    }

    /** Sent or updated: [message] of the API, then back to the dashboard. */
    fun done(activity: Activity, message: String) = HomeworkPopups.done(activity, message) { popup ->
        showArt(activity, popup, pickedFiles.drop(1))
        pickedFiles = emptyList()
    }

    /** Not sent. [message] is null when the server gave no answer. */
    fun failed(activity: Activity, message: String?) {
        Constant.selectedFiles.clear()
        Constant.selectedFiles.addAll(pickedFiles)
        PtmPopups.message(
            activity, activity.getString(R.string.Oops),
            message ?: activity.getString(R.string.something_went_wrong_please_try_again_later)
        )
    }

    /** A sheet with the first photo of [files], in place of the notebook. */
    private fun showArt(activity: Activity, popup: HomeworkPopupBinding, files: List<FileItem>) {
        popup.imgNotebook.isVisible = false
        val art = FilesPopupArtBinding.inflate(LayoutInflater.from(activity), popup.lytArt, false)
        popup.lytArt.addView(art.root, 0)
        val photo = files.find { it.type == FileType.IMAGE } ?: return
        Glide.with(activity).load(NoticeBoardUi.glideModel(photo.path)).centerCrop().into(art.imgPhoto)
    }

    private fun showNames(activity: Activity, popup: HomeworkPopupBinding, names: List<String>) {
        val inflater = LayoutInflater.from(activity)
        val box = FilesPopupNamesBinding.inflate(inflater, popup.lytTarget, false).root
        popup.lytTarget.addView(box, 0)
        val rest = names.size - MAX_NAMES
        val more = if (rest > 0) listOf(activity.getString(R.string.sc_pt_more_dates, rest)) else emptyList()
        (names.take(MAX_NAMES) + more).forEach { ItemFilesPlateBinding.inflate(inflater, box, true).root.text = it }
    }
}
