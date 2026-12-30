package com.vs.schoolmessenger.School.SchoolRaiseConcern

import android.app.Activity
import android.app.Dialog
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import com.google.android.flexbox.FlexboxLayout
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Attachment.showPrints
import com.vs.schoolmessenger.School.LeaveRequests.show
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.Utils.showAsScSheet
import com.vs.schoolmessenger.databinding.ItemConcernStepBinding
import com.vs.schoolmessenger.databinding.ItemLeavePillBinding
import com.vs.schoolmessenger.databinding.SheetConcernStepBinding

/** Look of a status. [names] are what the concern API sends. */
private enum class ConcernStatus(
    val names: Set<String>, @DrawableRes val icon: Int?, @ColorRes val strong: Int, @ColorRes val soft: Int
) {
    PENDING(
        setOf("pending"), R.drawable.ic_sc_tp_hourglass, R.color.one_view_waiting_text, R.color.one_view_waiting_bg
    ),
    ACKNOWLEDGED(
        setOf("acknowledged"), R.drawable.ic_sc_eye, R.color.sc_primary_strong, R.color.sc_primary_soft
    ),
    DONE(
        setOf("action taken", "resolved"), R.drawable.ic_sc_check_bold,
        R.color.one_view_approved_text, R.color.one_view_approved_bg
    ),
    REJECTED(
        setOf("rejected"), R.drawable.ic_sc_x_bold, R.color.one_view_rejected_text, R.color.color_fdecea
    ),
    OTHER(emptySet(), null, R.color.sc_ink_secondary, R.color.lib_soft_box);

    companion object {
        fun of(status: String) = values().firstOrNull { status.lowercase() in it.names } ?: OTHER
    }
}

/** The status exactly as the API names it. */
fun ItemLeavePillBinding.showConcernStatus(status: String) =
    ConcernStatus.of(status).let { show(status, it.icon, it.strong, it.soft) }

/** The files of a concern; a tap opens them in the viewer. */
fun FlexboxLayout.showConcernFiles(files: List<FileItem>) {
    isVisible = files.isNotEmpty()
    showPrints(
        files, resources.getDimensionPixelSize(R.dimen.sixty_four),
        onOpen = { NoticeBoardUi.openFile(context, files, files[it]) }
    )
}

/** The two things a school does about a concern. */
enum class ConcernStepKind(@StringRes val view: Int, @StringRes val details: Int, @DrawableRes val icon: Int) {
    ACKNOWLEDGEMENT(R.string.view_acknowledgement, R.string.acknowledgement_details, R.drawable.ic_sc_handshake_duo),
    ACTION(R.string.view_action_taken, R.string.action_taken_details, R.drawable.ic_sc_seal_check_duo)
}

/** "View Acknowledgement" with who and when; hidden until it is done. */
fun ItemConcernStepBinding.show(kind: ConcernStepKind, step: ConcernStep?, onOpen: (ConcernStep) -> Unit) {
    root.isVisible = step != null
    if (step == null) return
    imgStep.setImageResource(kind.icon)
    lblStep.setText(kind.view)
    lblByAndOn.text = root.context.joinWithLine(listOf(step.by, step.on))
    lblByAndOn.isVisible = lblByAndOn.text.isNotEmpty()
    root.setOnClickListener { onOpen(step) }
}

/** Everything about one step. */
fun Activity.showConcernStep(kind: ConcernStepKind, step: ConcernStep) {
    val dialog = Dialog(this, R.style.ScPickerSheet)
    val sheet = SheetConcernStepBinding.inflate(layoutInflater)
    sheet.imgStep.setImageResource(kind.icon)
    sheet.lblStep.setText(kind.details)
    sheet.lblByAndOn.text = joinWithLine(listOf(step.by, step.on))
    sheet.lblByAndOn.isVisible = sheet.lblByAndOn.text.isNotEmpty()
    sheet.lblText.text = step.text
    sheet.lblText.isVisible = step.text.isNotEmpty()
    sheet.lytFiles.showConcernFiles(step.files)
    sheet.btnClose.setOnClickListener { dialog.dismiss() }
    dialog.showAsScSheet(this, sheet.root)
}
