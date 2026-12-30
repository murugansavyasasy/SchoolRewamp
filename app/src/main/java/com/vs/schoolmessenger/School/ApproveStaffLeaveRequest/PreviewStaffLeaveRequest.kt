package com.vs.schoolmessenger.School.ApproveStaffLeaveRequest

import android.content.Context
import android.content.Intent
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.ApproveStaffLeaveRequest.Model.StaffLeaveRequestHistory.StaffLeaveData
import com.vs.schoolmessenger.School.ApproveStaffLeaveRequest.Model.StaffLeaveRequestHistory.asApplication
import com.vs.schoolmessenger.School.ApproveStaffLeaveRequest.Model.StaffLeaveRequestHistory.getStaffLeaveRequestHistory
import com.vs.schoolmessenger.School.LeaveRequests.LeaveApplication
import com.vs.schoolmessenger.School.LeaveRequests.LeaveButtons
import com.vs.schoolmessenger.School.LeaveRequests.LeaveSheets
import com.vs.schoolmessenger.School.LeaveRequests.Model.LeaveApproveRequest
import com.vs.schoolmessenger.School.LeaveRequests.show
import com.vs.schoolmessenger.School.LeaveRequests.showDates
import com.vs.schoolmessenger.School.LeaveRequests.showStatus
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.databinding.ItemStaffContactBinding
import com.vs.schoolmessenger.databinding.ItemStaffLeaveHistoryBinding
import com.vs.schoolmessenger.databinding.PreviewStaffLeaveRequestBinding

/** One staff leave request to approve or reject, how to reach the staff member, and all their requests. */
class PreviewStaffLeaveRequest : BaseActivity<PreviewStaffLeaveRequestBinding>() {

    private var appViewModel: App? = null
    private var accessToken = ""
    private var history: List<StaffLeaveData> = emptyList()
    private var isApproving = false

    override fun getViewBinding() = PreviewStaffLeaveRequestBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        setupHeader(staff?.school_name.orEmpty())

        val request = Gson().fromJson(intent.getStringExtra(EXTRA_REQUEST), StaffLeaveData::class.java)
        if (request == null) {
            finish()
            return
        }
        showRequest(request.asApplication())
        showContact(request)

        val app = ViewModelProvider(this)[App::class.java]
        appViewModel = app
        app.init()
        app.getStaffleaverequesthistory?.observe(this) { onHistoryLoaded(it) }
        app.isstaffleaverequestapprove?.observe(this) {
            onDecisionAnswered(request.asApplication(), it?.status == true, it?.message)
        }
        Constant.showLoading(this)
        app.getStaffleaverequest(accessToken, request.staff_id.orEmpty(), this)
    }

    private fun setupHeader(schoolName: String) = with(binding.toolbarLayout) {
        imgBack.setOnClickListener { onBackPressed() }
        lblParentToolBar.text = Constant.isSelectedMenuName
        lblSchoolName.isVisible = true
        lblSchoolName.text = schoolName
        lblSchoolName.typeface = ResourcesCompat.getFont(this@PreviewStaffLeaveRequest, R.font.app_font_semibold)
    }

    private fun showRequest(request: LeaveApplication) =
        binding.request.show(request, LeaveButtons.DECIDE, ::askToDecide, onOpen = null)

    private fun showContact(request: StaffLeaveData) {
        val phone = request.mobile_no.known()
        val email = request.email.known()
        val address = request.address.known()
        binding.phone.show(R.drawable.ic_sc_phone_call, R.string.phone, phone) {
            Constant.redirectToDialPad(this, phone)
        }
        binding.email.show(R.drawable.ic_sc_envelope_simple_bold, R.string.email, email) {
            Constant.redirectToMail(this, email, "", "")
        }
        binding.address.show(R.drawable.ic_sc_map_pin, R.string.address, address)
        val hasContact = listOf(phone, email, address).any { it.isNotEmpty() }
        binding.lblContact.isVisible = hasContact
        binding.lytContact.isVisible = hasContact
    }

    /** The API sends "--" for a contact it does not have. */
    private fun String?.known(): String = orEmpty().trim().takeIf { it != NOT_KNOWN }.orEmpty()

    private fun ItemStaffContactBinding.show(icon: Int, label: Int, value: String, onClick: (() -> Unit)? = null) {
        root.isVisible = value.isNotEmpty()
        imgContact.setImageResource(icon)
        lblContactLabel.setText(label)
        lblContactValue.text = value
        imgOpen.isVisible = onClick != null
        if (onClick != null) root.setOnClickListener { onClick() }
    }

    private fun onHistoryLoaded(response: getStaffLeaveRequestHistory?) {
        Constant.hideLoading(this)
        history = response?.takeIf { it.status }?.data.orEmpty().flatMap { it.details.orEmpty() }
        showHistory()
        binding.lblNoHistory.isVisible = history.isEmpty()
        binding.lblNoHistory.text = when {
            response == null -> getString(R.string.Something_went_wrong_Please_try_again)
            else -> response.message.orEmpty().ifBlank { getString(R.string.sc_leave_none) }
        }
    }

    private fun showHistory() {
        binding.lytHistory.removeAllViews()
        history.forEach { request ->
            val leave = request.asApplication()
            ItemStaffLeaveHistoryBinding.inflate(layoutInflater, binding.lytHistory, true).apply {
                lblType.isVisible = leave.type.isNotEmpty()
                lblType.text = leave.type
                pill.showStatus(leave)
                lblDates.showDates(leave)
                lblDaysApplied.text = daysApplied(leave.days, request.applied_on.orEmpty())
                lblDaysApplied.isVisible = lblDaysApplied.text.isNotEmpty()
            }
        }
    }

    /** "3 days, Applied 25 Nov 2025", without the part the API did not send. */
    private fun daysApplied(days: String, appliedOn: String): String {
        val daysText = when (days) {
            "" -> ""
            Constant.one -> getString(R.string.one_view_att_one_day)
            else -> getString(R.string.one_view_att_n_days, days)
        }
        return if (daysText.isEmpty() || appliedOn.isBlank()) daysText
        else getString(R.string.one_view_att_days_applied, daysText, Constant.convertDateTimeFormat(appliedOn))
    }

    private fun askToDecide(leave: LeaveApplication, isApprove: Boolean) {
        LeaveSheets.confirm(this, leave, isApprove) {
            Constant.showLoading(this)
            isApproving = isApprove
            appViewModel?.isStaffleaverequestapprove(accessToken, LeaveApproveRequest(leave.id, isApprove), this)
        }
    }

    private fun onDecisionAnswered(request: LeaveApplication, isDone: Boolean, message: String?) {
        Constant.hideLoading(this)
        if (isDone) {
            val decided = request.decided(isApproving)
            showRequest(decided)
            history.find { it.id == decided.id }?.status = decided.status
            showHistory()
        }
        LeaveSheets.answer(this, request, isApproving, isDone, message)
    }

    companion object {
        private const val EXTRA_REQUEST = "staff_leave_request"
        private const val NOT_KNOWN = "--"

        /** [request] as the list API sent it. */
        fun intent(context: Context, request: StaffLeaveData): Intent =
            Intent(context, PreviewStaffLeaveRequest::class.java).putExtra(EXTRA_REQUEST, Gson().toJson(request))
    }
}
