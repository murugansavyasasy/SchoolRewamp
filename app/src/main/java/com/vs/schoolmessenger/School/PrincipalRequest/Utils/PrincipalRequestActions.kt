package com.vs.schoolmessenger.School.PrincipalRequest.Utils

import android.app.AlertDialog
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.Toast
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatActivity
import com.google.gson.JsonObject
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.LeaveRequests.Model.LeaveApproveRequest
import com.vs.schoolmessenger.School.PrincipalRequest.Model.RequestList.PrincipalRequestItem
import com.vs.schoolmessenger.databinding.DialogPrincipalRequestConfirmBinding
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestKeys as K

/**
 * Approve / Reject / Acknowledge popup + the existing APIs (no change to those APIs or models):
 *  - Student leave  APPROVE / REJECT -> comm/api/leave-req/update-status            { id, is_approve }
 *  - Staff leave    APPROVE / REJECT -> comm/api/leave-req-for-staff/update-status  { id, is_approve }
 *  - Parent concern ACKNOWLEDGE      -> admin/api/parent-concern/action-Taken
 *                                       { concern_id, action: "acknowledge", description, student_id }
 * ACTION_TAKEN opens the Action taken screen (onOpenActionTaken).
 * Create it in setupViews() after appViewModel.init() so the observers are added once.
 */
class PrincipalRequestActions(
    private val activity: AppCompatActivity,
    private val appViewModel: App,
    private val accessToken: String,
    private val onSuccess: (message: String?) -> Unit,
    private val onOpenActionTaken: (PrincipalRequestItem) -> Unit
) {

    private var dialog: Dialog? = null
    private var dialogBinding: DialogPrincipalRequestConfirmBinding? = null
    private var currentAction: String = ""

    // Only answers for a call made from here are handled
    private var inFlight = false

    init {
        appViewModel.isleaverequestapprove?.observe(activity) { response ->
            onResult(response?.status == true, response?.message)
        }
        appViewModel.isstaffleaverequestapprove?.observe(activity) { response ->
            onResult(response?.status == true, response?.message)
        }
        appViewModel.isActionTakenConcern?.observe(activity) { response ->
            onResult(response?.status == true, response?.message)
        }
    }

    fun start(item: PrincipalRequestItem, action: String) {
        when (action) {
            K.ACTION_APPROVE, K.ACTION_REJECT, K.ACTION_ACKNOWLEDGE -> showDialog(item, action)
            K.ACTION_TAKEN -> onOpenActionTaken(item)
        }
    }

    private fun showDialog(item: PrincipalRequestItem, action: String) {
        if (dialog?.isShowing == true || inFlight) return
        currentAction = action
        val b = DialogPrincipalRequestConfirmBinding.inflate(LayoutInflater.from(activity))
        dialogBinding = b

        val leave = PrincipalRequestDisplay.leave(item)
        val concern = PrincipalRequestDisplay.concern(item)
        val by = item.requested_by.orEmpty()

        // Icon + title
        val icon: Int
        val iconBg: Int
        val iconFg: Int
        val title: Int
        when (action) {
            K.ACTION_APPROVE -> {
                icon = R.drawable.ic_pr_check; iconBg = R.color.pr_approved_bg; iconFg = R.color.pr_approved_fg
                title = R.string.pr_dialog_approve_title
            }

            K.ACTION_REJECT -> {
                icon = R.drawable.ic_pr_close; iconBg = R.color.pr_rejected_bg; iconFg = R.color.pr_rejected_fg
                title = R.string.pr_dialog_reject_title
            }

            else -> {
                icon = R.drawable.ic_pr_eye; iconBg = R.color.pr_ack_bg; iconFg = R.color.pr_ack_fg
                title = R.string.pr_dialog_ack_title
            }
        }
        setIcon(b, icon, iconBg, iconFg)
        b.lblDialogTitle.setText(title)

        // "Name · Casual Leave · 3 days" / "Name · Fee Related Query"
        if (leave != null) {
            b.lblDialogSubtitle.text = listOf(
                by, leave.leaveType.orEmpty(), PrincipalRequestFormat.days(activity, leave.noOfDays)
            ).filter { it.isNotBlank() }.joinToString(" · ")
            b.lblBoxTop.text = PrincipalRequestDisplay.leaveRange(activity, leave)
            b.lblBoxBottom.text = activity.getString(R.string.pr_reason_prefix, leave.reason.orEmpty().trim())
        } else {
            b.lblDialogSubtitle.text = listOf(by, concern?.type_name ?: item.sub_title.orEmpty())
                .filter { it.isNotBlank() }.joinToString(" · ")
            b.lblBoxTop.text = activity.getString(
                R.string.pr_raised, PrincipalRequestFormat.dateTime(concern?.raised_on ?: item.requested_on)
            )
            b.lblBoxBottom.text = concern?.description.orEmpty().trim()
        }
        b.lblBoxBottom.visibility = if (b.lblBoxBottom.text.isNullOrBlank()) View.GONE else View.VISIBLE

        // Acknowledge: empty message box (only the hint is shown)
        if (action == K.ACTION_ACKNOWLEDGE) {
            b.lytDialogNote.visibility = View.VISIBLE
        }

        b.btnDialogConfirm.background = PrincipalRequestStyle.rounded(
            activity, if (action == K.ACTION_REJECT) R.color.pr_reject_button else R.color.pr_primary, 12f
        )
        setBusy(false)

        b.btnDialogCancel.setOnClickListener { if (!inFlight) dismissDialog() }
        b.btnDialogConfirm.setOnClickListener {
            if (inFlight) return@setOnClickListener
            val note = b.edtDialogNote.text?.toString()?.trim().orEmpty()
            if (action == K.ACTION_ACKNOWLEDGE) {
                // Acknowledgement message is mandatory (EditText error, same as other screens)
                if (note.isEmpty()) {
                    b.edtDialogNote.error = activity.getString(R.string.This_field_required)
                    b.edtDialogNote.requestFocus()
                    return@setOnClickListener
                }
                // Ask for confirmation first (same as SchoolRaiseConcernAdapter); API only on Submit
                confirmAcknowledge { submit(item, action, note) }
            } else {
                submit(item, action, note)
            }
        }

        dialog = Dialog(activity).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            setContentView(b.root)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setCanceledOnTouchOutside(true)
            setOnCancelListener { if (!inFlight) dismissDialog() }
            setOnDismissListener { dialogBinding = null }
            val metrics = activity.resources.displayMetrics
            val width = (metrics.widthPixels - PrincipalRequestStyle.dp(activity, 48f))
                .coerceAtMost(PrincipalRequestStyle.dp(activity, 342f))
            show()
            window?.setLayout(width, ViewGroup.LayoutParams.WRAP_CONTENT)
        }
    }

    private fun confirmAcknowledge(onConfirmed: () -> Unit) {
        AlertDialog.Builder(activity)
            .setTitle(activity.getString(R.string.confirm_acknowledge))
            .setMessage(activity.getString(R.string.are_you_sure_you_want_to_submit))
            .setNegativeButton(activity.getString(R.string.Cancel)) { alertDialog, _ ->
                alertDialog.dismiss()
            }
            .setPositiveButton(activity.getString(R.string.submit)) { alertDialog, _ ->
                alertDialog.dismiss()
                // The acknowledge popup may have been closed meanwhile
                if (dialog?.isShowing == true && !inFlight) onConfirmed()
            }
            .show()
    }

    private fun submit(item: PrincipalRequestItem, action: String, note: String) {
        when (action) {
            K.ACTION_APPROVE, K.ACTION_REJECT -> {
                // id: request_details.id of the leave (same value as the card "id")
                val leaveId = when (item.request_type) {
                    K.TYPE_STUDENT_LEAVE -> item.studentLeave()?.id
                    K.TYPE_STAFF_LEAVE -> item.staffLeave()?.id
                    else -> null
                } ?: item.id
                if (leaveId.isNullOrBlank()) return showError(null)
                val request = LeaveApproveRequest(id = leaveId, is_approve = action == K.ACTION_APPROVE)
                setBusy(true)
                if (item.request_type == K.TYPE_STAFF_LEAVE) {
                    appViewModel.isStaffleaverequestapprove(accessToken, request, activity)
                } else {
                    appViewModel.isleaverequestapprove(accessToken, request, activity)
                }
            }

            K.ACTION_ACKNOWLEDGE -> {
                // concern_id / student_id: request_details of the concern
                val concern = item.parentConcern()
                val concernId = concern?.id ?: item.id
                val studentId = concern?.student_id
                if (concernId.isNullOrBlank() || studentId.isNullOrBlank()) return showError(null)
                val body = JsonObject().apply {
                    addProperty("concern_id", concernId)
                    addProperty("action", K.CONCERN_ACTION_ACKNOWLEDGE)
                    addProperty("description", note)
                    addProperty("student_id", studentId)
                }
                setBusy(true)
                appViewModel.isActionTakenConcern(accessToken, body, activity)
            }
        }
    }

    private fun onResult(success: Boolean, message: String?) {
        if (!inFlight) return
        setBusy(false)
        if (success) {
            dismissDialog()
            onSuccess(message)
        } else {
            showError(message)
        }
    }

    private fun showError(message: String?) {
        Toast.makeText(
            activity,
            message?.takeIf { it.isNotBlank() } ?: activity.getString(R.string.Something_went_wrong_Please_try_again),
            Toast.LENGTH_SHORT
        ).show()
    }

    private fun setBusy(busy: Boolean) {
        inFlight = busy
        val b = dialogBinding ?: return
        @StringRes val label = when (currentAction) {
            K.ACTION_APPROVE -> if (busy) R.string.pr_approving else R.string.pr_action_approve
            K.ACTION_REJECT -> if (busy) R.string.pr_rejecting else R.string.pr_action_reject
            else -> if (busy) R.string.pr_sending else R.string.pr_action_acknowledge
        }
        b.btnDialogConfirm.setText(label)
        b.btnDialogConfirm.alpha = if (busy) 0.7f else 1f
        b.btnDialogCancel.isEnabled = !busy
        b.edtDialogNote.isEnabled = !busy
        dialog?.setCancelable(!busy)
    }

    private fun setIcon(b: DialogPrincipalRequestConfirmBinding, @DrawableRes icon: Int, @ColorRes bg: Int, @ColorRes fg: Int) {
        b.lytDialogIcon.background = PrincipalRequestStyle.oval(activity, bg)
        b.imgDialogIcon.setImageResource(icon)
        PrincipalRequestStyle.tint(b.imgDialogIcon, fg)
    }

    private fun dismissDialog() {
        dialog?.dismiss()
        dialog = null
        dialogBinding = null
    }

    // Call from onDestroy so the dialog does not leak
    fun release() {
        dismissDialog()
    }
}
