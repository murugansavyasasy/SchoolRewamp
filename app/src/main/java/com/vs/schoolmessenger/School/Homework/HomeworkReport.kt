package com.vs.schoolmessenger.School.Homework

import android.content.Intent
import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.SectionList.Section
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList.Standard
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList.StandardResponse
import com.vs.schoolmessenger.Parent.Homework.HomeWorkAdapter.ChildHomeWork
import com.vs.schoolmessenger.Parent.Homework.HomeWorkModelClass.FilePreview
import com.vs.schoolmessenger.Parent.Homework.HomeWorkModelClass.GetFilePathDetails
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Homework.HomeWorkReportModel.FilePath
import com.vs.schoolmessenger.School.Homework.HomeWorkReportModel.HomeWorkReportApiResponse
import com.vs.schoolmessenger.School.Homework.HomeWorkReportModel.HomeWorkReportData
import com.vs.schoolmessenger.School.PTM.Utils.PtmPopups
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.LatestRequest
import com.vs.schoolmessenger.Utils.OnDateSelectedListener
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.databinding.HomeworkReportBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Homework history: what one section got on one day, with edit and delete where the API allows it. */
class HomeworkReport : BaseActivity<HomeworkReportBinding>(), OnDateSelectedListener {

    override fun getViewBinding(): HomeworkReportBinding = HomeworkReportBinding.inflate(layoutInflater)

    private data class Page(val sectionId: Int, val date: String)

    private var appViewModel: App? = null
    private var accessToken = ""

    private var day = LocalDate.now()
    private var standards = emptyList<Standard>()
    private var standard: Standard? = null
    private var section: Section? = null
    private var homeworks = emptyList<HomeWorkReportData>()

    private val homeworkAdapter = HomeWorkReportAdapter(::openHomework, ::openOptions)
    private val homeworkRequest = LatestRequest<Page> { page ->
        Constant.showLoading(this)
        // the academic year of the dashboard, as in the rest of the history
        appViewModel?.isGetHomeWorkReport(
            accessToken, page.sectionId, Constant.isCurrentAcademicYearId, page.date, this
        )
    }

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        keepContentAboveKeyboard()

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        setupHeader(staff?.school_name.orEmpty())

        binding.lytDate.setOnClickListener { showDatePickerDialogSelectedDate(this, day.format(API_DATE), this) }
        binding.lblStandard.setOnClickListener {
            ScDropdown.show(it, standards.map(Standard::name), standards.indexOf(standard)) { i ->
                chooseStandard(standards[i])
            }
        }
        binding.lblSection.setOnClickListener {
            val sections = standard?.sections.orEmpty()
            ScDropdown.show(it, sections.map(Section::name), sections.indexOf(section)) { i ->
                section = sections[i]
                loadHomework()
            }
        }
        binding.lblTryAgain.setOnClickListener { if (standards.isEmpty()) loadStandards() else loadHomework() }
        binding.rcyHomeWorkReport.adapter = homeworkAdapter
        binding.lytClass.stackOnLargeText()
        showDay()

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isStandardSectionList?.observe(this, ::onStandards)
            it.isGetHomeWorkReport?.observe(this, ::onHomework)
            it.isDeleteHomeWork?.observe(this) { answer -> onDeleted(answer?.status == true, answer?.message) }
        }
        loadStandards()
    }

    private fun setupHeader(schoolName: String) = with(binding.toolbarLayout) {
        lblParentToolBar.text = Constant.isSelectedMenuName
        lblSchoolName.isVisible = true
        lblSchoolName.text = schoolName
        imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        imgSearchToolBar.contentDescription = getString(R.string.sc_search)
        imgSearchToolBar.setOnClickListener { if (binding.lytSearch.isVisible) closeSearch() else openSearch() }
        binding.imgCloseSearch.setOnClickListener { closeSearch() }
        binding.edtSearch.doAfterTextChanged { if (homeworks.isNotEmpty()) showHomework() }
    }

    private fun openSearch() {
        binding.lytSearch.isVisible = true
        binding.edtSearch.requestFocus()
        keyboard()?.showSoftInput(binding.edtSearch, InputMethodManager.SHOW_IMPLICIT)
    }

    private fun closeSearch() {
        binding.lytSearch.isVisible = false
        binding.edtSearch.text.clear()
        keyboard()?.hideSoftInputFromWindow(binding.edtSearch.windowToken, 0)
    }

    private fun keyboard() = getSystemService(INPUT_METHOD_SERVICE) as? InputMethodManager

    /** [date] is dd-MM-yyyy, from the date picker. */
    override fun onDateSelected(date: String) {
        day = LocalDate.parse(date, API_DATE)
        showDay()
        loadHomework()
    }

    private fun showDay() {
        val today = LocalDate.now()
        val locale = ScPickerSheet.localeOf(this)
        binding.lblDate.text = day.format(DateTimeFormatter.ofPattern("dd MMM yyyy", locale))
        binding.lblDay.text = when (day) {
            today -> getString(R.string.today)
            today.minusDays(1) -> getString(R.string.yesterday)
            else -> day.format(DateTimeFormatter.ofPattern("EEEE", locale))
        }
    }

    private fun loadStandards() {
        Constant.showLoading(this)
        appViewModel?.isGetStandardSection(accessToken, Constant.isCurrentAcademicYearId, this)
    }

    private fun onStandards(response: StandardResponse?) {
        Constant.hideLoading(this)
        standards = response?.takeIf { it.status }?.data.orEmpty()
        binding.lytClass.isVisible = standards.isNotEmpty()
        val first = standards.firstOrNull()
        if (first == null) showEmpty(response?.message) else chooseStandard(first)
    }

    private fun chooseStandard(chosen: Standard) {
        standard = chosen
        section = chosen.sections.firstOrNull()
        loadHomework()
    }

    private fun loadHomework() {
        binding.lblStandard.text = standard?.name
        binding.lblSection.text = section?.name
        binding.lytSection.isVisible = section != null
        val chosen = section
        if (chosen != null) {
            homeworkRequest.ask(Page(chosen.id, day.format(API_DATE)))
        } else if (standard != null) {
            showHomework(emptyList(), getString(R.string.no_section_found))
        }
    }

    private fun onHomework(response: HomeWorkReportApiResponse?) {
        Constant.hideLoading(this)
        if (!homeworkRequest.isAnswered() || section == null) return
        // Gson leaves a list that the API did not send as null
        showHomework((response?.data as List<HomeWorkReportData>?).orEmpty(), response?.message)
    }

    /** A newly loaded day; [message] is what the API says about an empty one, null when it gave no answer. */
    private fun showHomework(loaded: List<HomeWorkReportData>, message: String?) {
        homeworks = loaded
        closeSearch()
        binding.toolbarLayout.imgSearchToolBar.isVisible = loaded.isNotEmpty()
        if (loaded.isEmpty()) {
            homeworkAdapter.show(emptyList())
            showEmpty(message)
        } else {
            showHomework()
        }
    }

    /** The loaded homework that fits the search. */
    private fun showHomework() {
        val search = binding.edtSearch.text.toString().trim()
        val found = homeworks.filter { homework ->
            listOf<String?>(homework.title, homework.description, homework.subject_name)
                .any { it.orEmpty().contains(search, ignoreCase = true) }
        }
        homeworkAdapter.show(found)
        binding.lytEmpty.isVisible = false
        if (found.isEmpty()) showEmpty(getString(R.string.no_matching_homework_found))
    }

    private fun showEmpty(message: String?) {
        binding.lytEmpty.isVisible = true
        binding.lblEmpty.text = message ?: getString(R.string.something_went_wrong_please_try_again_later)
        binding.lblTryAgain.isVisible = message == null
        val className = listOfNotNull(standard?.name, section?.name).joinToString(" – ")
        binding.lblEmptyHelp.isVisible = message != null && homeworks.isEmpty() && section != null
        binding.lblEmptyHelp.text = getString(R.string.sc_hw_day_help, className)
    }

    private fun openHomework(homework: HomeWorkReportData) {
        Constant.isVideoPostedDate = homework.created_on
        val preview = FilePreview(
            id = homework.id,
            title = homework.title,
            description = homework.description,
            subjectName = homework.subject_name,
            sentBy = homework.sent_by,
            thumbnail = "",
            created_date = homework.created_on,
            isUnread = true,
            isCompleted = true,
            isMenuType = Constant.M_HOMEWORK,
            fileList = (homework.file_path as List<FilePath>?).orEmpty().map { GetFilePathDetails(type = it.type, url = it.url) }
        )
        startActivity(
            Intent(this, ChildHomeWork::class.java)
                .putExtra(Constant.isPreViewData, preview)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
        )
    }

    private fun openOptions(homework: HomeWorkReportData, button: View) {
        val options = buildList {
            if (homework.can_edit) add(R.string.edit to { editHomework(homework) })
            if (homework.can_delete) add(R.string.delete to { askToDelete(homework) })
        }
        ScDropdown.show(button, options.map { getString(it.first) }, selected = -1) { options[it].second() }
    }

    private fun editHomework(homework: HomeWorkReportData) {
        Constant.isClickEdit = true
        startActivity(Intent(this, HomeWorkCreate::class.java).putExtra(Constant.homework_data, homework))
    }

    private fun askToDelete(homework: HomeWorkReportData) = PtmPopups.confirm(
        this, getString(R.string.confirmation), getString(R.string.are_you_sure_want_to_delete)
    ) {
        Constant.showLoading(this)
        val request = JsonObject().apply { addProperty(APIKeyNames.id, homework.id) }
        appViewModel?.isHomeWorkDelete(accessToken, request, this)
    }

    private fun onDeleted(isDone: Boolean, message: String?) {
        Constant.hideLoading(this)
        if (isDone) {
            loadHomework()
        } else {
            PtmPopups.message(
                this, getString(R.string.fail),
                message ?: getString(R.string.something_went_wrong_please_try_again_later)
            )
        }
    }

    private companion object {
        val API_DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH)
    }
}
