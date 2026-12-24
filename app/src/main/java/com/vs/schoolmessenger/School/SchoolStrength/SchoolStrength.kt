package com.vs.schoolmessenger.School.SchoolStrength

import androidx.core.content.res.ResourcesCompat
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.SchoolStrength.Model.SchoolStrengthResponse
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.LatestRequest
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.databinding.SchoolStrengthBinding

/** Number of staffs and students of one academic year, down to the sections of each standard. */
class SchoolStrength : BaseActivity<SchoolStrengthBinding>() {

    private lateinit var report: SchoolStrengthReport
    private var appViewModel: App? = null
    private var accessToken = ""
    private var academicYear: AcademicYear? = null
    private val latestRequest = LatestRequest<Int> { appViewModel?.isGetSchoolStrengthReport(accessToken, it, this) }

    override fun getViewBinding(): SchoolStrengthBinding = SchoolStrengthBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        report = SchoolStrengthReport(binding, StrengthStyle(this))

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressed() }
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = staff?.school_name.orEmpty()
        binding.toolbarLayout.lblSchoolName.typeface = ResourcesCompat.getFont(this, R.font.app_font_semibold)

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel?.init()
        appViewModel?.isGetSchoolStrengthReport?.observe(this) { onReportLoaded(it) }

        binding.rcyStandards.itemAnimator = null
        binding.lnrAcademicYear.setOnClickListener { pickAcademicYear() }
        binding.lblTryAgain.setOnClickListener { loadReport() }

        // From get-academic-year-list, current year first
        academicYear = Constant.isAcademicYearList?.firstOrNull()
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

    private fun loadReport() {
        val year = academicYear
        binding.flxAcademicYear.isVisible = year != null
        binding.lnrReport.isVisible = false
        binding.lnrEmpty.isVisible = false
        if (year == null) {
            showEmpty(getString(R.string.no_data_found), canRetry = false)
            return
        }
        binding.lblAcademicYear.text = year.year
        binding.lnrAcademicYear.contentDescription = getString(R.string.sc_atm_academic_year_cd, year.year)
        Constant.showLoading(this)
        latestRequest.ask(year.id)
    }

    private fun onReportLoaded(response: SchoolStrengthResponse?) {
        if (response?.status == true) addRewardPoints()
        if (!latestRequest.isAnswered()) return
        Constant.hideLoading(this)
        val data = if (response?.status == true) response.data.orEmpty() else emptyList()
        when {
            response == null -> showEmpty(getString(R.string.Something_went_wrong_Please_try_again), canRetry = true)
            data.isNotEmpty() -> {
                binding.lnrReport.isVisible = true
                report.show(data.first(), data.flatMap { it.standards.orEmpty() })
            }
            response.status || response.message.isNullOrBlank() ->
                showEmpty(getString(R.string.no_data_found), canRetry = false)
            else -> showEmpty(response.message, canRetry = false)
        }
    }

    private fun showEmpty(message: String, canRetry: Boolean) {
        binding.lblEmpty.text = message
        binding.lblTryAgain.isVisible = canRetry
        binding.lnrEmpty.isVisible = true
    }

    private fun addRewardPoints() {
        val points = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@SchoolStrength))
            addProperty(APIKeyNames.activity, Constant.add_points_school_strength)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_staff)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints("", points, this)
    }
}
