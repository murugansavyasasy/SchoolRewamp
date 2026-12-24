package com.vs.schoolmessenger.School.FeePendingReport

import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.doOnPreDraw
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.FeePendingReport.FeePendingReportModel.FeeData
import com.vs.schoolmessenger.School.FeePendingReport.FeePendingReportModel.FeePendingReportResponse
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.LatestRequest
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.databinding.FeePendingReportBinding

/** Pending fees of one academic year, grouped by fee category or by class. */
class FeePendingReport : BaseActivity<FeePendingReportBinding>() {

    private data class ReportRequest(val academicYearId: Int, val isClassWise: Boolean)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var countryId = ""

    private var academicYear: AcademicYear? = null
    private var isClassWise = false
    private val latestRequest = LatestRequest<ReportRequest> { requestReport(it) }

    override fun getViewBinding(): FeePendingReportBinding = FeePendingReportBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        countryId = SharedPreference.getCountryId(this).toString()
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressed() }
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = staff?.school_name.orEmpty()
        binding.toolbarLayout.lblSchoolName.typeface = ResourcesCompat.getFont(this, R.font.app_font_semibold)

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel?.init()
        appViewModel?.isDetailedPendingReport?.observe(this) { onReportLoaded(it) }
        appViewModel?.isDetailedWisePendingReport?.observe(this) { onReportLoaded(it) }

        binding.lblCategoryWise.setOnClickListener { showGroups(classWise = false) }
        binding.lblClassWise.setOnClickListener { showGroups(classWise = true) }
        binding.lnrTabs.doOnPreDraw { stackTabsWhenNarrow() }
        binding.lnrAcademicYear.setOnClickListener { pickAcademicYear() }
        binding.lblTryAgain.setOnClickListener { loadReport() }

        // From get-academic-year-list, current year first
        academicYear = Constant.isAcademicYearList?.firstOrNull()
        loadReport()
    }

    // ---- Filter ----

    private fun showGroups(classWise: Boolean) {
        if (isClassWise == classWise) return
        isClassWise = classWise
        loadReport()
    }

    private fun pickAcademicYear() {
        val years = Constant.isAcademicYearList.orEmpty()
        val chosen = years.indexOfFirst { it.id == academicYear?.id }
        ScDropdown.show(binding.lnrAcademicYear, years.map { it.year }, chosen) { position ->
            if (position == chosen) return@show
            academicYear = years[position]
            loadReport()
        }
    }

    private fun showFilter() {
        styleTab(binding.lblCategoryWise, isSelected = !isClassWise)
        styleTab(binding.lblClassWise, isSelected = isClassWise)
        val year = academicYear?.year.orEmpty()
        binding.lnrAcademicYear.isVisible = year.isNotEmpty()
        binding.lblAcademicYear.text = year
        binding.lnrAcademicYear.contentDescription = getString(R.string.sc_atm_academic_year_cd, year)
    }

    private fun styleTab(tab: TextView, isSelected: Boolean) {
        tab.isSelected = isSelected
        tab.typeface = ResourcesCompat.getFont(this, if (isSelected) R.font.app_font_bold else R.font.app_font_semibold)
        tab.setTextColor(ContextCompat.getColor(this, if (isSelected) R.color.sc_ink else R.color.sc_ink_secondary))
    }

    /** Small phone or large font: the tabs go below each other when a word does not fit in its half. */
    private fun stackTabsWhenNarrow() {
        val tabs = listOf(binding.lblCategoryWise, binding.lblClassWise)
        val isNarrow = tabs.any { tab ->
            val room = tab.width - tab.compoundPaddingStart - tab.compoundPaddingEnd
            tab.text.split(" ").any { word -> tab.paint.measureText(word) > room }
        }
        if (!isNarrow) return
        binding.lnrTabs.orientation = LinearLayout.VERTICAL
        tabs.forEach { tab ->
            tab.updateLayoutParams<LinearLayout.LayoutParams> {
                width = LinearLayout.LayoutParams.MATCH_PARENT
                height = LinearLayout.LayoutParams.WRAP_CONTENT
                weight = 0f
                marginStart = 0
            }
        }
    }

    // ---- Report ----

    private fun loadReport() {
        showFilter()
        binding.lnrReport.isVisible = false
        binding.lnrEmpty.isVisible = false
        val year = academicYear
        if (year == null) {
            showEmpty(getString(R.string.no_data_found), canRetry = false)
            return
        }
        Constant.showLoading(this)
        latestRequest.ask(ReportRequest(year.id, isClassWise))
    }

    private fun requestReport(request: ReportRequest) {
        if (request.isClassWise) {
            appViewModel?.isDetailedWisePendingReport(accessToken, request.academicYearId, countryId, this)
        } else {
            appViewModel?.isDetailedPendingReport(accessToken, request.academicYearId, countryId, this)
        }
    }

    private fun onReportLoaded(response: FeePendingReportResponse?) {
        if (!latestRequest.isAnswered()) return
        Constant.hideLoading(this)
        val report = if (response?.status == true) response.data.orEmpty() else emptyList()
        when {
            response == null ->
                showEmpty(getString(R.string.Something_went_wrong_Please_try_again), canRetry = true)
            report.any { !it.pending_details.isNullOrEmpty() } -> showReport(report)
            response.status || response.message.isNullOrBlank() ->
                showEmpty(getString(R.string.no_fee_pending_data_available), canRetry = false)
            else -> showEmpty(response.message, canRetry = false)
        }
    }

    private fun showReport(report: List<FeeData>) {
        val total = report.first().total_pending.orEmpty()
        binding.lnrTotal.isVisible = total.isNotBlank()
        binding.lblTotalPending.text = total
        binding.rcyGroups.adapter = FeePendingReportAdapter(report.flatMap { it.pending_details.orEmpty() }, isClassWise)
        binding.lnrReport.isVisible = true
    }

    private fun showEmpty(message: String, canRetry: Boolean) {
        binding.imgEmpty.setImageResource(
            if (isClassWise) R.drawable.art_fee_pending_class else R.drawable.art_fee_pending_category
        )
        binding.lblEmpty.text = message
        binding.lblTryAgain.isVisible = canRetry
        binding.lnrEmpty.isVisible = true
    }
}
