package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Reports

import android.view.View
import android.widget.LinearLayout
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewEmptyState
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Attendance.OneViewLeaveRequestAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Attendance.OneViewTermAttendanceAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Attendance.OneViewTermChipAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Attendance.OneViewAttendancePercentageData
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Attendance.OneViewLeaveRequestsData
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Attendance.OneViewLeaveStatus
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewOptionalParams
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.StudentOneViewAttendanceBinding
import java.math.BigDecimal

/**
 * Student One View → Attendance. Two APIs (reporting URL, access token, required params only):
 *  - attendance-percentage → term chips ("All terms" + each term in its terms list),
 *                            hero card (overall or picked term) + "By term" card
 *  - leave-requests        → stats + leave cards
 * Picking a chip filters the attendance-percentage response by term name on the device.
 */
class StudentOneViewAttendance : BaseActivity<StudentOneViewAttendanceBinding>() {

    companion object {
        const val EXTRA_STUDENT_ID = "student_id"
        const val EXTRA_ACADEMIC_YEAR_ID = "academic_year_id"
        const val EXTRA_SUBTITLE = "student_subtitle"   // "Name · Class – Section"
    }

    override fun getViewBinding(): StudentOneViewAttendanceBinding {
        return StudentOneViewAttendanceBinding.inflate(layoutInflater)
    }

    private var appViewModel: App? = null
    private var isAccessToken: String = ""
    private var studentId = -1
    private var academicYearId = -1
    private var optionalParams = OneViewOptionalParams.NONE   // from One View (profile / StudentReport)

    private var pendingCalls = 0
    private var firstErrorMessage: String? = null

    private var percentageData: OneViewAttendancePercentageData? = null
    private var leaveData: OneViewLeaveRequestsData? = null
    private var selectedTerm: String? = null       // null = All terms

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )
        applyScLightHeader(binding.statusBarBackground)

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()

        isAccessToken = SharedPreference.getStaffDetails(this)?.access_token.orEmpty()
        studentId = intent.getIntExtra(EXTRA_STUDENT_ID, -1)
        academicYearId = intent.getIntExtra(EXTRA_ACADEMIC_YEAR_ID, -1)
        optionalParams = OneViewOptionalParams.fromIntent(intent)   // is_older_details / fee_category_id

        // Toolbar: "Attendance" + "Name · Class – Section"
        binding.toolbarLayout.lblParentToolBar.text = getString(R.string.one_view_attendance)
        val subtitle = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
        binding.toolbarLayout.lblSchoolName.text = subtitle
        binding.toolbarLayout.lblSchoolName.visibility =
            if (subtitle.isBlank()) View.GONE else View.VISIBLE
        binding.toolbarLayout.imgBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.rcyTermChips.layoutManager =
            LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false)
        binding.rcyTerms.layoutManager = LinearLayoutManager(this)
        binding.rcyLeaveRequests.layoutManager = LinearLayoutManager(this)

        observeResponses()

        if (studentId == -1 || academicYearId == -1) {
            showError(getString(R.string.something_went_wrong_please_try_again_later))
            return
        }
        loadAttendance()
    }

    private fun loadAttendance() {
        pendingCalls = 2
        firstErrorMessage = null
        Constant.showLoading(this)
        appViewModel!!.getOneViewAttendancePercentage(isAccessToken, studentId, academicYearId, optionalParams.isOlderDetails, this)
        appViewModel!!.getOneViewLeaveRequests(isAccessToken, studentId, academicYearId, optionalParams.isOlderDetails, this)
    }

    private fun observeResponses() {
        appViewModel!!.oneViewAttendancePercentage?.observe(this) { response ->
            val data = response?.takeIf { it.status }?.data?.firstOrNull()
            if (data == null) rememberError(response?.message)
            percentageData = data
            onCallFinished()
        }

        appViewModel!!.oneViewLeaveRequests?.observe(this) { response ->
            val data = response?.takeIf { it.status }?.data?.firstOrNull()
            if (data == null) rememberError(response?.message)
            leaveData = data
            onCallFinished()
        }
    }

    private fun rememberError(message: String?) {
        if (firstErrorMessage == null) {
            firstErrorMessage = message?.takeIf { it.isNotBlank() }
                ?: getString(R.string.something_went_wrong_please_try_again_later)
        }
    }

    // Render once both answered, so the screen appears in one go.
    private fun onCallFinished() {
        pendingCalls--
        if (pendingCalls > 0) return
        Constant.hideLoading(this)

        if (percentageData == null && leaveData == null) {
            showError(firstErrorMessage ?: getString(R.string.no_data_found))
            return
        }
        binding.lytNoData.visibility = View.GONE
        binding.svContent.visibility = View.VISIBLE
        bindTermChips()
        bindHero()
        bindByTerm()
        bindLeaveRequests()
    }

    // ---------------------------------------------------------------- attendance

    // Chips come from attendance-percentage → terms[].name (the same names the hero matches on).
    private fun bindTermChips() {
        val termNames = percentageData?.terms.orEmpty()
            .mapNotNull { it.name?.trim()?.takeIf { name -> name.isNotEmpty() } }
            .distinct()
        if (termNames.isEmpty()) {
            binding.rcyTermChips.visibility = View.GONE
            return
        }
        val chips = listOf<Pair<String?, String>>(null to getString(R.string.one_view_att_all_terms)) +
                termNames.map { it to it }
        binding.rcyTermChips.adapter = OneViewTermChipAdapter(chips) { termName ->
            selectedTerm = termName
            bindHero()
        }
        binding.rcyTermChips.visibility = View.VISIBLE
    }

    private fun bindHero() {
        val data = percentageData
        if (data == null) {
            binding.cardAttendanceHero.visibility = View.GONE
            OneViewEmptyState.show(binding.emptyAttendanceHero, R.drawable.ic_sr_exam,
                getString(R.string.one_view_attendance), getString(R.string.one_view_empty_attendance))
            return
        }
        OneViewEmptyState.hide(binding.emptyAttendanceHero)
        val termData = selectedTerm?.let { name -> data.terms.orEmpty().find { it.name == name } }
        val present = (termData?.present_percentage ?: data.overall?.present_percentage).orZero()
        val absent = (termData?.absent_percentage ?: data.overall?.absent_percentage).orZero()

        binding.lblHeroLabel.text = selectedTerm ?: getString(R.string.one_view_att_whole_year)
        binding.lblHeroPresent.text = getString(R.string.one_view_percent, present)
        binding.lblHeroAbsent.text = getString(R.string.one_view_percent, absent)
        val params = binding.viewHeroPresentBar.layoutParams as LinearLayout.LayoutParams
        params.weight = (present.toFloatOrNull() ?: 0f).coerceIn(0f, 100f)
        binding.viewHeroPresentBar.layoutParams = params
        binding.cardAttendanceHero.visibility = View.VISIBLE
    }

    private fun bindByTerm() {
        val terms = percentageData?.terms.orEmpty().filter { !it.name.isNullOrBlank() }
        binding.rcyTerms.adapter = OneViewTermAttendanceAdapter(terms)
        binding.cardByTerm.visibility = if (terms.isEmpty()) View.GONE else View.VISIBLE
    }

    // ---------------------------------------------------------------- leave requests

    private fun bindLeaveRequests() {
        val data = leaveData
        if (data == null) {
            binding.lytLeaveSection.visibility = View.GONE
            OneViewEmptyState.show(binding.emptyLeaveSection, R.drawable.ic_sr_attendance,
                getString(R.string.one_view_att_leave_requests), getString(R.string.one_view_att_no_leave))
            return
        }
        OneViewEmptyState.hide(binding.emptyLeaveSection)
        val leaves = data.leave_requests.orEmpty()
        val count = data.count?.trim()?.takeIf { it.isNotEmpty() } ?: leaves.size.toString()

        binding.lblLeaveCount.text =
            if (count == "1") getString(R.string.one_view_att_one_request)
            else getString(R.string.one_view_att_n_requests, count)
        binding.lblStatRequests.text = count
        binding.lblStatDays.text = formatDays(
            leaves.sumOf { it.no_of_days?.trim()?.toBigDecimalOrNull() ?: BigDecimal.ZERO }
        )
        binding.lblStatWaiting.text = leaves.count {
            OneViewLeaveStatus.fromStatusId(it.status_id) == OneViewLeaveStatus.WAITING
        }.toString()

        binding.rcyLeaveRequests.adapter = OneViewLeaveRequestAdapter(leaves)
        binding.rcyLeaveRequests.visibility = if (leaves.isEmpty()) View.GONE else View.VISIBLE
        OneViewEmptyState.toggle(binding.emptyLeave, leaves.isEmpty(), R.drawable.ic_sr_attendance,
            getString(R.string.one_view_att_leave_requests), getString(R.string.one_view_att_no_leave))
        binding.lytLeaveSection.visibility = View.VISIBLE
    }

    // Half days come as 0.5 → "2.5"; whole numbers without ".0".
    private fun formatDays(total: BigDecimal): String =
        if (total.signum() == 0) "0" else total.stripTrailingZeros().toPlainString()

    private fun showError(message: String) {
        binding.svContent.visibility = View.GONE
        binding.lytNoData.visibility = View.VISIBLE
        OneViewEmptyState.show(binding.emptyState, R.drawable.art_sr_attendance, message)
    }

    private fun String?.orZero(): String = if (this.isNullOrBlank()) "0" else this.trim()
}
