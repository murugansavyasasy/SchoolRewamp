package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Reports

import android.content.Intent
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.flexbox.FlexboxLayout
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewEmptyState
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Exam.OneViewExamCardAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Exam.OneViewSubjectAnalysisAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Chart.OneViewSubjectBarsView
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Chart.OneViewTrendChartView
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Exam.OneViewExamAnalyticsData
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Exam.OneViewExamCardItem
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Exam.OneViewSubjectAverage
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewExamBinder
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewExamFormat
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.ItemOneViewRankSubjectBinding
import com.vs.schoolmessenger.databinding.ItemOneViewTrendPillBinding
import com.vs.schoolmessenger.databinding.StudentOneViewExamBinding

/**
 * Student One View → Exam. One API (reporting URL, access token, student_id + academic_year_id):
 * GET api/student-one-view-report/exam-analytics.
 *
 * Two tabs on the same data (no extra call when switching):
 *  - Overview: latest exam, 4 stats, score-trend chart (tap an exam to compare), exam + term cards
 *  - Subjects: strongest / needs attention / improving, subjects-across-exams bars, subject analysis
 * Tapping an exam card opens [StudentOneViewExamDetail] with that exam's data.
 */
class StudentOneViewExam : BaseActivity<StudentOneViewExamBinding>() {

    companion object {
        const val EXTRA_STUDENT_ID = "student_id"
        const val EXTRA_ACADEMIC_YEAR_ID = "academic_year_id"
        const val EXTRA_SUBTITLE = "student_subtitle"   // "Name · Class – Section"
        const val EXTRA_STUDENT_NAME = "student_name"   // for the detail screen subtitle
    }

    override fun getViewBinding(): StudentOneViewExamBinding {
        return StudentOneViewExamBinding.inflate(layoutInflater)
    }

    private var appViewModel: App? = null
    private var isAccessToken: String = ""
    private var studentId = -1
    private var academicYearId = -1
    private var studentName = ""

    private var analytics: OneViewExamAnalyticsData? = null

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
        studentName = intent.getStringExtra(EXTRA_STUDENT_NAME).orEmpty()

        // Toolbar: "Exam" + "Name · Class – Section"
        binding.toolbarLayout.lblParentToolBar.text = getString(R.string.one_view_exam)
        val subtitle = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
        binding.toolbarLayout.lblSchoolName.text = subtitle
        binding.toolbarLayout.lblSchoolName.visibility =
            if (subtitle.isBlank()) View.GONE else View.VISIBLE
        binding.toolbarLayout.imgBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.rcyExams.layoutManager = LinearLayoutManager(this)
        binding.rcyTerms.layoutManager = LinearLayoutManager(this)
        binding.rcySubjectAnalysis.layoutManager = LinearLayoutManager(this)

        binding.tabOverview.setOnClickListener { selectTab(overview = true) }
        binding.tabSubjects.setOnClickListener { selectTab(overview = false) }

        appViewModel!!.oneViewExamAnalytics?.observe(this) { response ->
            Constant.hideLoading(this)
            val data = response?.data?.firstOrNull()
            when {
                response == null ->
                    showError(getString(R.string.something_went_wrong_please_try_again_later))

                !response.status || data == null ->
                    showError(response.message ?: getString(R.string.no_data_found))

                data.exams.isNullOrEmpty() ->
                    showError(getString(R.string.one_view_exam_no_exams))

                else -> bindAnalytics(data)
            }
        }

        if (studentId == -1 || academicYearId == -1) {
            showError(getString(R.string.something_went_wrong_please_try_again_later))
            return
        }
        Constant.showLoading(this)
        appViewModel!!.getOneViewExamAnalytics(isAccessToken, studentId, academicYearId, this)
    }

    private fun bindAnalytics(data: OneViewExamAnalyticsData) {
        analytics = data
        binding.lytNoData.visibility = View.GONE
        binding.svContent.visibility = View.VISIBLE
        bindLatest(data)
        bindStats(data)
        bindScoreTrend(data)
        bindExamAndTermCards(data)
        bindStrengths(data)
        bindSubjectBars(data)
        bindSubjectAnalysis(data)
        selectTab(overview = true)
    }

    // ---------------------------------------------------------------- tabs

    private fun selectTab(overview: Boolean) {
        binding.lytOverview.visibility = if (overview) View.VISIBLE else View.GONE
        binding.lytSubjects.visibility = if (overview) View.GONE else View.VISIBLE
        styleTab(binding.tabOverview, overview)
        styleTab(binding.tabSubjects, !overview)
    }

    private fun styleTab(tab: android.widget.TextView, selected: Boolean) {
        if (selected) {
            tab.setBackgroundResource(R.drawable.bg_one_view_segment_selected)
            tab.elevation = resources.displayMetrics.density
        } else {
            tab.background = null
            tab.elevation = 0f
        }
        tab.setTextColor(
            ContextCompat.getColor(this, if (selected) R.color.one_view_text else R.color.one_view_text_secondary)
        )
    }

    // ---------------------------------------------------------------- overview

    private fun bindLatest(data: OneViewExamAnalyticsData) {
        val summary = data.summary
        val latest = data.exams.orEmpty().lastOrNull()

        binding.lblLatestName.text = getString(
            R.string.one_view_exam_latest,
            summary?.latest_exam_name?.takeIf { it.isNotBlank() } ?: latest?.exam_name.orEmpty()
        )
        binding.lblLatestTerm.text = latest?.term_name.orEmpty()
        binding.lblLatestPercent.text = pct(summary?.latest_percentage ?: latest?.percentage)
        val grade = summary?.latest_grade?.takeIf { it.isNotBlank() } ?: latest?.grade.orEmpty()
        binding.lblLatestGrade.text = grade
        binding.lblLatestGrade.visibility = if (grade.isBlank()) View.GONE else View.VISIBLE
        OneViewExamBinder.bindResultPill(binding.pillLatestResult, latest?.result)

        // "Rank 1 of 43 · Class average 75.9%"
        val parts = mutableListOf<String>()
        if (!latest?.rank.isNullOrBlank()) {
            parts.add(getString(R.string.one_view_exam_rank_of, latest?.rank?.trim(), latest?.rank_out_of.orDash()))
        }
        val classAverage = summary?.latest_class_average?.takeIf { it.isNotBlank() } ?: latest?.class_average
        if (!classAverage.isNullOrBlank()) {
            parts.add(getString(R.string.one_view_exam_class_average_line, classAverage.trim()))
        }
        binding.lblLatestLine.text = parts.joinToString(", ")
        binding.lblLatestLine.visibility = if (parts.isEmpty()) View.GONE else View.VISIBLE
    }

    private fun bindStats(data: OneViewExamAnalyticsData) {
        val s = data.summary
        val exams = data.exams.orEmpty()

        // Average score
        binding.lblStatAverage.text = pct(s?.average_percentage)
        binding.lblStatAverageNote.text = getString(
            R.string.one_view_exam_average_note,
            s?.exams_taken?.takeIf { it.isNotBlank() } ?: exams.size.toString(),
            s?.passed.orDash()
        )

        // Best rank
        if (!s?.best_rank.isNullOrBlank()) {
            binding.lblStatBestRank.text =
                getString(R.string.one_view_exam_x_of_y, s?.best_rank?.trim(), s?.best_rank_out_of.orDash())
            binding.lblStatBestRankNote.text =
                getString(R.string.one_view_exam_in_exam, s?.best_rank_exam_name.orDash())
        } else {
            binding.lblStatBestRank.text = getString(R.string.one_view_empty_value)
            binding.lblStatBestRankNote.text = getString(R.string.one_view_exam_no_rank)
        }

        // Vs class average
        binding.lblStatVsClass.text = OneViewExamFormat.signed(s?.vs_class_average).ifBlank { "—" }
        binding.lblStatVsClassNote.text = getString(
            if (OneViewExamFormat.isNegative(s?.vs_class_average)) R.string.one_view_exam_points_behind
            else R.string.one_view_exam_points_ahead
        )

        // Trend (summary: improving / steady / declining)
        val trend = OneViewExamFormat.trendOf(s?.trend)
        val (icon, colorRes, label) = when (trend) {
            OneViewExamFormat.Trend.UP ->
                Triple(R.drawable.ic_one_view_trend_up, R.color.one_view_approved_text, R.string.one_view_exam_improving)
            OneViewExamFormat.Trend.DOWN ->
                Triple(R.drawable.ic_one_view_trend_down, R.color.one_view_rejected_text, R.string.one_view_exam_declining)
            OneViewExamFormat.Trend.STEADY ->
                Triple(R.drawable.ic_one_view_trend_steady, R.color.one_view_text, R.string.one_view_exam_steady)
        }
        val color = ContextCompat.getColor(this, colorRes)
        binding.imgStatTrend.setImageResource(icon)
        ImageViewCompat.setImageTintList(binding.imgStatTrend, ColorStateList.valueOf(color))
        binding.lblStatTrend.text = getString(label)
        binding.lblStatTrend.setTextColor(color)
        val firstExam = exams.firstOrNull()?.exam_name.orEmpty()
        binding.lblStatTrendNote.text =
            getString(R.string.one_view_exam_pts_since, OneViewExamFormat.signed(s?.trend_delta), firstExam)
    }

    private fun bindScoreTrend(data: OneViewExamAnalyticsData) {
        val chart = data.charts?.exam_trend
        val labels = chart?.labels.orEmpty()
        val series = chart?.series.orEmpty()
        if (labels.isEmpty() || series.isEmpty()) {
            binding.cardScoreTrend.visibility = View.GONE
            OneViewEmptyState.show(binding.emptyScoreTrend, R.drawable.ic_sr_exam,
                getString(R.string.one_view_exam_score_trend), getString(R.string.one_view_exam_no_exams))
            return
        }
        OneViewEmptyState.hide(binding.emptyScoreTrend)
        binding.cardScoreTrend.visibility = View.VISIBLE

        // series order from the API: Student, Class average, Class highest
        val colors = listOf(R.color.sc_primary_strong, R.color.one_view_orange, R.color.one_view_green)
        val lines = series.take(3).mapIndexed { i, s ->
            OneViewTrendChartView.Line(
                values = labels.indices.map { idx -> OneViewExamFormat.valueOrNull(s.data?.getOrNull(idx)) },
                color = ContextCompat.getColor(this, colors[i])
            )
        }
        val selected = labels.size - 1    // latest exam selected first (design)
        binding.chartScoreTrend.setData(labels, lines, selected)
        binding.chartScoreTrend.onExamSelected = { index -> bindReadout(data, index) }
        bindReadout(data, selected)
    }

    // Readout under the chart for the selected exam column.
    private fun bindReadout(data: OneViewExamAnalyticsData, index: Int) {
        val chart = data.charts?.exam_trend ?: return
        val name = chart.labels?.getOrNull(index).orEmpty()
        val term = data.exams?.getOrNull(index)?.term_name.orEmpty()
        binding.lblReadName.text = if (term.isBlank()) name else "$name, $term"
        val series = chart.series.orEmpty()
        binding.lblReadYou.text = pct(series.getOrNull(0)?.data?.getOrNull(index))
        binding.lblReadAverage.text = pct(series.getOrNull(1)?.data?.getOrNull(index))
        binding.lblReadHighest.text = pct(series.getOrNull(2)?.data?.getOrNull(index))
    }

    private fun bindExamAndTermCards(data: OneViewExamAnalyticsData) {
        val exams = data.exams.orEmpty()
        // Latest exam first (design), keeping each card's index into data.exams for the detail screen.
        val examCards = exams.mapIndexed { index, x ->
            OneViewExamCardItem(
                name = x.exam_name.orEmpty(),
                term = x.term_name.orEmpty(),
                percent = pct(x.percentage),
                grade = x.grade.orEmpty(),
                rank = rankText(x.rank, x.rank_out_of),
                result = x.result,
                line = cardLine(x.total_obtained, x.total_max, x.class_average, x.class_highest),
                examIndex = index
            )
        }.reversed()
        binding.rcyExams.adapter = OneViewExamCardAdapter(examCards) { index -> openExamDetail(index) }

        val termCards = data.terms.orEmpty().map { t ->
            OneViewExamCardItem(
                name = t.term_name.orEmpty(),
                term = "",
                percent = pct(t.percentage),
                grade = t.grade.orEmpty(),
                rank = rankText(t.rank, t.rank_out_of),
                result = t.result,
                line = cardLine(t.total_obtained, t.total_max, t.class_average, t.class_highest),
                examIndex = null
            )
        }
        binding.rcyTerms.adapter = OneViewExamCardAdapter(termCards)
        val hasTerms = termCards.isNotEmpty()
        binding.lblTermsHeader.visibility = if (hasTerms) View.VISIBLE else View.GONE
        binding.rcyTerms.visibility = if (hasTerms) View.VISIBLE else View.GONE
    }

    private fun openExamDetail(examIndex: Int) {
        val exam = analytics?.exams?.getOrNull(examIndex) ?: return
        val intent = Intent(this, StudentOneViewExamDetail::class.java)
        intent.putExtra(StudentOneViewExamDetail.EXTRA_EXAM_JSON, Gson().toJson(exam))
        intent.putExtra(StudentOneViewExamDetail.EXTRA_STUDENT_NAME, studentName)
        startActivity(intent)
    }

    // ---------------------------------------------------------------- subjects tab

    private fun bindStrengths(data: OneViewExamAnalyticsData) {
        val strongest = data.strongest_subjects.orEmpty()
        val weakest = data.weakest_subjects.orEmpty()
        fillRankList(binding.lytStrongest, strongest, attention = false)
        fillRankList(binding.lytWeakest, weakest, attention = true)
        binding.lytStrongestSection.visibility = if (strongest.isEmpty()) View.GONE else View.VISIBLE
        binding.lytWeakestSection.visibility = if (weakest.isEmpty()) View.GONE else View.VISIBLE

        val improving = data.improving_subjects.orEmpty().filter { it.isNotBlank() }
        val declining = data.declining_subjects.orEmpty().filter { it.isNotBlank() }
        fillTrendChips(binding.flexImproving, improving, OneViewExamFormat.Trend.UP)
        fillTrendChips(binding.flexDeclining, declining, OneViewExamFormat.Trend.DOWN)
        binding.flexImproving.visibility = if (improving.isEmpty()) View.GONE else View.VISIBLE
        binding.flexDeclining.visibility = if (declining.isEmpty()) View.GONE else View.VISIBLE
        binding.lblNoDeclining.visibility = if (declining.isEmpty()) View.VISIBLE else View.GONE
    }

    private fun fillRankList(container: ViewGroup, items: List<OneViewSubjectAverage>, attention: Boolean) {
        container.removeAllViews()
        val inflater = LayoutInflater.from(this)
        items.forEachIndexed { index, item ->
            val row = ItemOneViewRankSubjectBinding.inflate(inflater, container, false)
            row.lytRankCircle.setBackgroundResource(
                if (attention) R.drawable.bg_one_view_circle_orange else R.drawable.bg_one_view_circle_blue
            )
            row.lblRankNumber.visibility = if (attention) View.GONE else View.VISIBLE
            row.imgAttention.visibility = if (attention) View.VISIBLE else View.GONE
            row.lblRankNumber.text = (index + 1).toString()
            row.lblRankSubject.text = item.subject_name.orEmpty()
            row.lblRankAverage.text = pct(item.average)
            container.addView(row.root)
        }
    }

    private fun fillTrendChips(flex: FlexboxLayout, names: List<String>, trend: OneViewExamFormat.Trend) {
        flex.removeAllViews()
        val inflater = LayoutInflater.from(this)
        val gap = (6 * resources.displayMetrics.density).toInt()
        names.forEach { name ->
            val chip = ItemOneViewTrendPillBinding.inflate(inflater, flex, false)
            OneViewExamBinder.bindTrendPill(chip, trend, name)
            val params = FlexboxLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(0, 0, gap, gap) }
            flex.addView(chip.root, params)
        }
    }

    private fun bindSubjectBars(data: OneViewExamAnalyticsData) {
        val chart = data.charts?.subject_by_exam
        val labels = chart?.labels.orEmpty()
        val series = chart?.series.orEmpty()
        if (labels.isEmpty() || series.isEmpty()) {
            binding.cardSubjectsAcross.visibility = View.GONE
            OneViewEmptyState.show(binding.emptySubjectsAcross, R.drawable.ic_sr_exam,
                getString(R.string.one_view_exam_subjects_across), getString(R.string.one_view_exam_no_exams))
            return
        }
        OneViewEmptyState.hide(binding.emptySubjectsAcross)
        binding.cardSubjectsAcross.visibility = View.VISIBLE

        // Older = first exam series, latest = last (design); one exam → only the latest bar.
        val latest = series.last()
        val older = if (series.size > 1) series.first() else null
        binding.lblLegendLatest.text = latest.name.orEmpty()
        binding.lblLegendOlder.text = older?.name.orEmpty()
        binding.viewLegendOlder.visibility = if (older == null) View.GONE else View.VISIBLE
        binding.lblLegendOlder.visibility = if (older == null) View.GONE else View.VISIBLE

        val rows = labels.mapIndexed { i, name ->
            val latestRaw = latest.data?.getOrNull(i)
            OneViewSubjectBarsView.Row(
                name = name,
                older = OneViewExamFormat.valueOrNull(older?.data?.getOrNull(i)),
                latest = OneViewExamFormat.valueOrNull(latestRaw),
                latestLabel = latestRaw?.trim()?.takeIf { it.isNotEmpty() } ?: "—"
            )
        }
        binding.chartSubjectBars.setData(rows, showOlder = older != null)
    }

    private fun bindSubjectAnalysis(data: OneViewExamAnalyticsData) {
        val items = data.subject_analysis.orEmpty()
        binding.rcySubjectAnalysis.adapter = OneViewSubjectAnalysisAdapter(items)
        val visible = if (items.isEmpty()) View.GONE else View.VISIBLE
        binding.lblAnalysisHeader.visibility = visible
        binding.cardSubjectAnalysis.visibility = visible
        OneViewEmptyState.toggle(binding.emptySubjectAnalysis, items.isEmpty(), R.drawable.ic_sr_exam,
            getString(R.string.one_view_exam_subject_analysis), getString(R.string.one_view_exam_no_exams))
    }

    // ---------------------------------------------------------------- helpers

    private fun rankText(rank: String?, outOf: String?): String? =
        if (rank.isNullOrBlank()) null
        else getString(R.string.one_view_exam_rank_of, rank.trim(), outOf.orDash())

    private fun cardLine(obtained: String?, max: String?, average: String?, highest: String?): String =
        getString(
            R.string.one_view_exam_card_line,
            obtained.orDash(), max.orDash(), average.orDash(), highest.orDash()
        )

    private fun pct(raw: String?): String =
        if (raw.isNullOrBlank()) getString(R.string.one_view_empty_value)
        else getString(R.string.one_view_percent, raw.trim())

    private fun String?.orDash(): String =
        if (this.isNullOrBlank()) getString(R.string.one_view_empty_value) else this.trim()

    private fun showError(message: String) {
        binding.svContent.visibility = View.GONE
        binding.lytNoData.visibility = View.VISIBLE
        OneViewEmptyState.show(binding.emptyState, R.drawable.art_sr_exam, message)
    }
}
