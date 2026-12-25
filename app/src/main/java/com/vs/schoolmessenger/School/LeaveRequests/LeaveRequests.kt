package com.vs.schoolmessenger.School.LeaveRequests

import android.content.Intent
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Dashboard.School.SchoolDashboard
import com.vs.schoolmessenger.Parent.RequestLeave.MonthWiseLeaveData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.ApproveStaffLeaveRequest.ApproveStaffLeaveRequest
import com.vs.schoolmessenger.School.LeaveRequests.Model.LeaveApproveRequest
import com.vs.schoolmessenger.School.LeaveRequests.Model.LeaveData
import com.vs.schoolmessenger.School.LeaveRequests.Response.LeaveActionResponse
import com.vs.schoolmessenger.School.LeaveRequests.Response.LeaveRequestResponse
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.databinding.LeaveRequestsBinding

/** Approve student leave: applications by month, filtered by status and search, to approve or reject. */
class LeaveRequests : BaseActivity<LeaveRequestsBinding>() {

    /** A decision that was sent and waits for its answer. */
    private class Decision(val leave: LeaveData, val isApprove: Boolean)

    private lateinit var tabs: LeaveTabs
    private val leaveAdapter = LeaveRequestAdapter(::askToDecide)
    private var appViewModel: App? = null
    private var accessToken = ""
    private var months: List<MonthWiseLeaveData> = emptyList()
    private var sentDecision: Decision? = null
    private var notifiedLeaveId: String? = null

    override fun getViewBinding() = LeaveRequestsBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        keepContentAboveKeyboard()
        if (intent.getBooleanExtra(Constant.fromNotification, false)) readNotification()

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        setupHeader(staff?.school_name.orEmpty())
        setupSearch()
        tabs = LeaveTabs(binding.scrollTabs, binding.lytTabs) {
            showLeaves { binding.rcyleaverequest.scrollToPosition(0) }
        }
        binding.rcyleaverequest.adapter = leaveAdapter
        binding.lblTryAgain.setOnClickListener { loadLeaves() }

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel?.init()
        appViewModel?.getleaverequest?.observe(this) { onLeavesLoaded(it) }
        appViewModel?.isleaverequestapprove?.observe(this) { onDecisionAnswered(it) }
        loadLeaves()
    }

    private fun readNotification() {
        Constant.isParentChoose = false
        val schoolId = intent.getStringExtra(Constant.institute_id)
        SharedPreference.getUserDetails(this)?.staff_details?.find { it.school_id == schoolId }
            ?.let { SharedPreference.putStaffDetails(this, it) }
        intent.getStringExtra(Constant.menu_name)?.let { Constant.isSelectedMenuName = it }
        if (intent.getIntExtra(Constant.msg_id, -1) != -1) {
            notifiedLeaveId = intent.getStringExtra(Constant.header_id)
        }
    }

    private fun setupHeader(schoolName: String) = with(binding.toolbarLayout) {
        imgBack.setOnClickListener { onBackPressed() }
        lblParentToolBar.text = Constant.isSelectedMenuName
        lblSchoolName.isVisible = true
        lblSchoolName.text = schoolName
        lblSchoolName.typeface = ResourcesCompat.getFont(this@LeaveRequests, R.font.app_font_semibold)
        lblSchoolName.setOnClickListener {
            startActivity(Intent(this@LeaveRequests, ApproveStaffLeaveRequest::class.java))
        }
        lytTitleAndName.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            marginEnd = resources.getDimensionPixelSize(R.dimen.fourty) // a long title stays clear of the search icon
        }
        imgSearchToolBar.contentDescription = getString(R.string.sc_search)
        imgSearchToolBar.setOnClickListener { if (binding.lytSearch.isVisible) closeSearch() else openSearch() }
    }

    private fun setupSearch() {
        binding.imgCloseSearch.setOnClickListener { closeSearch() }
        binding.txtLeaveSearch.doAfterTextChanged { if (months.isNotEmpty()) showLeaves() }
    }

    private fun openSearch() {
        binding.lytSearch.isVisible = true
        binding.txtLeaveSearch.requestFocus()
        keyboard()?.showSoftInput(binding.txtLeaveSearch, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun closeSearch() {
        binding.lytSearch.isVisible = false
        binding.txtLeaveSearch.text.clear()
        keyboard()?.hideSoftInputFromWindow(binding.txtLeaveSearch.windowToken, 0)
    }

    private fun keyboard() = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager

    private fun loadLeaves() {
        binding.scrollEmpty.isVisible = false
        Constant.showLoading(this)
        appViewModel?.getleaverequest(accessToken, Constant.STAFF__, this)
    }

    private fun onLeavesLoaded(response: LeaveRequestResponse?) {
        Constant.hideLoading(this)
        months = response?.takeIf { it.status }?.data.orEmpty().filter { !it.details.isNullOrEmpty() }
        val hasLeaves = months.isNotEmpty()
        binding.scrollTabs.isVisible = hasLeaves
        binding.toolbarLayout.imgSearchToolBar.isVisible = hasLeaves
        when {
            hasLeaves -> showLeaves(::showNotifiedLeave)
            response == null -> showEmpty(getString(R.string.Something_went_wrong_Please_try_again), canRetry = true)
            else -> showEmpty(response.message.orEmpty().ifBlank { getString(R.string.sc_leave_none) })
        }
    }

    /** Shows the applications of the chosen tab and search; [onShown] runs when the list has them. */
    private fun showLeaves(onShown: () -> Unit = {}) {
        val search = binding.txtLeaveSearch.text.toString().trim()
        val rows = LeaveRow.of(months, tabs.selected, search)
        if (rows.isEmpty()) {
            showEmpty(
                if (search.isEmpty()) getString(tabs.selected.empty)
                else getString(R.string.sc_leave_no_match, search)
            )
        } else {
            binding.scrollEmpty.isVisible = false
            binding.rcyleaverequest.isVisible = true
        }
        leaveAdapter.submitList(rows) { onShown() }
    }

    private fun showEmpty(message: String, canRetry: Boolean = false) {
        binding.lblEmpty.text = message
        binding.lblTryAgain.isVisible = canRetry
        binding.scrollEmpty.isVisible = true
        binding.rcyleaverequest.isVisible = false
    }

    /** Opened from a notification: moves to its application and marks it for a moment. */
    private fun showNotifiedLeave() {
        val leaveId = notifiedLeaveId ?: return
        notifiedLeaveId = null
        val position = leaveAdapter.currentList.indexOfFirst { it is LeaveRow.Application && it.leave.id == leaveId }
        if (position == -1) return
        binding.rcyleaverequest.scrollToPosition(position)
        binding.rcyleaverequest.post {
            val card = binding.rcyleaverequest.findViewHolderForAdapterPosition(position)?.itemView ?: return@post
            card.softenWith(R.color.light_yellow_5)
            card.postDelayed({ card.backgroundTintList = null }, Constant.TIME_OUT)
        }
    }

    private fun askToDecide(leave: LeaveData, isApprove: Boolean) {
        LeaveSheets.confirm(this, leave, isApprove) {
            Constant.showLoading(this)
            sentDecision = Decision(leave, isApprove)
            appViewModel?.isleaverequestapprove(accessToken, LeaveApproveRequest(leave.id, isApprove), this)
        }
    }

    private fun onDecisionAnswered(response: LeaveActionResponse?) {
        val decision = sentDecision ?: return
        sentDecision = null
        Constant.hideLoading(this)
        if (response?.status == true) {
            decision.leave.status = if (decision.isApprove) Constant.approved else Constant.rejected
            showLeaves()
            LeaveSheets.done(this, decision.leave, decision.isApprove, response.message.orEmpty())
        } else {
            Constant.showDataValidation(
                getString(R.string.fail),
                response?.message ?: getString(R.string.Something_went_wrong_Please_try_again),
                this
            )
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        val intent = Intent(this, SchoolDashboard::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        finish()
    }
}
