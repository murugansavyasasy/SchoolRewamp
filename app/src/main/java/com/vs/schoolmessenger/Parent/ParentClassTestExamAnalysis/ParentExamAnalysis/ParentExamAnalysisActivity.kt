package com.vs.schoolmessenger.Parent.ParentClassTestExamAnalysis.ParentExamAnalysis

import android.view.View
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.ClassTestMark.MarkBarView
import com.vs.schoolmessenger.Parent.ClassTestMark.scoredOf
import com.vs.schoolmessenger.Parent.ClassTestMark.show
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.ExamReview.ApiResponseModel.ExamSummary
import com.vs.schoolmessenger.School.ExamReview.ApiResponseModel.StudentAnalysisData
import com.vs.schoolmessenger.School.ExamReview.ApiResponseModel.StudentAnalysisResponse
import com.vs.schoolmessenger.School.ExamReview.ApiResponseModel.SummaryExamAnalysis
import com.vs.schoolmessenger.School.ExamReview.ApiResponseModel.TrendExamAnalysis
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Chart.OneViewTrendChartView
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.ItemAnalysisFactBinding
import com.vs.schoolmessenger.databinding.ParentExamAnalysisBinding

/** How the child did in one set of class tests. */
class ParentExamAnalysisActivity : BaseActivity<ParentExamAnalysisBinding>() {

    override fun getViewBinding(): ParentExamAnalysisBinding = ParentExamAnalysisBinding.inflate(layoutInflater)

    private var appViewModel: App? = null

    override fun setupViews() {
        super.setupViews()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, getString(R.string.class_set_analysis))
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isExamtestAnalysis?.observe(this, ::onLoaded)
        }
        loadAnalysis()
    }

    private fun loadAnalysis() {
        Constant.showLoading(this)
        // a parent sends no student, the token names the child. The set was picked in ParentSelectExamActivity
        appViewModel?.isExamtestAnalysis(
            SharedPreference.getChildDetails(this)?.access_token.orEmpty(), "",
            Constant.isSelectedAnalysisSetId.orEmpty(), this
        )
    }

    private fun onLoaded(answer: StudentAnalysisResponse?) {
        Constant.hideLoading(this)
        val analysis = answer?.takeIf { it.status }?.data?.firstOrNull()
        binding.lytAnalysis.isVisible = analysis != null
        binding.lytEmpty.root.isVisible = false
        when {
            analysis != null -> showAnalysis(analysis)
            answer == null -> showNothing(getString(R.string.Something_went_wrong_Please_try_again), ::loadAnalysis)
            else -> showNothing(answer.message.takeUnless { it.isNullOrBlank() } ?: getString(R.string.no_data_available))
        }
    }

    private fun showNothing(message: String, onTryAgain: (() -> Unit)? = null) {
        binding.lytEmpty.showSign(message, icon = R.drawable.ic_sc_chart_line_up_duo, onTryAgain = onTryAgain)
    }

    private fun showAnalysis(data: StudentAnalysisData) {
        // Gson leaves a part null when the API does not send it
        val summary: SummaryExamAnalysis? = data.summary
        binding.lytTotal.root.isVisible = summary != null
        summary?.let(::showSummary)
        showTrend(data.trend.orEmpty())
        binding.rvSubjects.adapter = AnalysisSubjectAdapter(data.subjects.orEmpty())
    }

    private fun showSummary(summary: SummaryExamAnalysis) {
        val average = summary.average_total.orEmpty().split("/") // "421/834"
        val bar = MarkBarView.Part(shareOf(summary.average_percentage) ?: 0f, R.color.sc_primary_strong)
        binding.lytTotal.lblScoredLabel.setText(R.string.average_score)
        binding.lytTotal.show(average.first(), average.getOrNull(1), summary.average_percentage, listOf(bar))
        binding.lytFacts.removeAllViews()
        addFact().show(getString(R.string.exams_taken), null, summary.exams_analysed)
        addExam(R.string.best_exam, summary.best_exam, R.color.sc_success)
        addExam(R.string.lowest_exam, summary.worst_exam, R.color.sc_danger)
    }

    private fun addFact() = ItemAnalysisFactBinding.inflate(layoutInflater, binding.lytFacts, true)

    private fun addExam(title: Int, exam: ExamSummary?, @ColorRes color: Int) {
        if (exam == null) return
        addFact().show(getString(title), joinWithLine(listOf(exam.label, exam.total)), exam.percentage, color)
    }

    private fun ItemAnalysisFactBinding.show(
        name: String?, detail: CharSequence?, value: String?, @ColorRes color: Int = R.color.sc_ink
    ) {
        lblName.text = name
        lblDetail.showOrHide(detail)
        lblValue.text = value
        lblValue.setTextColor(ContextCompat.getColor(root.context, color))
    }

    /** One point for each exam. A tap on a point shows its marks below the chart. */
    private fun showTrend(trend: List<TrendExamAnalysis>) {
        binding.lytTrend.isVisible = trend.isNotEmpty()
        if (trend.isEmpty()) return
        val percents = trend.map { exam -> shareOf(exam.percentage)?.let { it * 100 } }
        val line = OneViewTrendChartView.Line(percents, ContextCompat.getColor(this, R.color.sc_primary_strong))
        // a long line of exams scrolls sideways, so that each name keeps its room
        binding.lytChart.minimumWidth = trend.size * resources.getDimensionPixelSize(R.dimen.seventy_two)
        binding.chartTrend.setData(trend.map { it.exam_name.orEmpty() }, listOf(line), trend.lastIndex)
        binding.chartTrend.onExamSelected = { showExam(trend[it]) }
        showExam(trend.last())
        binding.scrollTrend.post { binding.scrollTrend.fullScroll(View.FOCUS_RIGHT) }
    }

    private fun showExam(exam: TrendExamAnalysis) {
        binding.lytPickedExam.show(exam.exam_name, scoredOf(exam.total, exam.max), exam.percentage)
    }

    /** "51.93%" as a part of one */
    private fun shareOf(percentage: String?): Float? =
        percentage?.trim()?.removeSuffix("%")?.toFloatOrNull()?.let { it / 100 }
}
