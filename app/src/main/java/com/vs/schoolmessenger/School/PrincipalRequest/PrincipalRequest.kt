package com.vs.schoolmessenger.School.PrincipalRequest

import android.app.Activity
import android.content.Intent
import android.view.View
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.PrincipalRequest.Adapter.PrincipalRequestListAdapter
import com.vs.schoolmessenger.School.PrincipalRequest.Adapter.PrincipalRequestTypeChipAdapter
import com.vs.schoolmessenger.School.PrincipalRequest.Listener.PrincipalRequestClickListener
import com.vs.schoolmessenger.School.PrincipalRequest.Listener.PrincipalRequestFilterListener
import com.vs.schoolmessenger.School.PrincipalRequest.Model.RequestList.PrincipalRequestItem
import com.vs.schoolmessenger.School.PrincipalRequest.Model.RequestList.PrincipalRequestMonth
import com.vs.schoolmessenger.School.PrincipalRequest.Model.RequestList.PrincipalRequestSummary
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestActions
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestFormat
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestKeys
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestMonthPicker
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestStyle
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestToast
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.PrincipalRequestBinding
import java.util.Calendar

/**
 * Principal Request: Pending / All requests of a month (or all months of a year).
 *
 * One call of admin/api/principal-request-list per month / year change, with
 * request_type = ALL and status = ALL. The Pending / All tabs and the type chips filter that
 * response on the screen (is_pending, request_type), so switching them makes no call and the
 * counts (from "summary") always match the list.
 */
class PrincipalRequest : BaseActivity<PrincipalRequestBinding>(),
    PrincipalRequestClickListener, PrincipalRequestFilterListener {

    override fun getViewBinding(): PrincipalRequestBinding = PrincipalRequestBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var isStaffDetails: StaffDetails? = null
    private var isAccessToken: String? = null

    private lateinit var listAdapter: PrincipalRequestListAdapter
    private lateinit var chipAdapter: PrincipalRequestTypeChipAdapter
    private lateinit var monthPicker: PrincipalRequestMonthPicker
    private lateinit var actions: PrincipalRequestActions
    private lateinit var detailLauncher: ActivityResultLauncher<Intent>

    // Loaded response
    private var months: List<PrincipalRequestMonth> = emptyList()
    private var summary: PrincipalRequestSummary? = null
    private var isLoaded = false

    // Screen state. Month / year start at today's month (device date); monthId 0 = all months.
    private var showPendingOnly = true
    private var selectedType = PrincipalRequestKeys.TYPE_ALL
    private var selectedYear = Calendar.getInstance().get(Calendar.YEAR)
    private var selectedMonth = Calendar.getInstance().get(Calendar.MONTH) + 1

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()

        isStaffDetails = SharedPreference.getStaffDetails(this)
        isAccessToken = isStaffDetails?.access_token

        // Toolbar (same as StudentReport): title = selected dashboard menu name, subtitle = school name
        binding.toolbarLayout.lblParentToolBar.visibility = View.VISIBLE
        binding.toolbarLayout.lblParentToolBar.text =
            Constant.isSelectedMenuName.ifBlank { getString(R.string.pr_requests) }
        binding.toolbarLayout.lblSchoolName.visibility = View.VISIBLE
        binding.toolbarLayout.lblSchoolName.text = isStaffDetails?.school_name.orEmpty()
        binding.toolbarLayout.viewHeaderOverlapSpace.visibility = View.VISIBLE
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressed() }

        listAdapter = PrincipalRequestListAdapter(this, this)
        binding.rcyRequests.layoutManager = LinearLayoutManager(this)
        binding.rcyRequests.adapter = listAdapter

        chipAdapter = PrincipalRequestTypeChipAdapter(this, this)
        binding.rcyTypeChips.layoutManager = LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rcyTypeChips.adapter = chipAdapter

        binding.btnTabPending.setOnClickListener { selectTab(pendingOnly = true) }
        binding.btnTabAll.setOnClickListener { selectTab(pendingOnly = false) }

        monthPicker = PrincipalRequestMonthPicker(
            this,
            binding.viewPickerDim,
            onOpenChanged = { open -> renderMonthButton(open) },
            onPicked = { year, monthId ->
                if (year != selectedYear || monthId != selectedMonth) {
                    selectedYear = year
                    selectedMonth = monthId
                    renderMonthButton(false)
                    loadRequests()
                }
            }
        )
        binding.btnMonth.setOnClickListener { monthPicker.show(binding.btnMonth, selectedYear, selectedMonth) }
        binding.viewPickerDim.setOnClickListener { monthPicker.dismiss() }

        // Detail / Action taken screens return RESULT_OK + the API message after a change
        detailLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (result.resultCode == Activity.RESULT_OK) {
                PrincipalRequestToast.show(this, result.data?.getStringExtra(PrincipalRequestKeys.EXTRA_RESULT_MESSAGE))
                loadRequests()
            }
        }

        actions = PrincipalRequestActions(
            this, appViewModel!!, isAccessToken.orEmpty(),
            onSuccess = { message ->
                PrincipalRequestToast.show(this, message)
                loadRequests()
            },
            onOpenActionTaken = { item -> openScreen(PrincipalRequestActionTaken::class.java, item) }
        )

        appViewModel!!.principalRequestList?.observe(this) { response ->
            Constant.hideLoading(this)
            isLoaded = true
            if (response != null && response.status) {
                val data = response.data?.firstOrNull()
                summary = data?.summary
                months = data?.list.orEmpty()
                emptyMessage = null
            } else {
                summary = null
                months = emptyList()
                // status false: show the API message in the empty state
                emptyMessage = response?.message
            }
            render()
        }

        renderMonthButton(false)
        render()
        loadRequests()
    }

    private var emptyMessage: String? = null

    private fun loadRequests() {
        val token = isAccessToken ?: return
        Constant.showLoading(this)
        // month_id / year_id from the month picker (start: today's month); type + status: ALL,
        // filtered on the screen (see class comment)
        appViewModel!!.getPrincipalRequestList(
            token,
            PrincipalRequestKeys.TYPE_ALL,
            PrincipalRequestKeys.STATUS_ALL,
            selectedMonth,
            selectedYear,
            this
        )
    }

    private fun selectTab(pendingOnly: Boolean) {
        if (showPendingOnly == pendingOnly) return
        showPendingOnly = pendingOnly
        render()
        binding.rcyRequests.scrollToPosition(0)
    }

    override fun onTypeSelected(typeKey: String) {
        if (selectedType == typeKey) return
        selectedType = typeKey
        render()
        binding.rcyRequests.scrollToPosition(0)
    }

    // ---------------- render ----------------

    private fun render() {
        renderTabs()
        renderChips()
        renderList()
    }

    private fun localCount(type: String?, pendingOnly: Boolean): Int =
        months.flatMap { it.details.orEmpty() }
            .count { (type == null || it.request_type == type) && (!pendingOnly || it.is_pending == true) }

    // Counts from "summary" (API); worked out from the list only if summary is not sent
    private fun tabCount(pendingOnly: Boolean): Int {
        val s = summary
        val fromApi = if (pendingOnly) s?.pending else s?.total
        return fromApi ?: localCount(null, pendingOnly)
    }

    private fun typeCount(type: String, pendingOnly: Boolean): Int {
        if (type == PrincipalRequestKeys.TYPE_ALL) return tabCount(pendingOnly)
        val byType = summary?.by_type?.get(type)
        val fromApi = if (pendingOnly) byType?.pending else byType?.total
        return fromApi ?: localCount(type, pendingOnly)
    }

    private fun renderTabs() {
        bindTab(binding.btnTabPending, binding.lblTabPending, binding.lblTabPendingCount, showPendingOnly, tabCount(true))
        bindTab(binding.btnTabAll, binding.lblTabAll, binding.lblTabAllCount, !showPendingOnly, tabCount(false))
    }

    private fun bindTab(tab: View, label: android.widget.TextView, count: android.widget.TextView, on: Boolean, value: Int) {
        tab.background = PrincipalRequestStyle.rounded(this, if (on) R.color.pr_primary else R.color.white, 12f)
        PrincipalRequestStyle.textColor(label, if (on) R.color.white else R.color.pr_text_muted)
        count.text = if (isLoaded) value.toString() else "–"
        count.background = PrincipalRequestStyle.rounded(this, if (on) R.color.white else R.color.pr_badge_off, 11f)
        PrincipalRequestStyle.textColor(count, if (on) R.color.pr_primary_dark else R.color.pr_text_sub)
        tab.isSelected = on
    }

    private fun renderChips() {
        val chips = mutableListOf(
            PrincipalRequestTypeChipAdapter.Chip(
                PrincipalRequestKeys.TYPE_ALL, getString(R.string.pr_all_types),
                typeCount(PrincipalRequestKeys.TYPE_ALL, showPendingOnly), null
            )
        )
        PrincipalRequestStyle.TYPES.forEach { type ->
            chips.add(
                PrincipalRequestTypeChipAdapter.Chip(
                    type.key, getString(type.label), typeCount(type.key, showPendingOnly), type.ink
                )
            )
        }
        chipAdapter.submit(chips, selectedType)
    }

    private fun renderList() {
        val allMonths = selectedMonth == PrincipalRequestKeys.MONTH_ALL
        val rows = mutableListOf<PrincipalRequestListAdapter.Row>()
        months.forEach { month ->
            val items = month.details.orEmpty().filter { item ->
                (!showPendingOnly || item.is_pending == true) &&
                        (selectedType == PrincipalRequestKeys.TYPE_ALL || item.request_type == selectedType)
            }
            if (items.isEmpty()) return@forEach
            // Month headers only for "All months" (one month = no header, as in the design)
            if (allMonths) rows.add(PrincipalRequestListAdapter.Row.MonthHeader(month.month.orEmpty(), items.size))
            items.forEach { rows.add(PrincipalRequestListAdapter.Row.Request(it)) }
        }
        listAdapter.submit(rows)

        val empty = isLoaded && rows.isEmpty()
        binding.rcyRequests.visibility = if (empty) View.GONE else View.VISIBLE
        binding.lytEmpty.visibility = if (empty) View.VISIBLE else View.GONE
        if (empty) renderEmpty()
    }

    private fun renderEmpty() {
        val scope = PrincipalRequestFormat.selectionScope(selectedYear, selectedMonth)
        val typeName = PrincipalRequestStyle.TYPES.firstOrNull { it.key == selectedType }
            ?.let { getString(it.label).lowercase() }

        binding.lytEmptyCheck.visibility = if (showPendingOnly) View.VISIBLE else View.GONE
        binding.lblEmptyTitle.setText(if (showPendingOnly) R.string.pr_empty_caught_up else R.string.pr_empty_no_requests)
        binding.lblEmptyBody.text = when {
            !emptyMessage.isNullOrBlank() -> emptyMessage
            showPendingOnly && typeName != null -> getString(R.string.pr_empty_pending_type, typeName, scope)
            showPendingOnly -> getString(R.string.pr_empty_pending_any, scope)
            typeName != null -> getString(R.string.pr_empty_all_type, typeName, scope)
            else -> getString(R.string.pr_empty_all_any, scope)
        }

        // CTA: Pending -> "View all requests"; All (an earlier single month) -> "Go to <this month>"
        val now = Calendar.getInstance()
        val nowYear = now.get(Calendar.YEAR)
        val nowMonth = now.get(Calendar.MONTH) + 1
        val isThisMonth = selectedYear == nowYear && selectedMonth == nowMonth
        when {
            showPendingOnly -> {
                binding.btnEmptyCta.visibility = View.VISIBLE
                binding.btnEmptyCta.setText(R.string.pr_view_all_requests)
                binding.btnEmptyCta.setOnClickListener { selectTab(pendingOnly = false) }
            }

            selectedMonth != PrincipalRequestKeys.MONTH_ALL && !isThisMonth -> {
                binding.btnEmptyCta.visibility = View.VISIBLE
                binding.btnEmptyCta.text =
                    getString(R.string.pr_go_to, PrincipalRequestFormat.monthYear(nowYear, nowMonth))
                binding.btnEmptyCta.setOnClickListener {
                    selectedYear = nowYear
                    selectedMonth = nowMonth
                    renderMonthButton(false)
                    loadRequests()
                }
            }

            else -> binding.btnEmptyCta.visibility = View.GONE
        }
    }

    private fun renderMonthButton(open: Boolean) {
        val label = PrincipalRequestFormat.selectionLabel(this, selectedYear, selectedMonth)
        binding.lblMonth.text = label
        binding.btnMonth.contentDescription = getString(R.string.pr_choose_month) + ": " + label
        binding.btnMonth.setBackgroundResource(
            if (open) R.drawable.bg_pr_month_button_open else R.drawable.bg_pr_month_button
        )
        binding.imgMonthChevron.rotation = if (open) 180f else 0f
    }

    // ---------------- clicks ----------------

    override fun onRequestClick(item: PrincipalRequestItem) {
        openScreen(PrincipalRequestDetail::class.java, item)
    }

    override fun onRequestAction(item: PrincipalRequestItem, action: String) {
        actions.start(item, action)
    }

    private fun openScreen(screen: Class<*>, item: PrincipalRequestItem) {
        val intent = Intent(this, screen)
        intent.putExtra(PrincipalRequestKeys.EXTRA_REQUEST_JSON, Gson().toJson(item))
        detailLauncher.launch(intent)
    }

    override fun onBackPressed() {
        if (::monthPicker.isInitialized && monthPicker.isShowing) {
            monthPicker.dismiss()
            return
        }
        super.onBackPressed()
    }

    override fun onDestroy() {
        if (::monthPicker.isInitialized) monthPicker.dismiss()
        if (::actions.isInitialized) actions.release()
        super.onDestroy()
    }
}
