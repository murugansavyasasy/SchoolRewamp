package com.vs.schoolmessenger.Parent.ClassTestMark.Activity

import android.content.Intent
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.ClassTestMark.Adapter.ClassTestAdapter
import com.vs.schoolmessenger.Parent.ClassTestMark.DataClass.ClassTestData
import com.vs.schoolmessenger.Parent.ClassTestMark.DataClass.ClassTestResponse
import com.vs.schoolmessenger.Parent.ParentClassTestExamAnalysis.ParentExamselection.ParentSelectExamActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.ClasstestViewmarkBinding

/** The class tests of the child, with their subjects and activities. */
class ClassTest : BaseActivity<ClasstestViewmarkBinding>() {

    override fun getViewBinding(): ClasstestViewmarkBinding = ClasstestViewmarkBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var tests = emptyList<ClassTestData>()

    private val testAdapter = ClassTestAdapter(::openMarks)

    override fun setupViews() {
        super.setupViews()
        if (intent.getBooleanExtra(Constant.fromNotification, false)) openedFromNotification()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, Constant.isSelectedMenuName)
        keepContentAboveKeyboard()
        setupSearch()
        binding.rvClassTests.adapter = testAdapter
        binding.lblAnalysis.showStartIcon(R.drawable.ic_sc_lw_chart_up, R.color.white, R.dimen.twenty)
        binding.btnAnalysis.setOnClickListener {
            startActivity(Intent(this, ParentSelectExamActivity::class.java))
        }

        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isClassTestResponsel?.observe(this, ::onLoaded)
        }
        loadTests()
    }

    /** The child of the notification becomes the chosen child. */
    private fun openedFromNotification() {
        Constant.isParentChoose = true
        val childId = intent.getStringExtra(Constant.receiverid)
        SharedPreference.getUserDetails(this)?.child_details?.find { it.child_id == childId }
            ?.let { SharedPreference.putChildDetails(this, it) }
        intent.getStringExtra(Constant.menu_name)?.let { Constant.isSelectedMenuName = it }
    }

    private fun setupSearch() {
        val button = binding.toolbarLayout.imgSearchToolBar
        button.contentDescription = getString(R.string.sc_ct_search)
        binding.search.openWith(button)
        binding.search.edtSearch.setHint(R.string.sc_ct_search)
        binding.search.edtSearch.doAfterTextChanged { if (tests.isNotEmpty()) showTests() }
    }

    private fun loadTests() {
        Constant.showLoading(this)
        appViewModel?.isClassTestStudent(accessToken, this)
    }

    private fun onLoaded(answer: ClassTestResponse?) {
        Constant.hideLoading(this)
        tests = answer?.takeIf { it.status }?.data.orEmpty()
        binding.toolbarLayout.imgSearchToolBar.isVisible = tests.isNotEmpty()
        when {
            tests.isNotEmpty() -> showTests()
            answer == null -> showNothing(getString(R.string.Something_went_wrong_Please_try_again), ::loadTests)
            else -> showNothing(answer.message.takeUnless { it.isNullOrBlank() } ?: getString(R.string.no_data_available))
        }
    }

    private fun showNothing(message: String, onTryAgain: (() -> Unit)? = null) {
        binding.search.root.isVisible = false
        binding.rvClassTests.isVisible = false
        binding.lytEmpty.showSign(message, icon = R.drawable.ic_sc_exam_duo, onTryAgain = onTryAgain)
    }

    /** The tests that fit every word of the search. */
    private fun showTests() {
        val words = binding.search.edtSearch.text.trim().split(Regex("\\s+"))
        val found = tests.filter { test ->
            val texts = listOf(test.examName) + test.subjects.orEmpty().flatMap { subject ->
                listOf(subject.subjectName) + subject.activities.orEmpty().map { it.activityName }
            }
            words.all { word -> texts.any { it.orEmpty().contains(word, ignoreCase = true) } }
        }
        testAdapter.show(found)
        binding.rvClassTests.isVisible = found.isNotEmpty()
        binding.lytEmpty.root.isVisible = false
        if (found.isEmpty()) {
            binding.lytEmpty.showSign(getString(R.string.sc_ct_not_found), getString(R.string.sc_ct_not_found_help))
        }
    }

    private fun openMarks(test: ClassTestData) {
        startActivity(
            Intent(this, MarksReportActivity::class.java)
                .putExtra(MarksReportActivity.EXTRA_CLASS_TEST_ID, test.classTestId)
        )
    }
}
