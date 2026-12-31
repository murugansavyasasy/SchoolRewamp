package com.vs.schoolmessenger.School.ClassTest.Report

import android.content.Intent
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.ClassTest.Class.Models.ClassTestItem
import com.vs.schoolmessenger.School.ClassTest.Class.Models.TestEntry
import com.vs.schoolmessenger.School.ClassTest.ClassTestCardAdapter
import com.vs.schoolmessenger.School.ClassTest.Report.DeleteClassTestExamModel.DeleteClassTestResponse
import com.vs.schoolmessenger.School.ClassTest.Report.Model.ActivityModeldata
import com.vs.schoolmessenger.School.ClassTest.Report.Model.ExamlistModelResponse
import com.vs.schoolmessenger.School.ClassTest.Report.Model.SubjectModeldata
import com.vs.schoolmessenger.School.ClassTest.UploadMarks.ClassUploadMarks
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.ExamMarksEnterBinding

/** What is tested in one section of a created class test. Its button opens the marks of the students. */
class ExamMarksEnterActivity : BaseActivity<ExamMarksEnterBinding>() {

    override fun getViewBinding(): ExamMarksEnterBinding = ExamMarksEnterBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var items = emptyList<ClassTestItem>()
    private val cardAdapter = ClassTestCardAdapter { _, test -> askToDelete(test) }

    private val accessToken: String
        get() = SharedPreference.getStaffDetails(this)?.access_token.orEmpty()

    override fun setupViews() {
        super.setupViews()
        showParentHeader(
            binding.toolbarLayout, binding.statusBarBackground, getString(R.string.view_test_enter_marks), isParent = false
        )
        binding.lblTestName.text = Constant.isExamName
        binding.rvSubjects.adapter = cardAdapter
        binding.btnEnterMarks.setOnClickListener { openMarks() }

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isputClassTestDelete?.observe(this, ::onDeleted)
            it.isgetExamreportdetails?.observe(this, ::onLoaded)
        }
        // the test and section were tapped in ExamReportActivity
        showSubjects(Constant.isExamReportSubjects.orEmpty())
    }

    private fun showSubjects(subjects: List<SubjectModeldata>) {
        items = subjects.map { subject ->
            ClassTestItem(
                subjectId = subject.subjectId, subjectName = subject.subjectName,
                sectionId = Constant.isSelectedSectionId,
                sectionLabel = getString(R.string.section, Constant.isSelectedSectionName),
                tests = subject.activities.orEmpty().map(::toEntry).toMutableList()
            )
        }
        cardAdapter.show(items)
        binding.scrollTest.isVisible = items.isNotEmpty()
        binding.btnEnterMarks.isEnabled = items.isNotEmpty()
        binding.lytEmpty.root.isVisible = false
        if (items.isEmpty()) {
            binding.lytEmpty.showSign(getString(R.string.no_subjects_found_for_this_section), icon = R.drawable.ic_sc_exam_duo)
        }
    }

    private fun toEntry(activity: ActivityModeldata) = TestEntry(
        examName = activity.activityName.orEmpty(), testDate = activity.examDate.orEmpty(),
        session = activity.session.orEmpty(), maxMarks = activity.maxMark.orEmpty(), minMarks = activity.minMark.orEmpty(),
        syllabus = activity.syllabus.orEmpty(), classTestSubjectId = activity.classTestSubjectId, canDelete = activity.candelete
    )

    private fun openMarks() {
        val activityIds = items.flatMap { it.tests }.mapNotNull { it.classTestSubjectId }.filter { it.isNotBlank() }
        startActivity(
            Intent(this, ClassUploadMarks::class.java)
                .putExtra(Constant.CLASS_TEST_ID, Constant.isSelectedClassTestId)
                .putExtra(Constant.SECTION_ID, Constant.isSelectedSectionId)
                .putExtra(Constant.CLASS_TEST_SUBJECT_ID, activityIds.joinToString(","))
                .putExtra(ClassUploadMarks.TEST_NAME, binding.lblTestName.text.toString())
        )
    }

    // ------------------------------------------------------------- delete an activity

    private fun askToDelete(test: TestEntry) = EventPopups.confirm(
        this, R.string.are_you_sure_you_want_to_delete_this_activity, R.drawable.ic_sc_trash
    ) {
        Constant.showLoading(this)
        val request = JsonObject().apply { addProperty("class_test_subject_id", test.classTestSubjectId) }
        appViewModel?.isputClassTestDelete(accessToken, request, this)
    }

    private fun onDeleted(answer: DeleteClassTestResponse?) {
        Constant.hideLoading(this)
        if (answer?.status != true) {
            EventPopups.failed(this, answer?.message) {}
            return
        }
        val wasLast = items.sumOf { it.tests.size } <= 1
        HomeworkPopups.success(this, answer.message, { EventPopups.showSign(it, R.drawable.ic_sc_trash) }) {
            if (wasLast) onBackPressed() else loadTest()
        }
    }

    private fun loadTest() {
        Constant.showLoading(this)
        appViewModel?.isgetExamreportdetails(
            accessToken, Constant.isSelectedClassTestId, ANY_DATE, Constant.isUploadMarksSelectedAcademicID, this
        )
    }

    private fun onLoaded(answer: ExamlistModelResponse?) {
        Constant.hideLoading(this)
        if (answer == null) {
            binding.scrollTest.isVisible = false
            binding.btnEnterMarks.isEnabled = false
            binding.lytEmpty.showSign(
                getString(R.string.something_went_wrong_please_try_again_later), icon = R.drawable.ic_sc_exam_duo,
                onTryAgain = ::loadTest
            )
            return
        }
        val section = answer.data.orEmpty().firstOrNull { it.classTestId == Constant.isSelectedClassTestId }
            ?.sections?.firstOrNull { it.sectionId == Constant.isSelectedSectionId }
        Constant.isExamReportSubjects = section?.subjects
        showSubjects(section?.subjects.orEmpty())
    }

    private companion object {
        const val ANY_DATE = "0"
    }
}
