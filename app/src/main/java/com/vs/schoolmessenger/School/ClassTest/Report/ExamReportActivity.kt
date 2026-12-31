package com.vs.schoolmessenger.School.ClassTest.Report

import android.content.Intent
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.ClassTest.Report.ExamTestDeleteModel.ExamTestDeleteResponse
import com.vs.schoolmessenger.School.ClassTest.Report.Model.ExamlistModel
import com.vs.schoolmessenger.School.ClassTest.Report.Model.ExamlistModelResponse
import com.vs.schoolmessenger.School.ClassTest.Report.Model.SectionModeldata
import com.vs.schoolmessenger.School.ClassTest.pickYear
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.LatestRequest
import com.vs.schoolmessenger.Utils.ScDatePickerDialog
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.ExamReportListBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** The class tests that were created, of one year. A section opens its activities and marks. */
class ExamReportActivity : BaseActivity<ExamReportListBinding>() {

    private data class Filter(val yearId: Int, val day: Calendar?)

    override fun getViewBinding(): ExamReportListBinding = ExamReportListBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var filter: Filter? = null
    private var tests = emptyList<ExamlistModel>()
    private var deletedId: String? = null
    private var wasPaused = false

    private val testAdapter = ExamReportAdapter(::openSection, ::askToDelete)
    private val testsRequest = LatestRequest(::loadTests)

    private val accessToken: String
        get() = SharedPreference.getStaffDetails(this)?.access_token.orEmpty()

    override fun setupViews() {
        super.setupViews()
        showParentHeader(
            binding.toolbarLayout, binding.statusBarBackground, getString(R.string.view_created_test_list), isParent = false
        )
        binding.rvTests.adapter = testAdapter
        binding.lytDate.stackOnLargeText()
        binding.lblDate.setOnClickListener { pickDay() }
        binding.btnAllDates.setOnClickListener { showDay(null) }

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isgetExamreportdetails?.observe(this, ::onLoaded)
            it.isputExamDelete?.observe(this, ::onDeleted)
        }
        val hasYear = binding.lytYear.pickYear { show(Filter(it.id, filter?.day)) }
        if (!hasYear) binding.lytEmpty.showSign(getString(R.string.no_data_available), icon = R.drawable.ic_sc_exam_duo)
    }

    /** Marks or activities may have changed on the pages behind this one. */
    override fun onResume() {
        super.onResume()
        if (wasPaused) filter?.let(::show)
        wasPaused = false
    }

    override fun onPause() {
        super.onPause()
        wasPaused = true
    }

    private fun show(filter: Filter) {
        this.filter = filter
        testsRequest.ask(filter)
    }

    private fun loadTests(filter: Filter) {
        Constant.showLoading(this)
        val date = filter.day?.let { SimpleDateFormat(API_DATE, Locale.ENGLISH).format(it.time) } ?: ALL
        appViewModel?.isgetExamreportdetails(accessToken, ALL, date, filter.yearId.toString(), this)
    }

    private fun onLoaded(answer: ExamlistModelResponse?) {
        Constant.hideLoading(this)
        if (!testsRequest.isAnswered()) return
        showTests(answer?.takeIf { it.status }?.data.orEmpty())
        if (tests.isEmpty()) {
            val message = answer?.message.takeUnless { it.isNullOrBlank() }
                ?: getString(R.string.something_went_wrong_please_try_again_later)
            val tryAgain = { filter?.let(::show) ?: Unit }
            binding.lytEmpty.showSign(
                message, icon = R.drawable.ic_sc_exam_duo, onTryAgain = tryAgain.takeIf { answer == null }
            )
        }
    }

    private fun showTests(tests: List<ExamlistModel>) {
        this.tests = tests
        binding.lytEmpty.root.isVisible = false
        testAdapter.show(tests)
        binding.lytTests.isVisible = tests.isNotEmpty()
        binding.lblCount.text = resources.getQuantityString(R.plurals.sc_ct_tests, tests.size, tests.size)
    }

    // ------------------------------------------------------------- date

    private fun pickDay() {
        val day = filter?.day ?: Calendar.getInstance()
        ScDatePickerDialog(
            this, { _, year, month, date -> showDay(Calendar.getInstance().apply { set(year, month, date) }) },
            day.get(Calendar.YEAR), day.get(Calendar.MONTH), day.get(Calendar.DAY_OF_MONTH)
        ).show()
    }

    /** [day] is null for all dates. */
    private fun showDay(day: Calendar?) {
        binding.btnAllDates.isVisible = day != null
        binding.lblDate.text = day?.let { SimpleDateFormat(SHOWN_DATE, Locale.getDefault()).format(it.time) }
            ?: getString(R.string.sc_ct_all_dates)
        filter?.let { show(it.copy(day = day)) }
    }

    // ------------------------------------------------------------- one test

    private fun openSection(test: ExamlistModel, section: SectionModeldata) {
        Constant.isExamName = test.examName
        Constant.isSelectedClassTestId = test.classTestId
        Constant.isSelectedSectionId = section.sectionId
        Constant.isSelectedSectionName = section.sectionName
        Constant.isExamReportSubjects = section.subjects
        startActivity(Intent(this, ExamMarksEnterActivity::class.java))
    }

    private fun askToDelete(test: ExamlistModel) = EventPopups.confirm(
        this, getString(R.string.are_you_sure_you_want_to_delete, test.examName), R.drawable.ic_sc_trash
    ) {
        deletedId = test.classTestId
        Constant.showLoading(this)
        val request = JsonObject().apply { addProperty("class_test_id", test.classTestId) }
        appViewModel?.isputExamDelete(accessToken, request, this)
    }

    private fun onDeleted(answer: ExamTestDeleteResponse?) {
        Constant.hideLoading(this)
        if (answer?.status != true) {
            EventPopups.failed(this, answer?.message) {}
            return
        }
        HomeworkPopups.success(this, answer.message, { EventPopups.showSign(it, R.drawable.ic_sc_trash) }) {
            showTests(tests.filterNot { it.classTestId == deletedId })
            if (tests.isEmpty()) filter?.let(::show) // for the message of the API
        }
    }

    private companion object {
        const val ALL = "0"
        const val API_DATE = "dd-MM-yyyy"
        const val SHOWN_DATE = "dd MMM yyyy"
    }
}
