package com.vs.schoolmessenger.Parent.ParentClassTestExamAnalysis.ParentExamselection

import android.content.Intent
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.ParentClassTestExamAnalysis.ParentExamAnalysis.ParentExamAnalysisActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.ExamReview.AnalysisSetResponseModel.AnalysisSetsResponse
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.ParentSelectExamReviewBinding

/** The sets of class tests that can be analysed. One is picked, then View Analysis opens it. */
class ParentSelectExamActivity : BaseActivity<ParentSelectExamReviewBinding>() {

    override fun getViewBinding(): ParentSelectExamReviewBinding = ParentSelectExamReviewBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var pickedSetId: String? = null

    private val setAdapter = ParentAnalysisSetAdapter { picked ->
        pickedSetId = picked.id
        binding.btnViewAnalysis.isEnabled = true
    }

    override fun setupViews() {
        super.setupViews()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, getString(R.string.class_set_analysis))
        binding.rcExamList.adapter = setAdapter
        binding.lytBottomBar.stackOnLargeText()
        binding.btnBack.setOnClickListener { onBackPressed() }
        binding.btnViewAnalysis.isEnabled = false
        binding.btnViewAnalysis.setOnClickListener {
            Constant.isSelectedAnalysisSetId = pickedSetId
            startActivity(Intent(this, ParentExamAnalysisActivity::class.java))
        }

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isExamtestAnalysisSets?.observe(this, ::onLoaded)
        }
        loadSets()
    }

    private fun loadSets() {
        Constant.showLoading(this)
        // a parent sends no class and section, the token names the child
        appViewModel?.isExamtestAnalysisSets(
            SharedPreference.getChildDetails(this)?.access_token.orEmpty(), "", "", this
        )
    }

    private fun onLoaded(answer: AnalysisSetsResponse?) {
        Constant.hideLoading(this)
        val sets = answer?.takeIf { it.status }?.data.orEmpty()
        setAdapter.show(sets)
        binding.lytSets.isVisible = sets.isNotEmpty()
        binding.lytEmpty.root.isVisible = false
        binding.lytNoSets.isVisible = answer != null && sets.isEmpty()
        binding.lblNoSets.text = answer?.message.takeUnless { it.isNullOrBlank() }
            ?: getString(R.string.no_exam_sets_are_available_for_this_student_yet)
        if (answer == null) {
            binding.lytEmpty.showSign(
                getString(R.string.Something_went_wrong_Please_try_again), icon = R.drawable.ic_sc_chart_line_up_duo,
                onTryAgain = ::loadSets
            )
        }
    }
}
