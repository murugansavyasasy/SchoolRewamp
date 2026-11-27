package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport

import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.bumptech.glide.Glide
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.OneViewSectionAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.OneViewSiblingAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Listener.OneViewSectionClickListener
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.OneViewAttendanceWellbeingData
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.OneViewCertificateExamData
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.OneViewFeeSummaryData
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.OneViewProfileData
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.OneViewSection
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.StudentOneViewReportBinding
import kotlin.math.roundToInt

/**
 * Student One View — overview screen opened from a student card in StudentReport.
 *
 * Flow: profile API first (it tells us is_older_details), then attendance/well-being,
 * certificate/exam and fee summaries in parallel. Changing the academic year reloads all four.
 */
class StudentOneViewReport : BaseActivity<StudentOneViewReportBinding>(), View.OnClickListener,
    OneViewSectionClickListener {

    companion object {
        const val EXTRA_STUDENT_ID = "student_id"
        const val EXTRA_ACADEMIC_YEAR_ID = "academic_year_id"
        const val EXTRA_STUDENT_NAME = "student_name"
        const val EXTRA_CLASS_SECTION = "student_class_section"

        // TODO confirm with backend: fee-summary needs student_type as digits/commas
        //  (the profile API only returns the name, e.g. "Old").
        private const val FEE_STUDENT_TYPE = "1,2"
    }

    override fun getViewBinding(): StudentOneViewReportBinding {
        return StudentOneViewReportBinding.inflate(layoutInflater)
    }

    private var appViewModel: App? = null
    private var isAccessToken: String = ""
    private var studentId = -1
    private var academicYearId = -1
    private var countryId = 0
    private var academicYearList: List<AcademicYear>? = null

    // Shared loader for the 4 calls; hidden when the last one returns.
    private var pendingCalls = 0

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimaryTheme1(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()

        isAccessToken = SharedPreference.getStaffDetails(this)?.access_token.orEmpty()
        countryId = SharedPreference.getCountryId(this)
        studentId = intent.getIntExtra(EXTRA_STUDENT_ID, -1)
        academicYearId = intent.getIntExtra(EXTRA_ACADEMIC_YEAR_ID, -1)

        // Show what we already know from the student list while the profile loads.
        bindHeaderNameAndClass(
            intent.getStringExtra(EXTRA_STUDENT_NAME).orEmpty(),
            intent.getStringExtra(EXTRA_CLASS_SECTION).orEmpty(),
            ""
        )

        binding.rcySections.layoutManager = GridLayoutManager(this, 4)
        binding.rcySections.adapter = OneViewSectionAdapter(OneViewSection.entries, this)
        binding.rcySiblings.layoutManager = LinearLayoutManager(this)

        binding.imgBack.setOnClickListener(this)
        binding.lytYearPill.setOnClickListener(this)
        binding.lblAttendanceDetails.setOnClickListener(this)
        binding.lblFeeDetails.setOnClickListener(this)
        binding.rowTransport.setOnClickListener(this)
        binding.rowHostel.setOnClickListener(this)
        binding.cardExam.setOnClickListener(this)
        binding.cardCertificates.setOnClickListener(this)
        binding.lblWellbeingDetails.setOnClickListener(this)
        binding.lblFamilyProfile.setOnClickListener(this)

        setupAcademicYearPill()
        observeResponses()

        if (studentId == -1 || academicYearId == -1) {
            showError(getString(R.string.something_went_wrong_please_try_again_later))
            return
        }
        loadOneView()
    }

    // ---------------------------------------------------------------- loading

    private fun loadOneView() {
        binding.lytNoData.visibility = View.GONE
        pendingCalls = 1
        Constant.showLoading(this)
        appViewModel!!.getOneViewProfile(isAccessToken, studentId, academicYearId, this)
    }

    private fun loadSummaries(profile: OneViewProfileData) {
        val older = profile.is_older_details
        val isOlderDetails =
            if (older.equals("Yes", true) || older == "1") "1" else null

        pendingCalls += 3
        appViewModel!!.getOneViewAttendanceWellbeing(
            isAccessToken, studentId, academicYearId, isOlderDetails, countryId, this
        )
        appViewModel!!.getOneViewCertificateExam(
            isAccessToken, studentId, academicYearId, isOlderDetails, countryId, this
        )
        appViewModel!!.getOneViewFeeSummary(
            isAccessToken, studentId, academicYearId, FEE_STUDENT_TYPE, countryId, this
        )
    }

    private fun onCallFinished() {
        pendingCalls--
        if (pendingCalls <= 0) {
            pendingCalls = 0
            Constant.hideLoading(this)
        }
    }

    private fun observeResponses() {
        appViewModel!!.oneViewProfile?.observe(this) { response ->
            onCallFinished()
            val profile = response?.data?.firstOrNull()
            when {
                response == null ->
                    showError(getString(R.string.something_went_wrong_please_try_again_later))

                !response.status || profile == null ->
                    showError(response.message ?: getString(R.string.no_data_found))

                else -> {
                    binding.svContent.visibility = View.VISIBLE
                    binding.lytNoData.visibility = View.GONE
                    // Summary cards stay hidden until their own API answers.
                    binding.cardAttendance.visibility = View.GONE
                    binding.cardWellbeing.visibility = View.GONE
                    binding.cardFee.visibility = View.GONE
                    binding.lytExamCertificates.visibility = View.GONE
                    bindProfile(profile)
                    loadSummaries(profile)
                }
            }
        }

        appViewModel!!.oneViewAttendanceWellbeing?.observe(this) { response ->
            onCallFinished()
            val data = response?.takeIf { it.status }?.data?.firstOrNull()
            if (data == null) {
                binding.cardAttendance.visibility = View.GONE
                binding.cardWellbeing.visibility = View.GONE
            } else {
                bindAttendance(data)
                bindWellbeing(data)
            }
        }

        appViewModel!!.oneViewCertificateExam?.observe(this) { response ->
            onCallFinished()
            val data = response?.takeIf { it.status }?.data?.firstOrNull()
            if (data == null) {
                binding.lytExamCertificates.visibility = View.GONE
            } else {
                bindExamAndCertificates(data)
            }
        }

        appViewModel!!.oneViewFeeSummary?.observe(this) { response ->
            onCallFinished()
            val data = response?.takeIf { it.status }?.data?.firstOrNull()
            if (data == null) {
                binding.cardFee.visibility = View.GONE
            } else {
                bindFee(data)
            }
        }
    }

    private fun showError(message: String) {
        binding.svContent.visibility = View.GONE
        binding.lytNoData.visibility = View.VISIBLE
        binding.txtNoData.text = message
    }

    // ---------------------------------------------------------------- academic year

    private fun setupAcademicYearPill() {
        academicYearList = Constant.isAcademicYearList
        val years = academicYearList
        if (years.isNullOrEmpty()) {
            binding.lytYearPill.visibility = View.GONE
            return
        }
        binding.lytYearPill.visibility = View.VISIBLE
        updateYearLabel()
    }

    private fun updateYearLabel() {
        binding.lblAcademicYear.text =
            academicYearList?.find { it.id == academicYearId }?.year
                ?: getString(R.string.one_view_change_year)
    }

    private fun onAcademicYearClick() {
        showAcademicDropdown(binding.lytYearPill, this, academicYearList) { year ->
            if (year.id != academicYearId) {
                academicYearId = year.id
                updateYearLabel()
                loadOneView()
            }
        }
    }

    // ---------------------------------------------------------------- binding

    private fun bindHeaderNameAndClass(name: String, classSection: String, admissionNo: String) {
        binding.lblStudentName.text = name
        binding.lblInitials.text = initialsOf(name)
        binding.lblClassAdmission.text = when {
            classSection.isNotBlank() && admissionNo.isNotBlank() ->
                getString(R.string.one_view_class_admission, classSection, admissionNo)

            classSection.isNotBlank() -> classSection
            else -> admissionNo
        }
        binding.lblClassAdmission.visibility =
            if (binding.lblClassAdmission.text.isNullOrBlank()) View.GONE else View.VISIBLE
    }

    private fun bindProfile(profile: OneViewProfileData) {
        val name = joinNonBlank(" ", profile.student_name, profile.last_name)
        val classSection = joinNonBlank(" – ", profile.class_name, profile.section_name)
        bindHeaderNameAndClass(name, classSection, profile.admission_no.orEmpty())

        // Photo sits on top of the initials; if it fails to load the initials stay visible.
        val photo = profile.photo_path
        if (!photo.isNullOrBlank()) {
            binding.imgStudentPhoto.visibility = View.VISIBLE
            Glide.with(this).load(photo).circleCrop().into(binding.imgStudentPhoto)
        } else {
            binding.imgStudentPhoto.visibility = View.GONE
        }

        bindChips(profile)
        bindFamily(profile)
    }

    private fun bindChips(profile: OneViewProfileData) {
        val chips = mutableListOf<String>()
        profile.house_group_name?.takeIf { it.isNotBlank() }?.let { chips.add(it) }
        if (profile.is_bus_student.equals("Yes", true)) {
            chips.add(getString(R.string.one_view_bus_student))
        }
        if (profile.is_hostel_student.equals("Yes", true)) {
            chips.add(getString(R.string.one_view_hostel_student))
        }
        profile.student_type?.takeIf { it.isNotBlank() }?.let {
            chips.add(getString(R.string.one_view_student_type, it))
        }
        profile.blood_group_name?.takeIf { it.isNotBlank() }?.let {
            chips.add(getString(R.string.one_view_blood_group, it))
        }

        binding.flexChips.removeAllViews()
        val inflater = LayoutInflater.from(this)
        chips.forEach { label ->
            val chip = inflater.inflate(R.layout.item_one_view_chip, binding.flexChips, false) as TextView
            chip.text = label
            binding.flexChips.addView(chip)
        }
        binding.flexChips.visibility = if (chips.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun bindFamily(profile: OneViewProfileData) {
        val extra = profile.additional_details

        val fatherShown = bindContactRow(
            binding.rowFather, binding.lblFatherValue, binding.imgCallFather,
            extra?.father_mobile, profile.father_name
        )
        val motherShown = bindContactRow(
            binding.rowMother, binding.lblMotherValue, binding.imgCallMother,
            extra?.mother_mobile, profile.mother_name
        )
        val guardianShown = bindContactRow(
            binding.rowGuardian, binding.lblGuardianValue, binding.imgCallGuardian,
            extra?.guardian_contact, extra?.guardian_name, preferName = true
        )

        val siblings = profile.sibling_details.orEmpty()
            .filter { !it.student_name.isNullOrBlank() }
        binding.rcySiblings.adapter = OneViewSiblingAdapter(siblings)
        binding.rcySiblings.visibility = if (siblings.isEmpty()) View.GONE else View.VISIBLE

        val anyFamily = fatherShown || motherShown || guardianShown || siblings.isNotEmpty()
        binding.cardFamily.visibility = if (anyFamily) View.VISIBLE else View.GONE
    }

    /**
     * Shows the mobile number (design) and falls back to the name. The call button only
     * appears when there is a number. Returns whether the row is visible.
     */
    private fun bindContactRow(
        row: View, valueView: TextView, callView: View,
        mobile: String?, name: String?, preferName: Boolean = false
    ): Boolean {
        val number = mobile?.trim().orEmpty()
        val label = name?.trim().orEmpty()
        val value = if (preferName) label.ifBlank { number } else number.ifBlank { label }

        if (value.isBlank()) {
            row.visibility = View.GONE
            return false
        }
        row.visibility = View.VISIBLE
        valueView.text = value
        if (number.isNotBlank()) {
            callView.visibility = View.VISIBLE
            callView.setOnClickListener { Constant.redirectToDialPad(this, number) }
        } else {
            callView.visibility = View.GONE
            callView.setOnClickListener(null)
        }
        return true
    }

    private fun bindAttendance(data: OneViewAttendanceWellbeingData) {
        val presentText = data.attendance?.present_percentage.orZero()
        val absentText = data.attendance?.absent_percentage.orZero()

        binding.lblPresentPercent.text = getString(R.string.one_view_percent, presentText)
        binding.lblAbsentPercent.text = getString(R.string.one_view_absent_percent, absentText)
        setWeight(binding.viewPresentBar, presentText.toFloatSafe().coerceIn(0f, 100f))
        binding.cardAttendance.visibility = View.VISIBLE
    }

    private fun bindWellbeing(data: OneViewAttendanceWellbeingData) {
        val positiveBehaviour = data.positive_behaviour_count.toIntSafe()
        val accomplishment = data.accomplishment_count.toIntSafe()
        val negativeIncident = data.negative_incident_count.toIntSafe()
        val indisciplinary = data.indisciplinary_activity_count.toIntSafe()
        val positive = positiveBehaviour + accomplishment
        val negative = negativeIncident + indisciplinary

        binding.lblPositiveBehaviour.text = positiveBehaviour.toString()
        binding.lblAccomplishment.text = accomplishment.toString()
        binding.lblNegativeIncident.text = negativeIncident.toString()
        binding.lblIndisciplinary.text = indisciplinary.toString()
        binding.lblPositiveCount.text = getString(R.string.one_view_positive_count, positive)
        binding.lblNegativeCount.text = getString(R.string.one_view_negative_count, negative)

        // Split bar positive vs negative; an empty side is removed, both empty shows the track.
        binding.viewPositiveBar.visibility = if (positive > 0) View.VISIBLE else View.GONE
        binding.viewNegativeBar.visibility = if (negative > 0) View.VISIBLE else View.GONE
        setWeight(binding.viewPositiveBar, positive.toFloat())
        setWeight(binding.viewNegativeBar, negative.toFloat())
        (binding.viewNegativeBar.layoutParams as LinearLayout.LayoutParams).marginStart =
            if (positive > 0) dp(2) else 0

        binding.cardWellbeing.visibility = View.VISIBLE
    }

    private fun bindExamAndCertificates(data: OneViewCertificateExamData) {
        binding.lblExamTotal.text =
            data.exam_total?.takeIf { it.isNotBlank() } ?: getString(R.string.one_view_empty_value)
        val examName = data.exam_name.orEmpty()
        binding.lblExamName.text =
            if (examName.isNotBlank()) getString(R.string.one_view_marks_scored, examName) else ""
        binding.lblExamName.visibility = if (examName.isNotBlank()) View.VISIBLE else View.GONE

        binding.lblCertificateCount.text = data.certificate_count.orZero()
        val names = data.certificates.orEmpty()
            .filter { !it.certificate_name.isNullOrBlank() }
            .joinToString(", ") { "${it.certificate_name} × ${it.count.orZero()}" }
        binding.lblCertificateNames.text =
            if (names.isBlank()) getString(R.string.one_view_issued)
            else getString(R.string.one_view_issued_list, names)

        binding.lytExamCertificates.visibility = View.VISIBLE
    }

    private fun bindFee(data: OneViewFeeSummaryData) {
        val fee = data.fee
        binding.lblTotalFee.text =
            fee?.total_amount?.takeIf { it.isNotBlank() } ?: getString(R.string.one_view_empty_value)
        binding.lblPaidAmount.text = fee?.paid_amount.orDash()
        binding.lblPendingAmount.text = fee?.pending_amount.orDash()
        binding.lblDiscountAmount.text = fee?.discount_amount.orDash()
        binding.lblDiscountLabel.text =
            getString(R.string.one_view_discount_percent, fee?.discount_percentage.orZero())

        // Stacked bar: segment widths follow the percentages, labels only when there is room.
        val paidPct = fee?.paid_percentage.toFloatSafe()
        val pendingPct = fee?.pending_percentage.toFloatSafe()
        val discountPct = fee?.discount_percentage.toFloatSafe()
        bindFeeSegment(binding.segPaid, paidPct, showLabel = true, isFirst = true)
        bindFeeSegment(binding.segPending, pendingPct, showLabel = true, isFirst = paidPct <= 0f)
        bindFeeSegment(
            binding.segDiscount, discountPct, showLabel = false,
            isFirst = paidPct <= 0f && pendingPct <= 0f
        )
        binding.lytFeeBar.visibility =
            if (paidPct + pendingPct + discountPct > 0f) View.VISIBLE else View.GONE

        // Transport / Hostel rows — only when the API sent something for them.
        val transport = data.transport
        val transportShown = transport != null && listOf(
            transport.paid_amount, transport.pending_amount, transport.month_given
        ).any { !it.isNullOrBlank() }
        binding.rowTransport.visibility = if (transportShown) View.VISIBLE else View.GONE
        if (transportShown) {
            bindOptionalText(binding.lblTransportMonths, transport?.month_given)
            bindAmount(binding.lblTransportPaid, transport?.paid_amount, R.string.one_view_amount_paid)
            bindAmount(binding.lblTransportPending, transport?.pending_amount, R.string.one_view_amount_pending)
        }

        val hostel = data.hostel
        val hostelShown = hostel != null && listOf(
            hostel.hostel_name, hostel.paid_amount, hostel.pending_amount
        ).any { !it.isNullOrBlank() }
        binding.rowHostel.visibility = if (hostelShown) View.VISIBLE else View.GONE
        if (hostelShown) {
            bindOptionalText(binding.lblHostelName, hostel?.hostel_name)
            bindAmount(binding.lblHostelPaid, hostel?.paid_amount, R.string.one_view_amount_paid)
            bindAmount(binding.lblHostelPending, hostel?.pending_amount, R.string.one_view_amount_pending)
        }

        binding.dividerFeeExtras.visibility =
            if (transportShown || hostelShown) View.VISIBLE else View.GONE
        binding.dividerHostel.visibility =
            if (transportShown && hostelShown) View.VISIBLE else View.GONE

        binding.cardFee.visibility = View.VISIBLE
    }

    private fun bindFeeSegment(segment: View, percent: Float, showLabel: Boolean, isFirst: Boolean) {
        if (percent <= 0f) {
            segment.visibility = View.GONE
            return
        }
        segment.visibility = View.VISIBLE
        setWeight(segment, percent)
        (segment.layoutParams as LinearLayout.LayoutParams).marginStart = if (isFirst) 0 else dp(2)
        if (segment is TextView) {
            segment.text = if (showLabel && percent >= 12f) {
                getString(R.string.one_view_percent, percent.roundToInt().toString())
            } else ""
        }
    }

    private fun bindAmount(view: TextView, amount: String?, format: Int) {
        if (amount.isNullOrBlank()) {
            view.visibility = View.GONE
        } else {
            view.visibility = View.VISIBLE
            view.text = getString(format, amount)
        }
    }

    private fun bindOptionalText(view: TextView, text: String?) {
        view.text = text.orEmpty()
        view.visibility = if (text.isNullOrBlank()) View.GONE else View.VISIBLE
    }

    // ---------------------------------------------------------------- clicks

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.imgBack -> onBackPressedDispatcher.onBackPressed()
            R.id.lytYearPill -> onAcademicYearClick()
            R.id.lblAttendanceDetails -> onSectionClick(OneViewSection.ATTENDANCE)
            R.id.lblFeeDetails -> onSectionClick(OneViewSection.FEE)
            R.id.rowTransport -> onSectionClick(OneViewSection.TRANSPORT)
            R.id.rowHostel -> onSectionClick(OneViewSection.HOSTEL)
            R.id.cardExam -> onSectionClick(OneViewSection.EXAM)
            R.id.cardCertificates -> onSectionClick(OneViewSection.CERTIFICATES)
            R.id.lblWellbeingDetails -> onSectionClick(OneViewSection.WELLBEING)
            R.id.lblFamilyProfile -> onSectionClick(OneViewSection.PROFILE)
        }
    }

    override fun onSectionClick(section: OneViewSection) {
        // TODO open the detail screen for each section once its design is ready.
        //  Until then the tile scrolls to the matching card on this overview.
        val target: View = when (section) {
            OneViewSection.PROFILE -> binding.cardFamily
            OneViewSection.FEE, OneViewSection.TRANSPORT, OneViewSection.HOSTEL -> binding.cardFee
            OneViewSection.EXAM, OneViewSection.CERTIFICATES -> binding.lytExamCertificates
            OneViewSection.ATTENDANCE -> binding.cardAttendance
            OneViewSection.WELLBEING -> binding.cardWellbeing
        }
        if (target.visibility == View.VISIBLE) {
            binding.svContent.smoothScrollTo(0, target.top)
        }
    }

    // ---------------------------------------------------------------- helpers

    private fun setWeight(view: View, weight: Float) {
        val params = view.layoutParams as LinearLayout.LayoutParams
        params.weight = weight
        view.layoutParams = params
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private fun initialsOf(name: String): String =
        name.trim().split("\\s+".toRegex())
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }

    private fun joinNonBlank(separator: String, vararg parts: String?): String =
        parts.filterNot { it.isNullOrBlank() }.joinToString(separator) { it!!.trim() }

    private fun String?.toFloatSafe(): Float = this?.trim()?.toFloatOrNull() ?: 0f
    private fun String?.toIntSafe(): Int = this?.trim()?.toFloatOrNull()?.toInt() ?: 0
    private fun String?.orZero(): String = if (this.isNullOrBlank()) "0" else this.trim()
    private fun String?.orDash(): String =
        if (this.isNullOrBlank()) getString(R.string.one_view_empty_value) else this
}
