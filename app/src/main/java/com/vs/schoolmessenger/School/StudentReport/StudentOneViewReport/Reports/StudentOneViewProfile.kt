package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Reports

import android.graphics.Typeface
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import android.view.LayoutInflater
import android.view.View
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewOptionalParams
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewEmptyState
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Profile.OneViewProfileSectionAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Profile.OneViewProfileData
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Profile.OneViewProfileSection
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Profile.OneViewProfileSectionMapper
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.ItemOneViewHiddenSectionChipBinding
import com.vs.schoolmessenger.databinding.StudentOneViewProfileBinding

/**
 * Student One View → Profile. Calls the profile API itself (student_id + academic_year_id
 * come from the One View screen) and lists every profile field by section.
 *
 * "Show empty fields" off: only filled rows; sections with nothing filled are listed in the
 * dashed "Not filled in yet" card. On: every row, empty ones shown as "—".
 */
class StudentOneViewProfile : BaseActivity<StudentOneViewProfileBinding>() {

    companion object {
        const val EXTRA_STUDENT_ID = "student_id"
        const val EXTRA_ACADEMIC_YEAR_ID = "academic_year_id"
        const val EXTRA_SUBTITLE = "student_subtitle"   // "Name · Class – Section" while loading
    }

    override fun getViewBinding(): StudentOneViewProfileBinding {
        return StudentOneViewProfileBinding.inflate(layoutInflater)
    }

    private var appViewModel: App? = null
    private var isAccessToken: String = ""
    private var studentId = -1
    private var academicYearId = -1
    private var optionalParams = OneViewOptionalParams.NONE   // is_older_details from One View / StudentReport

    private lateinit var sectionAdapter: OneViewProfileSectionAdapter
    private var allSections: List<OneViewProfileSection> = emptyList()
    private var showEmptyFields = false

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
        optionalParams = OneViewOptionalParams.fromIntent(intent)

        // Toolbar: "Profile" + "Name · Class – Section" (same views StudentReport uses).
        binding.toolbarLayout.lblParentToolBar.text = getString(R.string.one_view_profile)
        setSubtitle(intent.getStringExtra(EXTRA_SUBTITLE).orEmpty())
        binding.toolbarLayout.imgBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        sectionAdapter = OneViewProfileSectionAdapter { number ->
            Constant.redirectToDialPad(this, number)
        }
        binding.rcyProfileSections.layoutManager = LinearLayoutManager(this)
        binding.rcyProfileSections.adapter = sectionAdapter

        binding.switchShowEmpty.setOnClickListener {
            showEmptyFields = binding.switchShowEmpty.isChecked()
            renderSections()
        }

        appViewModel!!.oneViewProfile?.observe(this) { response ->
            Constant.hideLoading(this)
            val profile = response?.data?.firstOrNull()
            when {
                response == null ->
                    showError(getString(R.string.something_went_wrong_please_try_again_later))

                !response.status || profile == null ->
                    showError(response.message ?: getString(R.string.no_data_found))

                else -> bindProfile(profile)
            }
        }

        if (studentId == -1 || academicYearId == -1) {
            showError(getString(R.string.something_went_wrong_please_try_again_later))
            return
        }
        Constant.showLoading(this)
        appViewModel!!.getOneViewProfile(isAccessToken, studentId, academicYearId, optionalParams.isOlderDetails, this)
    }

    private fun bindProfile(profile: OneViewProfileData) {
        val name = listOf(profile.student_name, profile.last_name)
            .filterNot { it.isNullOrBlank() }.joinToString(" ")
        val classSection = listOf(profile.class_name, profile.section_name)
            .filterNot { it.isNullOrBlank() }.joinToString(" – ")
        setSubtitle(listOf(name, classSection).filter { it.isNotBlank() }.joinToString(", "))

        allSections = OneViewProfileSectionMapper.build(this, profile)
        binding.lytNoData.visibility = View.GONE
        binding.svContent.visibility = View.VISIBLE
        renderSections()
    }

    private fun renderSections() {
        val total = allSections.sumOf { it.fields.size }
        val filled = allSections.sumOf { it.filledFields.size }
        val filledText = SpannableString(getString(R.string.one_view_fields_filled, filled, total))
        val count = String.format("%d", filled)
        val start = filledText.indexOf(count)
        if (start >= 0) {
            filledText.setSpan(StyleSpan(Typeface.BOLD), start, start + count.length, 0)
            filledText.setSpan(ForegroundColorSpan(ContextCompat.getColor(this, R.color.one_view_text)), start, start + count.length, 0)
        }
        binding.lblFilledCount.text = filledText
        binding.ticksFilled.setCounts(filled, total)

        if (showEmptyFields) {
            // Every section with all its rows; a section with no rows at all (e.g. no siblings) is skipped.
            sectionAdapter.submit(allSections.filter { it.fields.isNotEmpty() }, true)
            binding.cardNotFilled.visibility = View.GONE
            return
        }

        val withData = allSections.filter { it.filledFields.isNotEmpty() }
        val withoutData = allSections.filter { it.filledFields.isEmpty() && it.fields.isNotEmpty() }
        sectionAdapter.submit(withData, false)

        binding.flexNotFilled.removeAllViews()
        val inflater = LayoutInflater.from(this)
        withoutData.forEach { section ->
            val chip = ItemOneViewHiddenSectionChipBinding.inflate(
                inflater, binding.flexNotFilled, false
            )
            chip.lblChipTitle.text = section.title
            chip.lblChipCount.text = section.fields.size.toString()
            binding.flexNotFilled.addView(chip.root)
        }
        binding.cardNotFilled.visibility = if (withoutData.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun setSubtitle(text: String) {
        binding.toolbarLayout.lblSchoolName.text = text
        binding.toolbarLayout.lblSchoolName.visibility =
            if (text.isBlank()) View.GONE else View.VISIBLE
    }

    private fun showError(message: String) {
        binding.svContent.visibility = View.GONE
        binding.lytNoData.visibility = View.VISIBLE
        OneViewEmptyState.show(binding.emptyState, R.drawable.art_sr_no_standards, message)
    }
}
