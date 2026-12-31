package com.vs.schoolmessenger.School.ClassTest.Review

import android.content.Intent
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.ClassTest.Class.Models.ClassTestItem
import com.vs.schoolmessenger.School.ClassTest.Class.Models.TestEntry
import com.vs.schoolmessenger.School.ClassTest.ClassTestCardAdapter
import com.vs.schoolmessenger.School.ClassTest.ClassTestStep
import com.vs.schoolmessenger.School.ClassTest.ClassTestStepActivity
import com.vs.schoolmessenger.School.ClassTest.Review.Model.CreateClassTestResponse
import com.vs.schoolmessenger.School.ClassTest.Standard.StandardActivity
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.Utils.Constant

/** Step 5: everything that was typed, then the test is created. */
class ReviewActivity : ClassTestStepActivity() {

    override val step = ClassTestStep.REVIEW
    override val helpText get() = getString(R.string.almost_done_confirm_your_entries)

    private var appViewModel: App? = null
    private var testName = ""
    private var items = emptyList<ClassTestItem>()
    private val cardAdapter = ClassTestCardAdapter(::remove)

    override fun setupViews() {
        super.setupViews()
        // typed in ClassActivity. Kept here, because the pages behind the links use the same Constant values
        testName = Constant.isExamName
        items = Constant.isClassTestItems.orEmpty()
        binding.lblTestName.showOrHide(testName)
        binding.btnContinue.setText(R.string.create_test)
        binding.rvStep.adapter = cardAdapter
        cardAdapter.show(items)
        if (items.isEmpty()) showNothing(getString(R.string.no_test_data_found)) else showCanCreate()

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isCreateClasstest?.observe(this, ::onCreated)
        }
    }

    private fun remove(item: ClassTestItem, test: TestEntry) {
        item.tests.removeAll { it === test }
        cardAdapter.notifyItemChanged(items.indexOf(item))
        showCanCreate()
    }

    private fun showCanCreate() {
        binding.btnContinue.isEnabled = items.isNotEmpty() && items.all { it.tests.isNotEmpty() }
    }

    override fun onContinue() {
        val count = items.sumOf { it.tests.size }
        val question = getString(
            R.string.you_re_about_to_create_this_action_cannot_be_undone_do_you_want_to_continue,
            count, getString(R.string.activity)
        )
        EventPopups.confirm(this, question, R.drawable.ic_sc_exam_duo, ::createTest)
    }

    private fun createTest() {
        val tests = JsonArray()
        items.forEach { subject -> subject.tests.forEach { tests.add(asJson(subject, it)) } }
        binding.btnContinue.isEnabled = false
        Constant.showLoading(this)
        appViewModel?.isCreateClasstest(accessToken, tests, this)
    }

    private fun asJson(subject: ClassTestItem, test: TestEntry) = JsonObject().apply {
        addProperty("exam_name", testName)
        addProperty("section_id", subject.sectionId)
        addProperty("subject_id", subject.subjectId)
        addProperty("date", test.testDate.replace("/", "-"))
        addProperty("session", test.session)
        addProperty("activity_name", test.examName)
        addProperty("max_mark", test.maxMarks.toIntOrNull() ?: 0)
        addProperty("min_mark", test.minMarks.toIntOrNull() ?: 0)
        addProperty("syllabus", test.syllabus)
    }

    private fun onCreated(answer: CreateClassTestResponse?) {
        Constant.hideLoading(this)
        showCanCreate()
        if (answer?.status == true) {
            Constant.clearClassTestFlowData()
            HomeworkPopups.success(this, answer.message, { EventPopups.showSign(it, R.drawable.ic_sc_exam_duo) }, ::startOver)
        } else {
            EventPopups.failed(this, answer?.let { it.message ?: getString(R.string.create_failed_try_again_later) }) {}
        }
    }

    private fun startOver() {
        startActivity(
            Intent(this, StandardActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        finish()
    }
}
