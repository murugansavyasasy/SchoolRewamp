package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Reports

import android.graphics.Typeface
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewEmptyState
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Exam.OneViewCompareRowAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Exam.OneViewMarksRowAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Exam.OneViewExamResult
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewExamBinder
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewExamFormat
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.databinding.ItemOneViewMarksRowBinding
import com.vs.schoolmessenger.databinding.StudentOneViewExamDetailBinding

/**
 * Student One View → Exam → one exam (design: OneViewExamDetail).
 * No API call: the exam (exams[i] from exam-analytics) is passed in as JSON by
 * [StudentOneViewExam]. Its subjects carry the student %, class average and class highest,
 * so this works for every exam, not only the latest.
 */
class StudentOneViewExamDetail : BaseActivity<StudentOneViewExamDetailBinding>() {

    companion object {
        const val EXTRA_EXAM_JSON = "exam_json"
        const val EXTRA_STUDENT_NAME = "student_name"
    }

    override fun getViewBinding(): StudentOneViewExamDetailBinding {
        return StudentOneViewExamDetailBinding.inflate(layoutInflater)
    }

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )
        applyScLightHeader(binding.statusBarBackground)
        binding.toolbarLayout.imgBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        val exam = try {
            Gson().fromJson(intent.getStringExtra(EXTRA_EXAM_JSON), OneViewExamResult::class.java)
        } catch (e: Exception) {
            null
        }
        if (exam == null) {
            finish()
            return
        }

        // Toolbar: exam name + "Term 1 · Student name"
        binding.toolbarLayout.lblParentToolBar.text = exam.exam_name.orEmpty()
        val subtitle = listOf(
            exam.term_name?.takeIf { it.isNotBlank() } ?: getString(R.string.one_view_exam_no_term),
            intent.getStringExtra(EXTRA_STUDENT_NAME).orEmpty()
        ).filter { it.isNotBlank() }.joinToString(", ")
        binding.toolbarLayout.lblSchoolName.text = subtitle
        binding.toolbarLayout.lblSchoolName.visibility = View.VISIBLE

        bindResult(exam)
        bindYouVsClass(exam)
        bindMarks(exam)
    }

    private fun bindResult(exam: OneViewExamResult) {
        binding.lblDetailPercent.text = pct(exam.percentage)
        binding.lblDetailGrade.text = exam.grade.orEmpty()
        binding.lblDetailGrade.visibility = if (exam.grade.isNullOrBlank()) View.GONE else View.VISIBLE
        OneViewExamBinder.bindResultPill(binding.pillDetailResult, exam.result)
        binding.lblDetailMarks.text =
            getString(R.string.one_view_exam_marks_total, exam.total_obtained.orDash(), exam.total_max.orDash())

        binding.lblDetailRank.text = if (exam.rank.isNullOrBlank()) getString(R.string.one_view_empty_value)
        else getString(R.string.one_view_exam_x_of_y, exam.rank.trim(), exam.rank_out_of.orDash())
        binding.lblDetailClassSize.text = if (exam.class_size.isNullOrBlank()) getString(R.string.one_view_empty_value)
        else getString(R.string.one_view_exam_students, exam.class_size.trim())
        binding.lblDetailClassAverage.text = pct(exam.class_average)
        binding.lblDetailClassHighest.text = pct(exam.class_highest)
    }

    private fun bindYouVsClass(exam: OneViewExamResult) {
        val subjects = exam.subjects.orEmpty()
        binding.rcyCompare.layoutManager = LinearLayoutManager(this)
        binding.rcyCompare.adapter = OneViewCompareRowAdapter(subjects)
        binding.cardYouVsClass.visibility = if (subjects.isEmpty()) View.GONE else View.VISIBLE
        // No subjects → one card in place of "You vs class" + "Marks"
        OneViewEmptyState.toggle(binding.emptySubjects, subjects.isEmpty(), R.drawable.ic_sr_exam,
            getString(R.string.one_view_exam_marks), getString(R.string.one_view_exam_no_exams))
    }

    private fun bindMarks(exam: OneViewExamResult) {
        val subjects = exam.subjects.orEmpty()
        if (subjects.isEmpty()) {
            binding.cardMarks.visibility = View.GONE
            return
        }
        // Header: muted 12sp labels, stronger divider
        styleHeader(binding.rowMarksHeader)

        binding.rcyMarks.layoutManager = LinearLayoutManager(this)
        binding.rcyMarks.adapter = OneViewMarksRowAdapter(subjects)

        // Total row: exam totals in bold, no divider
        val total = binding.rowMarksTotal
        total.lblMarksSubject.text = getString(R.string.one_view_exam_total)
        total.lblMarksObtained.text = "${exam.total_obtained.orDash()} / ${exam.total_max.orDash()}"
        total.lblMarksPercent.text = exam.percentage.orDash()
        total.lblMarksGrade.text = exam.grade.orDash()
        val (resultText, resultColor) = when {
            OneViewExamFormat.isPass(exam.result) ->
                getString(R.string.one_view_exam_pass) to R.color.one_view_approved_text
            OneViewExamFormat.isFail(exam.result) ->
                getString(R.string.one_view_exam_fail) to R.color.one_view_rejected_text
            else -> getString(R.string.one_view_empty_value) to R.color.one_view_text_muted
        }
        total.lblMarksResult.text = resultText
        total.lblMarksResult.setTextColor(ContextCompat.getColor(this, resultColor))
        val bold = ResourcesCompat.getFont(this, R.font.anek_latin_bold)
        listOf(total.lblMarksSubject, total.lblMarksObtained, total.lblMarksPercent, total.lblMarksGrade,
            total.lblMarksResult).forEach { it.typeface = bold }
        total.viewMarksDivider.visibility = View.GONE
    }

    private fun styleHeader(row: ItemOneViewMarksRowBinding) {
        val muted = ContextCompat.getColor(this, R.color.one_view_text_muted)
        val medium: Typeface? = ResourcesCompat.getFont(this, R.font.anek_latin_bold)
        row.lblMarksSubject.text = getString(R.string.one_view_exam_subject)
        row.lblMarksObtained.text = getString(R.string.one_view_exam_marks)
        row.lblMarksPercent.text = getString(R.string.one_view_exam_percent_col)
        row.lblMarksGrade.text = getString(R.string.one_view_exam_grade)
        row.lblMarksResult.text = getString(R.string.one_view_exam_result)
        listOf(row.lblMarksSubject, row.lblMarksObtained, row.lblMarksPercent, row.lblMarksGrade,
            row.lblMarksResult).forEach {
            it.setTextColor(muted)
            it.textSize = 12f
            it.typeface = medium
        }
        row.lytMarksCells.setPadding(0, dp(8), 0, dp(8))
        row.viewMarksDivider.setBackgroundColor(ContextCompat.getColor(this, R.color.one_view_border))
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun pct(raw: String?): String =
        if (raw.isNullOrBlank()) getString(R.string.one_view_empty_value)
        else getString(R.string.one_view_percent, raw.trim())

    private fun String?.orDash(): String =
        if (this.isNullOrBlank()) getString(R.string.one_view_empty_value) else this.trim()
}
