package com.vs.schoolmessenger.Dashboard.Parent

import android.content.Intent
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.tabs.TabLayout
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.CommonFileData
import com.vs.schoolmessenger.CommonScreens.FilesViewActivity
import com.vs.schoolmessenger.Parent.ExamMarks.ExamMarkModel.ExamDataRewamp
import com.vs.schoolmessenger.Parent.ExamMarks.ExamMarkModel.ExamResponse
import com.vs.schoolmessenger.Parent.ExamMarks.ExamMarkResults
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTableAdapter
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTableRewampModel.ExamTimetable
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTableRewampModel.ExamTimetableResponse
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTableViewDetails.ExamTimeTableViewDetails
import com.vs.schoolmessenger.Parent.ExamMarks.ProgressCardResponse
import com.vs.schoolmessenger.Parent.ExamMarks.ReadStatusModel.ViewStatusResponse
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.GhostRows
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.Utils.takeChildOfNotification
import com.vs.schoolmessenger.databinding.ExamMarkBinding

/** The exams of the child: their timetables, and the marks and progress cards that are published. */
class ExamMark : BaseActivity<ExamMarkBinding>() {

    override fun getViewBinding(): ExamMarkBinding = ExamMarkBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var exams = emptyList<ExamTimetable>()
    private var reports = emptyList<ExamDataRewamp>()
    private var openedReportName = ""

    /** Report id and view type of the calls that are on their way. */
    private val pendingViewStatus = mutableSetOf<Pair<Int, String>>()

    private val timetableAdapter = ExamTimeTableAdapter(::openSchedule)
    private val reportAdapter = ExamMarkAdapter(::openMarks, ::openProgressCard)

    private val isTimetable: Boolean
        get() = binding.tabExams.selectedTabPosition <= 0

    override fun setupViews() {
        super.setupViews()
        takeChildOfNotification()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, Constant.isSelectedMenuName)
        keepContentAboveKeyboard()
        setupSearch()
        setupTabs()

        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.getexams?.observe(this, ::onTimetablesLoaded)
            it.getexamslist?.observe(this, ::onReportsLoaded)
            it.getProgressMarks?.observe(this, ::onProgressCardLoaded)
            it.isexamreportviewstatus?.observe(this, ::onViewStatusSaved)
        }
        loadTab()
    }

    private fun setupSearch() {
        val button = binding.toolbarLayout.imgSearchToolBar
        button.contentDescription = getString(R.string.sc_ex_search)
        binding.search.openWith(button)
        binding.search.edtSearch.setHint(R.string.sc_ex_search)
        binding.search.edtSearch.doAfterTextChanged { showList() }
    }

    private fun setupTabs() {
        listOf(R.string.exam_timetable, R.string.published_marks).forEach {
            binding.tabExams.addTab(binding.tabExams.newTab().setText(it))
        }
        binding.rvExams.adapter = timetableAdapter
        binding.tabExams.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                exams = emptyList()
                reports = emptyList()
                binding.search.close()
                binding.rvExams.adapter = if (isTimetable) timetableAdapter else reportAdapter
                loadTab()
            }

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    private fun loadTab() {
        binding.toolbarLayout.imgSearchToolBar.isVisible = false
        showOnly(null)
        Constant.showLoading(this)
        if (isTimetable) appViewModel?.getexams(accessToken, this) else appViewModel?.getexamslist(accessToken, this)
    }

    private fun onTimetablesLoaded(answer: ExamTimetableResponse?) {
        if (answer != null) addRewardPoints()
        if (!isTimetable) return
        exams = answer?.takeIf { it.status }?.data.orEmpty()
        onLoaded(answer != null, answer?.message, exams.isNotEmpty())
    }

    private fun onReportsLoaded(answer: ExamResponse?) {
        if (isTimetable) return
        reports = answer?.takeIf { it.status }?.data.orEmpty()
        onLoaded(answer != null, answer?.message, reports.isNotEmpty())
    }

    private fun onLoaded(isAnswered: Boolean, message: String?, hasData: Boolean) {
        Constant.hideLoading(this)
        binding.toolbarLayout.imgSearchToolBar.isVisible = hasData
        when {
            hasData -> showList()
            isAnswered -> showNothing(message.takeUnless { it.isNullOrBlank() } ?: getString(R.string.no_data_available))
            else -> {
                showOnly(binding.lytEmpty.root)
                binding.lytEmpty.showSign(
                    getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::loadTab
                )
            }
        }
    }

    private fun addRewardPoints() {
        val request = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@ExamMark))
            addProperty(APIKeyNames.activity, Constant.add_points_view_exam_schedule)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_parent)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints("", request, this)
    }

    /** The exams or reports that fit the search. */
    private fun showList() {
        val query = binding.search.edtSearch.text.trim()
        val hasFound = when {
            exams.isNotEmpty() -> exams.filter { exam ->
                val subjects = exam.subjects.orEmpty().flatMap { listOf(it.subjectName, it.total_mark) }
                (subjects + exam.examName).any { it.orEmpty().contains(query, ignoreCase = true) }
            }.also(timetableAdapter::show).isNotEmpty()

            reports.isNotEmpty() -> reports.filter { it.reportName.orEmpty().contains(query, ignoreCase = true) }
                .also(reportAdapter::show).isNotEmpty()

            else -> return
        }
        if (hasFound) showOnly(binding.rvExams) else showNothing(getString(R.string.sc_ex_not_found), isSearch = true)
    }

    private fun showNothing(message: String, isSearch: Boolean = false) {
        binding.lytNothing.lblNothing.text = message
        binding.lytNothing.lblNothing.textAlignment =
            if (isSearch) View.TEXT_ALIGNMENT_CENTER else View.TEXT_ALIGNMENT_VIEW_START
        binding.lytNothing.ghostRows.show(if (isTimetable) GhostRows.TIMETABLE else GhostRows.MARKS)
        showOnly(binding.lytNothing.root)
    }

    private fun showOnly(part: View?) {
        listOf(binding.rvExams, binding.lytNothing.root, binding.lytEmpty.root).forEach { it.isVisible = it === part }
    }

    private fun openSchedule(exam: ExamTimetable) {
        startActivity(
            Intent(this, ExamTimeTableViewDetails::class.java).putExtra(ExamTimeTableViewDetails.EXTRA_EXAM, exam)
        )
    }

    private fun openMarks(report: ExamDataRewamp) {
        if (!report.mark_viewed) saveViewStatus(report.report_id, Constant.view_type_mark)
        startActivity(
            Intent(this, ExamMarkResults::class.java)
                .putExtra(Constant.exam_title, report.reportName)
                .putExtra(Constant.exam_id, report.report_id.toString())
        )
    }

    private fun openProgressCard(report: ExamDataRewamp) {
        if (!report.report_viewed) saveViewStatus(report.report_id, Constant.view_type_report)
        openedReportName = report.reportName.orEmpty()
        val request = JsonObject().apply { // both from get-report-status
            addProperty("report_id", report.report_id.toString())
            addProperty("type", report.type.orEmpty())
        }
        Constant.showLoading(this)
        appViewModel?.getProgressMarks(accessToken, request, this)
    }

    private fun onProgressCardLoaded(answer: ProgressCardResponse?) {
        Constant.hideLoading(this)
        val link = answer?.takeIf { it.status }?.data?.firstOrNull()?.link
        if (link.isNullOrBlank()) {
            val message = answer?.message.takeUnless { it.isNullOrBlank() }
                ?: getString(R.string.Something_went_wrong_Please_try_again)
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            return
        }
        Constant.commonFileList.clear()
        Constant.commonFileList.add(CommonFileData(type = Constant.PDF, path = link))
        Constant.selectedFileIndex = 0
        startActivity(
            Intent(this, FilesViewActivity::class.java).putExtra(Constant.subjectName, openedReportName)
        )
    }

    /** The NEW tag goes away when the server has saved it. */
    private fun saveViewStatus(reportId: Int, viewType: String) {
        if (!pendingViewStatus.add(Pair(reportId, viewType))) return
        val request = JsonObject().apply {
            addProperty("report_id", reportId)
            addProperty("view_type", viewType)
        }
        appViewModel?.isexamreportviewstatus(accessToken, request, this)
    }

    private fun onViewStatusSaved(answer: ViewStatusResponse?) {
        if (answer?.status != true) {
            pendingViewStatus.clear() // the next tap tries again
            return
        }
        val saved = answer.data?.map { Pair(it.report_id, it.view_type) }?.takeIf { it.isNotEmpty() }
            ?: pendingViewStatus.toList()
        pendingViewStatus.removeAll(saved.toSet())
        saved.forEach { (reportId, viewType) ->
            val report = reports.find { it.report_id == reportId } ?: return@forEach
            if (viewType == Constant.view_type_mark) report.mark_viewed = true else report.report_viewed = true
        }
        showList()
    }
}
