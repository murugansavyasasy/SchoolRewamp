package com.vs.schoolmessenger.Parent.ClassTestMark.Activity

import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.ClassTestMark.Adapter.MarksReportAdapter
import com.vs.schoolmessenger.Parent.ClassTestMark.DataClass.ClassTestMarkResponse
import com.vs.schoolmessenger.Parent.ClassTestMark.DataClass.MarkData
import com.vs.schoolmessenger.Parent.ClassTestMark.MarkBarView
import com.vs.schoolmessenger.Parent.ClassTestMark.shareOf
import com.vs.schoolmessenger.Parent.ClassTestMark.show
import com.vs.schoolmessenger.Parent.ClassTestMark.toMark
import com.vs.schoolmessenger.Parent.ClassTestMark.toTestMark
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.MarkReportBinding

/** The marks of the child in one class test. */
class MarksReportActivity : BaseActivity<MarkReportBinding>() {

    override fun getViewBinding(): MarkReportBinding = MarkReportBinding.inflate(layoutInflater)

    private var appViewModel: App? = null

    override fun setupViews() {
        super.setupViews()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, getString(R.string.class_tests))
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isViewClassTestResponsel?.observe(this, ::onLoaded)
        }
        loadMarks()
    }

    private fun loadMarks() {
        Constant.showLoading(this)
        appViewModel?.isViewClassTestStudent(
            SharedPreference.getChildDetails(this)?.access_token.orEmpty(),
            intent.getStringExtra(EXTRA_CLASS_TEST_ID).orEmpty(), // the test chosen in ClassTest
            this
        )
    }

    private fun onLoaded(answer: ClassTestMarkResponse?) {
        Constant.hideLoading(this)
        val marks = answer?.takeIf { it.status }?.data?.firstOrNull()
        binding.lytMarks.isVisible = marks != null
        binding.lytEmpty.root.isVisible = false
        when {
            marks != null -> showMarks(marks)
            answer == null -> binding.lytEmpty.showSign(
                getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::loadMarks
            )
            else -> binding.lytEmpty.showSign(
                answer.message.takeUnless { it.isNullOrBlank() } ?: getString(R.string.no_data_available),
                icon = R.drawable.ic_sc_exam_duo
            )
        }
    }

    private fun showMarks(data: MarkData) {
        val marks = data.subjects.orEmpty().flatMap { it.activities.orEmpty() }.map { it.toTestMark() }
        val parts = if (marks.size <= MOST_PARTS) marks.map { MarkBarView.Part(it.share, it.color) } else {
            val share = shareOf(data.overallStudentMarks.toMark(), data.overallMarks.toMark())
            listOf(MarkBarView.Part(share, R.color.sc_primary_strong))
        }
        binding.lytTotal.show(data.overallStudentMarks, data.overallMarks, data.overallPercentage, parts)
        if (marks.isNotEmpty() && marks.all { it.isPass }) {
            binding.lytTotal.lblPercentage.setTextColor(ContextCompat.getColor(this, R.color.sc_success))
        }
        binding.rvMarkSubjects.adapter = MarksReportAdapter(data.subjects.orEmpty())
    }

    companion object {
        const val EXTRA_CLASS_TEST_ID = "EXAM_ID"
        private const val MOST_PARTS = 20 // more activities are too small to tell apart
    }
}
