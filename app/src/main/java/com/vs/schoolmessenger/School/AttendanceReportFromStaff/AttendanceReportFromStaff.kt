package com.vs.schoolmessenger.School.AttendanceReportFromStaff

import android.view.View
import android.view.ViewGroup
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.ConcatAdapter
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.MarkYourAttendance.DataClass.PunchHistoryResponse
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.LatestRequest
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.databinding.AttendancereportFromStaffBinding
import com.vs.schoolmessenger.databinding.StaffAttendanceEmptyBinding
import com.vs.schoolmessenger.databinding.StaffAttendanceFiltersBinding

/** Staff attendance report: dates and staff on top, then every day with its staff. */
class AttendanceReportFromStaff : BaseActivity<AttendancereportFromStaffBinding>() {

    private lateinit var filters: AttendanceFilters
    private lateinit var empty: StaffAttendanceEmptyBinding
    private lateinit var reportAdapter: AttendanceReportFromStaffAdapter
    private var appViewModel: App? = null
    private var accessToken = ""
    private var schoolName = ""
    private var punchOwner: AttendanceDetailDataClass? = null
    private val latestRequest = LatestRequest<AttendanceRequest> { request ->
        appViewModel?.getGioMetricAttendanceReport(
            accessToken, request.fromDate, request.toDate, request.staffId == null,
            (request.staffId ?: EVERYONE).toString(), this
        )
    }

    override fun getViewBinding() = AttendancereportFromStaffBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        schoolName = staff?.school_name.orEmpty()
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressed() }
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = schoolName
        binding.toolbarLayout.lblSchoolName.typeface = ResourcesCompat.getFont(this, R.font.app_font_semibold)

        val filtersView = StaffAttendanceFiltersBinding.inflate(layoutInflater, binding.rcyReport, false)
        filters = AttendanceFilters(filtersView, ::loadReport)
        empty = StaffAttendanceEmptyBinding.inflate(layoutInflater, binding.rcyReport, false)
        empty.lblTryAgain.setOnClickListener { loadReport(filters.request) }
        reportAdapter = AttendanceReportFromStaffAdapter(this, ::loadPunches)
        binding.rcyReport.itemAnimator = null
        // one list for the whole page: a report of many days has hundreds of rows
        binding.rcyReport.adapter = ConcatAdapter(ViewAdapter(filtersView.root), reportAdapter, ViewAdapter(empty.root))

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel?.init()
        appViewModel?.isGioStaffWiseAttendanceReportList?.observe(this) { onReportLoaded(it) }
        appViewModel?.isGetStaffList?.observe(this) { filters.staffList = it?.data.orEmpty() }
        appViewModel?.isPunchHistory?.observe(this) { onPunchesLoaded(it) }
        appViewModel?.isGetStaffList(accessToken, this)
        loadReport(filters.request)
    }

    private fun loadReport(request: AttendanceRequest) {
        reportAdapter.show(emptyList())
        empty.lnrEmpty.isVisible = false
        Constant.showLoading(this)
        latestRequest.ask(request)
    }

    private fun onReportLoaded(response: AttendanceReportFromStaffDataClass?) {
        if (!latestRequest.isAnswered()) return
        Constant.hideLoading(this)
        val rows = if (response?.status == true)
            AttendanceRow.of(response.data.orEmpty(), isAllStaff = filters.request.staffId == null) else emptyList()
        when {
            response == null -> showEmpty(getString(R.string.Something_went_wrong_Please_try_again), canRetry = true)
            rows.isNotEmpty() -> reportAdapter.show(rows)
            response.status || response.message.isNullOrBlank() -> showEmpty(getString(R.string.no_data_found), canRetry = false)
            else -> showEmpty(response.message, canRetry = false)
        }
    }

    private fun showEmpty(message: String, canRetry: Boolean) {
        empty.lblEmpty.text = message
        empty.lblEmptyHelp.isVisible = !canRetry
        empty.lblEmptyHelp.setText(if (filters.isOneDay) R.string.sc_sar_help_one_day else R.string.sc_sar_help_range)
        empty.lblTryAgain.isVisible = canRetry
        empty.lnrEmpty.isVisible = true
        empty.scanner.scan()
    }

    private fun loadPunches(detail: AttendanceDetailDataClass) {
        punchOwner = detail
        Constant.showLoading(this)
        appViewModel?.getPunchHistory(accessToken, detail.date.orEmpty(), detail.staff_id.orEmpty(), this)
    }

    private fun onPunchesLoaded(response: PunchHistoryResponse?) {
        val detail = punchOwner ?: return
        punchOwner = null
        Constant.hideLoading(this)
        val punches = response?.takeIf { it.status }?.data.orEmpty().flatMap { it.timings }
        val owner = PunchOwner(
            schoolName, detail.name.orEmpty(), detail.title, Constant.convertDateTimeFormat(detail.date.orEmpty())
        )
        val message = when {
            response == null -> getString(R.string.Something_went_wrong_Please_try_again)
            response.message.isNullOrBlank() || response.status -> getString(R.string.Punch_History_found)
            else -> response.message
        }
        PunchHistorySheet.show(this, owner, punches, message)
    }

    /** Puts one ready view into the list. */
    private class ViewAdapter(private val view: View) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount() = 1
        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            (view.parent as? ViewGroup)?.removeView(view)
            return object : RecyclerView.ViewHolder(view) {}
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) = Unit
    }

    private companion object {
        /** staff_id the API expects together with is_all=true. */
        const val EVERYONE = 0
    }
}
