package com.vs.schoolmessenger.Parent.RequestLeave

import android.content.Intent
import android.view.View
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.view.ContextThemeWrapper
import androidx.appcompat.widget.PopupMenu
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.tabs.TabLayout
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.Attendance.Attendance
import com.vs.schoolmessenger.Parent.RequestLeave.LeaveRequestModel.LeaveRequestDelete
import com.vs.schoolmessenger.Parent.RequestLeave.LeaveRequestModel.LeaveRequestDeleteResponse
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.LeaveRequests.LeaveApplication
import com.vs.schoolmessenger.School.LeaveRequests.LeaveMonth
import com.vs.schoolmessenger.School.LeaveRequests.LeaveRow
import com.vs.schoolmessenger.School.LeaveRequests.LeaveTab
import com.vs.schoolmessenger.School.LeaveRequests.Model.LeaveData
import com.vs.schoolmessenger.School.LeaveRequests.Response.LeaveRequestResponse
import com.vs.schoolmessenger.School.LeaveRequests.months
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.ParentLeaveRequestsBinding

/** Leave applications of the child by month: edit or cancel one that waits, open the out pass of an approved one. */
class LeaveRequest : BaseActivity<ParentLeaveRequestsBinding>() {

    private val leaveAdapter = ParentLeaveAdapter(::openMenu)
    private var appViewModel: App? = null
    private var accessToken = ""
    private var months: List<LeaveMonth> = emptyList()

    /** The applications as the API sent them, for the pages that need all of one. */
    private var leaves: Map<String, LeaveData> = emptyMap()
    private var cancelledLeaveId: String? = null
    private var notifiedLeaveId: String? = null

    override fun getViewBinding() = ParentLeaveRequestsBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        if (intent.getBooleanExtra(Constant.fromNotification, false)) readNotification()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, getString(R.string.leave_requests))
        keepContentAboveKeyboard()
        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        setupSearch()
        setupTabs()
        binding.rcyLeaves.adapter = leaveAdapter
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.getleaverequest?.observe(this, ::onLeavesAnswered)
            it.isleaverequestdelete?.observe(this, ::onCancelAnswered)
        }
        loadLeaves()
    }

    private fun readNotification() {
        Constant.isParentChoose = true
        val childId = intent.getStringExtra(Constant.receiverid)
        SharedPreference.getUserDetails(this)?.child_details?.find { it.child_id == childId }
            ?.let { SharedPreference.putChildDetails(this, it) }
        intent.getStringExtra(Constant.menu_name)?.let { Constant.isSelectedMenuName = it }
        if (intent.getIntExtra(Constant.msg_id, -1) != -1) notifiedLeaveId = intent.getStringExtra(Constant.header_id)
    }

    private fun setupSearch() {
        binding.toolbarLayout.imgSearchToolBar.contentDescription = getString(R.string.sc_lv_search_requests)
        binding.search.edtSearch.setHint(R.string.sc_lv_search_requests)
        binding.search.openWith(binding.toolbarLayout.imgSearchToolBar)
        binding.search.edtSearch.doAfterTextChanged { if (months.isNotEmpty()) showLeaves() }
    }

    private fun setupTabs() {
        if (isLargeText) binding.tabStatus.tabMode = TabLayout.MODE_SCROLLABLE
        LeaveTab.values().forEach { binding.tabStatus.addTab(binding.tabStatus.newTab().setText(it.label).setTag(it)) }
        binding.tabStatus.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                binding.search.close()
                showLeaves { binding.rcyLeaves.scrollToPosition(0) }
            }

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    private val selectedTab: LeaveTab
        get() = LeaveTab.values()[binding.tabStatus.selectedTabPosition.coerceAtLeast(0)]

    private fun loadLeaves() {
        binding.lytNone.root.isVisible = false
        Constant.showLoading(this)
        appViewModel?.getleaverequest(accessToken, Constant.STUDENT_, this)
    }

    private fun onLeavesAnswered(answer: LeaveRequestResponse?) {
        Constant.hideLoading(this)
        // Gson leaves the lists null when the API does not send them
        leaves = answer?.data.orEmpty().flatMap { it.details.orEmpty() }.associateBy { it.id.orEmpty() }
        months = answer?.months().orEmpty().map { month ->
            LeaveMonth(month.name, month.applications.map { it.copy(searchOnly = it.searchText()) })
        }.filter { it.applications.isNotEmpty() }
        if (months.isEmpty()) showNoLeaves(answer) else showLeaves(::pointOutNotified)
        showTools(months.isNotEmpty())
    }

    private fun showTools(hasLeaves: Boolean) {
        if (!hasLeaves) binding.search.close()
        binding.tabStatus.isVisible = hasLeaves
        binding.toolbarLayout.imgSearchToolBar.isVisible = hasLeaves
    }

    private fun showNoLeaves(answer: LeaveRequestResponse?) {
        leaveAdapter.submitList(emptyList())
        if (answer == null) {
            binding.lytNone.show(getString(R.string.Something_went_wrong_Please_try_again), ::loadLeaves)
        } else {
            binding.lytNone.show(answer.message.orEmpty().ifBlank { getString(R.string.no_list_found) })
        }
    }

    /** The applications of the chosen tab that hold every word of the search. */
    private fun showLeaves(onShown: () -> Unit = {}) {
        val words = binding.search.edtSearch.text.toString().trim().split(WHITESPACE)
        val found = months.map { month ->
            LeaveMonth(month.name, month.applications.filter { leave -> words.all { leave.searchOnly.contains(it, true) } })
        }
        val rows = LeaveRow.of(found, selectedTab, search = "")
        if (rows.isEmpty()) binding.lytNone.show(getString(R.string.no_list_found))
        else binding.lytNone.root.isVisible = false
        leaveAdapter.submitList(rows) { onShown() }
    }

    /** Everything a parent can read of an application, with the dates as they are shown. */
    private fun LeaveApplication.searchText(): String {
        val data = leaves[id]
        val dates = listOf(from, to, data?.applied_on.orEmpty()).map(Constant::convertDateTimeFormat)
        return (dates + listOf(name, type, reason, days, searchOnly, data?.from_session, data?.to_session))
            .filterNotNull().joinToString(" ")
    }

    private fun openMenu(button: View, leave: LeaveApplication) {
        val data = leaves[leave.id] ?: return
        PopupMenu(ContextThemeWrapper(this, R.style.SC_Menu), button).apply {
            if (leave.tab == LeaveTab.WAITING) {
                add(R.string.sc_lv_edit_request, R.drawable.ic_sc_pencil_simple) { edit(data) }
                add(R.string.sc_lv_cancel_request, R.drawable.ic_sc_trash, R.color.sc_danger) { askToCancel(leave.id) }
            } else {
                add(R.string.outpass, R.drawable.ic_sc_ticket_duo) { openOutPass(data) }
            }
            setForceShowIcon(true)
            show()
        }
    }

    private fun PopupMenu.add(
        @StringRes name: Int, @DrawableRes icon: Int, colour: Int = R.color.sc_primary_strong, onPick: () -> Unit
    ) {
        val picture = ContextCompat.getDrawable(this@LeaveRequest, icon)?.mutate()
        picture?.setTint(ContextCompat.getColor(this@LeaveRequest, colour))
        menu.add(name).setIcon(picture).setOnMenuItemClickListener {
            onPick()
            true
        }
    }

    private fun edit(data: LeaveData) = startActivity(
        Intent(this, NewLeaveRequest::class.java)
            .putExtra(Constant.isReason, data.reason)
            .putExtra(Constant.isIdValue, data.id)
            .putExtra(Constant.isLeaveTo, data.leave_to)
            .putExtra(Constant.isLeaveFrom, data.leave_from)
            .putExtra(Constant.isFromSession, data.from_session)
            .putExtra(Constant.isToSession, data.to_session)
            .putExtra(Constant.isLeaveType, data.leave_type)
            .putExtra(Constant.isLeaveTypeID, data.leave_type_id)
            .putExtra(Constant.isRequestEdit, true)
    )

    private fun openOutPass(data: LeaveData) {
        Constant.isLeaveData = data
        startActivity(Intent(this, OutPass::class.java))
    }

    private fun askToCancel(leaveId: String) = HomeworkPopups.show(this) { popup, dialog ->
        EventPopups.showSign(popup, R.drawable.ic_sc_trash, R.color.sc_danger)
        popup.lblPopupTitle.setText(R.string.sc_lv_cancel_request)
        popup.lblPopupText.setText(R.string.are_you_sure_you_want_to_cancel_leave_request)
        popup.btnPopupCancel.setText(R.string.no)
        popup.btnPopupCancel.setOnClickListener { dialog.dismiss() }
        popup.btnPopupYes.setOnClickListener {
            dialog.dismiss()
            cancelledLeaveId = leaveId
            Constant.showLoading(this)
            appViewModel?.isleaverequestdelete(accessToken, LeaveRequestDelete(id = leaveId), this)
        }
    }

    private fun onCancelAnswered(answer: LeaveRequestDeleteResponse?) {
        Constant.hideLoading(this)
        if (answer?.status != true) {
            EventPopups.failed(this, answer?.message) {}
            return
        }
        months = months.map { month -> LeaveMonth(month.name, month.applications.filterNot { it.id == cancelledLeaveId }) }
            .filter { it.applications.isNotEmpty() }
        showTools(months.isNotEmpty())
        showLeaves()
        HomeworkPopups.success(this, answer.message.orEmpty(), { EventPopups.showSign(it, R.drawable.ic_sc_trash) }) {}
    }

    /** Moves to the application of the notification and marks it for a moment. */
    private fun pointOutNotified() {
        val position = leaveAdapter.currentList.indexOfFirst {
            it is LeaveRow.Application && it.leave.id == notifiedLeaveId
        }
        notifiedLeaveId = null
        if (position == -1) return
        binding.rcyLeaves.scrollToPosition(position)
        binding.rcyLeaves.post {
            val row = binding.rcyLeaves.findViewHolderForAdapterPosition(position)?.itemView ?: return@post
            row.setBackgroundResource(R.color.light_yellow_5)
            row.postDelayed({ row.background = null }, Constant.TIME_OUT)
        }
    }

    override fun onBackPressed() {
        super.onBackPressed()
        val intent = Intent(this, Attendance::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        finish()
    }

    private companion object {
        val WHITESPACE = Regex("\\s+")
    }
}
