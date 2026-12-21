package com.vs.schoolmessenger.School.PrincipalRequest

import android.app.Activity
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.view.View
import android.widget.LinearLayout
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.PrincipalRequest.Adapter.PrincipalRequestListAdapter
import com.vs.schoolmessenger.School.PrincipalRequest.Model.Details.ParentConcernDetails
import com.vs.schoolmessenger.School.PrincipalRequest.Model.Details.RequestFile
import com.vs.schoolmessenger.School.PrincipalRequest.Model.RequestList.PrincipalRequestItem
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.LeaveInfo
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestActions
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestAttachments
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestDisplay
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestFormat
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestKeys
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestStyle
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.ItemPrincipalRequestDetailRowBinding
import com.vs.schoolmessenger.databinding.ItemPrincipalRequestProgressStepBinding
import com.vs.schoolmessenger.databinding.PrincipalRequestDetailBinding

/**
 * Principal Request detail. The request comes from the list screen (EXTRA_REQUEST_JSON, one item of
 * principal-request-list), so this screen makes no list call. After an action it returns RESULT_OK
 * with the API message and the list reloads.
 */
class PrincipalRequestDetail : BaseActivity<PrincipalRequestDetailBinding>() {

    override fun getViewBinding(): PrincipalRequestDetailBinding =
        PrincipalRequestDetailBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var item: PrincipalRequestItem? = null
    private lateinit var actions: PrincipalRequestActions
    private lateinit var actionTakenLauncher: ActivityResultLauncher<Intent>

    // Concern description: "Read more" after 320 characters (design), 6 lines when collapsed
    private var descExpanded = false

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )
        binding.toolbarLayout.imgBack.setOnClickListener { finish() }

        // Request from the list screen
        val request = intent.getStringExtra(PrincipalRequestKeys.EXTRA_REQUEST_JSON)?.let {
            try {
                Gson().fromJson(it, PrincipalRequestItem::class.java)
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
        if (request == null) {
            finish()
            return
        }
        item = request

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()

        // Access token of the logged-in staff
        val token = SharedPreference.getStaffDetails(this)?.access_token.orEmpty()

        // Action taken screen returns RESULT_OK + the API message -> back to the list with it
        actionTakenLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                finishWithResult(result.data?.getStringExtra(PrincipalRequestKeys.EXTRA_RESULT_MESSAGE))
            }
        }

        actions = PrincipalRequestActions(
            this, appViewModel!!, token,
            onSuccess = { message -> finishWithResult(message) },
            onOpenActionTaken = { openActionTaken(it) }
        )

        render(request)
    }

    private fun render(item: PrincipalRequestItem) {
        val type = PrincipalRequestStyle.type(item.request_type)
        val leave = PrincipalRequestDisplay.leave(item)
        val concern = PrincipalRequestDisplay.concern(item)

        // Header: type label + "Request #id · Applied / Raised <date>"
        binding.toolbarLayout.lblParentToolBar.text = item.request_type_label ?: getString(type.label)
        binding.toolbarLayout.lblSchoolName.visibility = View.VISIBLE
        binding.toolbarLayout.lblSchoolName.text = getString(
            if (leave != null) R.string.pr_request_applied else R.string.pr_request_raised,
            item.id.orEmpty(),
            PrincipalRequestFormat.date(item.requested_on)
        )

        renderProfile(item, type)
        if (leave != null) {
            renderLeave(item, leave, type)
        } else {
            renderConcern(item, concern, type)
        }
        renderActions(item)
    }

    // ---------------- profile card ----------------

    private fun renderProfile(item: PrincipalRequestItem, type: PrincipalRequestStyle.TypeStyle) {
        val name = item.requested_by.orEmpty()
        binding.lblAvatar.text = PrincipalRequestFormat.initials(name)
        binding.lblAvatar.background = PrincipalRequestStyle.oval(this, type.tint)
        PrincipalRequestStyle.textColor(binding.lblAvatar, type.ink)
        binding.lblDetailName.text = name

        // Meta: sub_title of the request (+ staff / student id from request_details)
        val subTitle = item.sub_title.orEmpty()
        val meta = when (item.request_type) {
            PrincipalRequestKeys.TYPE_STAFF_LEAVE -> {
                val staff = item.staffLeave()
                val role = subTitle.ifBlank { staff?.role.orEmpty() }
                val staffId = staff?.staff_id.orEmpty()
                if (staffId.isBlank()) role else getString(R.string.pr_staff_meta, role, staffId)
            }

            PrincipalRequestKeys.TYPE_PARENT_CONCERN -> {
                val studentId = item.parentConcern()?.student_id.orEmpty()
                if (studentId.isBlank()) subTitle else getString(R.string.pr_student_meta, subTitle, studentId)
            }

            else -> subTitle
        }
        binding.lblDetailMeta.text = meta
        binding.lblDetailMeta.visibility = if (meta.isBlank()) View.GONE else View.VISIBLE

        // Call: staff leave mobile_no only
        val mobile = if (item.request_type == PrincipalRequestKeys.TYPE_STAFF_LEAVE) {
            item.staffLeave()?.mobile_no?.trim().orEmpty()
        } else ""
        if (isProvided(mobile)) {
            binding.btnCall.visibility = View.VISIBLE
            binding.btnCall.contentDescription = getString(R.string.pr_call, name)
            binding.btnCall.setOnClickListener {
                try {
                    startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$mobile")))
                } catch (e: Exception) {
                    e.printStackTrace()
                }
            }
        } else {
            binding.btnCall.visibility = View.GONE
        }

        // Status pill: the API "status" text (e.g. "Waiting for approval")
        PrincipalRequestStyle.bindStatusPill(
            binding.lblDetailStatus, binding.viewDetailDot, item.status_key,
            item.status?.takeIf { it.isNotBlank() }
                ?: PrincipalRequestStyle.statusLabel(this, item.status_key, item.status),
            13f
        )
    }

    // ---------------- leave ----------------

    private fun renderLeave(item: PrincipalRequestItem, leave: LeaveInfo, type: PrincipalRequestStyle.TypeStyle) {
        // Approved / Rejected banner
        val approved = item.status_key == PrincipalRequestKeys.KEY_APPROVED
        val rejected = item.status_key == PrincipalRequestKeys.KEY_REJECTED
        if (approved || rejected) {
            val bg = if (approved) R.color.pr_approved_bg else R.color.pr_rejected_bg
            val fg = if (approved) R.color.pr_approved_fg else R.color.pr_rejected_fg
            binding.lytDecision.visibility = View.VISIBLE
            binding.lytDecision.background = PrincipalRequestStyle.rounded(this, bg, 14f)
            binding.lytDecisionIcon.background = PrincipalRequestStyle.oval(this, fg)
            binding.imgDecisionIcon.setImageResource(if (approved) R.drawable.ic_pr_check else R.drawable.ic_pr_close)
            binding.lblDecisionTitle.text = getString(
                if (approved) R.string.pr_approved_by else R.string.pr_rejected_by, leave.approvedBy.orEmpty()
            )
            val on = PrincipalRequestFormat.dateTime(leave.updatedOn)
            binding.lblDecisionSub.text = on
            binding.lblDecisionSub.visibility = if (on.isBlank()) View.GONE else View.VISIBLE
            PrincipalRequestStyle.textColor(binding.lblDecisionTitle, fg)
            PrincipalRequestStyle.textColor(binding.lblDecisionSub, fg)
        } else {
            binding.lytDecision.visibility = View.GONE
        }

        // Leave details card
        binding.lytLeaveCard.visibility = View.VISIBLE
        val leaveType = leave.leaveType.orEmpty()
        binding.lblLeaveType.visibility = if (leaveType.isBlank()) View.GONE else View.VISIBLE
        binding.lblLeaveType.text = leaveType
        binding.lblLeaveType.background = PrincipalRequestStyle.rounded(this, type.tint, 14f)
        PrincipalRequestStyle.textColor(binding.lblLeaveType, type.text)
        binding.lblLeaveDays.text = PrincipalRequestFormat.days(this, leave.noOfDays)

        binding.lblFromDate.text = PrincipalRequestFormat.date(leave.from)
        binding.lblFromSub.text = dayAndSession(leave.from, leave.fromSession)
        binding.lblToDate.text = PrincipalRequestFormat.date(leave.to)
        binding.lblToSub.text = dayAndSession(leave.to, leave.toSession)
        binding.lblFromSub.visibility = if (binding.lblFromSub.text.isBlank()) View.GONE else View.VISIBLE
        binding.lblToSub.visibility = if (binding.lblToSub.text.isBlank()) View.GONE else View.VISIBLE

        binding.lblReason.text = leave.reason.orEmpty().trim()

        // Rows: Applied on (+ staff contact details)
        val rows = mutableListOf(
            getString(R.string.pr_applied_on) to PrincipalRequestFormat.dateTime(leave.appliedOn ?: item.requested_on)
        )
        if (item.request_type == PrincipalRequestKeys.TYPE_STAFF_LEAVE) {
            val staff = item.staffLeave()
            rows.add(getString(R.string.pr_mobile) to PrincipalRequestFormat.phone(staff?.mobile_no))
            rows.add(getString(R.string.pr_email) to staff?.email.orEmpty())
            rows.add(getString(R.string.pr_address) to staff?.address.orEmpty())
        }
        renderRows(rows)
    }

    // "Thu · First Half" (session as sent)
    private fun dayAndSession(date: String?, session: String?): String =
        listOf(PrincipalRequestFormat.weekday(date), session.orEmpty().trim())
            .filter { it.isNotBlank() }.joinToString(" · ")

    private fun renderRows(rows: List<Pair<String, String>>) {
        binding.lytRowsCard.removeAllViews()
        binding.lytRowsCard.visibility = if (rows.isEmpty()) View.GONE else View.VISIBLE
        rows.forEachIndexed { index, (key, value) ->
            val row = ItemPrincipalRequestDetailRowBinding.inflate(layoutInflater, binding.lytRowsCard, false)
            row.lblRowKey.text = key
            // "--" / empty from the API -> "Not provided" (muted)
            if (isProvided(value)) {
                row.lblRowValue.text = value.trim()
                PrincipalRequestStyle.textColor(row.lblRowValue, R.color.pr_text)
            } else {
                row.lblRowValue.setText(R.string.pr_not_provided)
                PrincipalRequestStyle.textColor(row.lblRowValue, R.color.pr_text_muted)
            }
            row.viewRowDivider.visibility = if (index < rows.size - 1) View.VISIBLE else View.GONE
            binding.lytRowsCard.addView(row.root)
        }
    }

    private fun isProvided(value: String?): Boolean {
        val v = value?.trim().orEmpty()
        return v.isNotEmpty() && v != "--"
    }

    // ---------------- parent concern ----------------

    private fun renderConcern(
        item: PrincipalRequestItem,
        concern: ParentConcernDetails?,
        type: PrincipalRequestStyle.TypeStyle
    ) {
        binding.lytConcernCard.visibility = View.VISIBLE

        val typeName = concern?.type_name ?: item.sub_title.orEmpty()
        binding.lytConcernType.visibility = if (typeName.isBlank()) View.GONE else View.VISIBLE
        binding.lytConcernType.background = PrincipalRequestStyle.rounded(this, type.tint, 14f)
        binding.lblConcernType.text = typeName
        PrincipalRequestStyle.textColor(binding.lblConcernType, type.text)
        PrincipalRequestStyle.tint(binding.imgConcernType, type.text)

        val raised = PrincipalRequestFormat.dateTime(concern?.raised_on ?: item.requested_on)
        binding.lblConcernRaised.text = getString(R.string.pr_raised, raised)
        binding.lblConcernRaised.visibility = if (raised.isBlank()) View.GONE else View.VISIBLE

        val description = concern?.description.orEmpty().trim()
        binding.lblConcernDesc.text = description
        binding.lblConcernDesc.visibility = if (description.isEmpty()) View.GONE else View.VISIBLE
        val canExpand = description.length > DESCRIPTION_LIMIT
        binding.btnReadMore.visibility = if (canExpand) View.VISIBLE else View.GONE
        bindDescription(canExpand)
        binding.btnReadMore.setOnClickListener {
            descExpanded = !descExpanded
            bindDescription(true)
        }

        // Attachments of the concern (raise concern attachment UI)
        val files = concern?.file_path.orEmpty().filter { !it.url.isNullOrBlank() }
        if (files.isNotEmpty()) {
            binding.lytFilesCard.visibility = View.VISIBLE
            binding.lblFilesTitle.text = getString(R.string.pr_attachments_count, files.size)
            bindFiles(files, binding.lytConcernFiles)
        } else {
            binding.lytFilesCard.visibility = View.GONE
        }

        renderProgress(item, concern)
    }

    private fun bindDescription(canExpand: Boolean) {
        binding.lblConcernDesc.maxLines = if (canExpand && !descExpanded) COLLAPSED_LINES else Int.MAX_VALUE
        binding.btnReadMore.setText(if (descExpanded) R.string.pr_show_less else R.string.pr_read_more)
    }

    private fun bindFiles(
        files: List<RequestFile>,
        strip: com.vs.schoolmessenger.databinding.LayoutPrincipalRequestAttachmentsBinding
    ) {
        PrincipalRequestAttachments.bind(this, files, strip.root, strip.rcyAttachments, strip.lblAttachmentsMore)
    }

    private data class Step(
        val title: String,
        val meta: String,
        val done: Boolean,
        val note: String,
        val files: List<RequestFile>
    )

    private fun renderProgress(item: PrincipalRequestItem, concern: ParentConcernDetails?) {
        binding.lytProgressCard.visibility = View.VISIBLE

        // Done steps from request_details: acknowledged_by / action_taken_by (or the is_ flags)
        val ackBy = concern?.acknowledged_by.orEmpty().trim()
        val actBy = concern?.action_taken_by.orEmpty().trim()
        val ackDone = ackBy.isNotEmpty() || concern?.is_acknowledged == true
        val actDone = actBy.isNotEmpty() || concern?.is_action == true

        val steps = listOf(
            Step(
                getString(R.string.pr_step_raised_by_parent),
                PrincipalRequestFormat.dateTime(concern?.raised_on ?: item.requested_on),
                true, "", emptyList()
            ),
            Step(
                if (ackDone && ackBy.isNotEmpty()) getString(R.string.pr_acknowledged_by, ackBy)
                else getString(R.string.pr_step_acknowledgement),
                when {
                    ackDone -> PrincipalRequestFormat.dateTime(concern?.acknowledged_on)
                    actDone -> getString(R.string.pr_step_skipped)
                    else -> getString(R.string.pr_step_waiting)
                },
                ackDone, concern?.acknowledgement.orEmpty().trim(), emptyList()
            ),
            Step(
                if (actDone && actBy.isNotEmpty()) getString(R.string.pr_action_taken_by, actBy)
                else getString(R.string.pr_step_action_taken),
                if (actDone) PrincipalRequestFormat.dateTime(concern?.action_taken_on)
                else getString(R.string.pr_step_waiting),
                actDone, concern?.action_taken.orEmpty().trim(),
                concern?.action_file_path.orEmpty().filter { !it.url.isNullOrBlank() }
            )
        )
        val current = steps.indexOfFirst { !it.done }

        binding.lytSteps.removeAllViews()
        steps.forEachIndexed { index, step ->
            val b = ItemPrincipalRequestProgressStepBinding.inflate(layoutInflater, binding.lytSteps, false)
            val isLast = index == steps.size - 1
            val isCurrent = index == current

            b.lytStepDot.background = stepDot(
                fill = if (step.done) R.color.pr_success else R.color.white,
                stroke = when {
                    step.done -> R.color.pr_success
                    isCurrent -> R.color.pr_primary
                    else -> R.color.pr_dot_idle
                }
            )
            b.imgStepCheck.visibility = if (step.done) View.VISIBLE else View.GONE

            if (isLast) {
                b.viewStepLine.visibility = View.GONE
            } else {
                b.viewStepLine.visibility = View.VISIBLE
                b.viewStepLine.background = PrincipalRequestStyle.rounded(
                    this, if (steps[index + 1].done) R.color.pr_success else R.color.pr_line_idle, 1f
                )
            }

            b.lblStepTitle.text = step.title
            PrincipalRequestStyle.textColor(
                b.lblStepTitle, if (step.done || isCurrent) R.color.pr_text else R.color.pr_text_muted
            )
            b.lblStepMeta.text = step.meta
            b.lblStepMeta.visibility = if (step.meta.isBlank()) View.GONE else View.VISIBLE
            b.lblStepNote.text = step.note
            b.lblStepNote.visibility = if (step.note.isEmpty()) View.GONE else View.VISIBLE
            bindFiles(step.files, b.lytStepFiles)

            b.lytStepBody.setPadding(0, 0, 0, if (isLast) 0 else PrincipalRequestStyle.dp(this, 18f))
            binding.lytSteps.addView(b.root)
        }
    }

    private fun stepDot(@ColorRes fill: Int, @ColorRes stroke: Int): GradientDrawable = GradientDrawable().apply {
        shape = GradientDrawable.OVAL
        setColor(ContextCompat.getColor(this@PrincipalRequestDetail, fill))
        setStroke(PrincipalRequestStyle.dp(this@PrincipalRequestDetail, 2f), ContextCompat.getColor(this@PrincipalRequestDetail, stroke))
    }

    // ---------------- actions ----------------

    private fun renderActions(item: PrincipalRequestItem) {
        val list = PrincipalRequestStyle.sortedActions(item.actions)
        binding.lytDetailActions.removeAllViews()
        if (list.isEmpty()) {
            binding.lytDetailActions.visibility = View.GONE
            return
        }
        binding.lytDetailActions.visibility = View.VISIBLE
        list.forEachIndexed { index, action ->
            val button = PrincipalRequestListAdapter.actionButton(this, action, heightDp = 48f, textSp = 15f)
            val params = LinearLayout.LayoutParams(0, button.layoutParams.height, 1f)
            if (index > 0) params.marginStart = PrincipalRequestStyle.dp(this, 10f)
            binding.lytDetailActions.addView(button, params)
            button.setOnClickListener { actions.start(item, action) }
        }
    }

    private fun openActionTaken(item: PrincipalRequestItem) {
        val intent = Intent(this, PrincipalRequestActionTaken::class.java)
        intent.putExtra(PrincipalRequestKeys.EXTRA_REQUEST_JSON, Gson().toJson(item))
        actionTakenLauncher.launch(intent)
    }

    private fun finishWithResult(message: String?) {
        setResult(Activity.RESULT_OK, Intent().putExtra(PrincipalRequestKeys.EXTRA_RESULT_MESSAGE, message))
        finish()
    }

    override fun onDestroy() {
        if (::actions.isInitialized) actions.release()
        super.onDestroy()
    }

    companion object {
        private const val DESCRIPTION_LIMIT = 320
        private const val COLLAPSED_LINES = 6
    }
}
