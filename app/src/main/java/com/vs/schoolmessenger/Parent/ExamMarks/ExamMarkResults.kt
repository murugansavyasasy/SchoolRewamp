package com.vs.schoolmessenger.Parent.ExamMarks

import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.ClassTestMark.MarkBarView
import com.vs.schoolmessenger.Parent.ClassTestMark.shareOf
import com.vs.schoolmessenger.Parent.ClassTestMark.show
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.ClassTestMark.toMark
import com.vs.schoolmessenger.Parent.ExamMarks.ExamMarkResultsModel.Assessment
import com.vs.schoolmessenger.Parent.ExamMarks.ExamMarkResultsModel.ExamMarkData
import com.vs.schoolmessenger.Parent.ExamMarks.ExamMarkResultsModel.ExamMarksResponse
import com.vs.schoolmessenger.Parent.ExamMarks.ViewMarksAdapter.ExamMarkResultsAdapter
import com.vs.schoolmessenger.Parent.ExamMarks.ViewMarksAdapter.toLines
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.ExamMarkDetailBinding

/** The marks of the child in one published report. */
class ExamMarkResults : BaseActivity<ExamMarkDetailBinding>() {

    override fun getViewBinding(): ExamMarkDetailBinding = ExamMarkDetailBinding.inflate(layoutInflater)

    private var appViewModel: App? = null

    override fun setupViews() {
        super.setupViews()
        showParentHeader(
            binding.toolbarLayout, binding.statusBarBackground, intent.getStringExtra(Constant.exam_title).orEmpty()
        )
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.getviewmarks?.observe(this, ::onLoaded)
        }
        loadMarks()
    }

    private fun loadMarks() {
        Constant.showLoading(this)
        appViewModel?.getviewmarks(
            SharedPreference.getChildDetails(this)?.access_token.orEmpty(),
            intent.getStringExtra(Constant.exam_id).orEmpty(), // the report chosen in ExamMark
            this
        )
    }

    private fun onLoaded(answer: ExamMarksResponse?) {
        Constant.hideLoading(this)
        val data = answer?.takeIf { it.status }?.data.orEmpty()
        val hasSubjects = data.any { !it.subject_marks.isNullOrEmpty() }
        binding.lytMarks.isVisible = hasSubjects
        binding.lytEmpty.root.isVisible = false
        when {
            hasSubjects -> showMarks(data)
            answer == null -> binding.lytEmpty.showSign(
                getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::loadMarks
            )
            else -> binding.lytEmpty.showSign(messageOf(answer, data), icon = R.drawable.ic_sc_exam_duo)
        }
    }

    private fun messageOf(answer: ExamMarksResponse, data: List<ExamMarkData>): String = when {
        data.isNotEmpty() -> getString(R.string.No_subject_marks_found)
        answer.status -> getString(R.string.No_exam_mark_data_available)
        else -> answer.message.takeUnless { it.isNullOrBlank() } ?: getString(R.string.no_data_available)
    }

    private fun showMarks(data: List<ExamMarkData>) {
        showTotal(data.firstOrNull()?.assessments?.firstOrNull())
        val groups = data.flatMap { it.groups.orEmpty() }
        binding.rvSubjectMarks.adapter =
            ExamMarkResultsAdapter(data.flatMap { it.subject_marks.orEmpty() }.flatMap { it.toLines() })
        binding.rvGroupMarks.adapter = ExamMarkResultsAdapter(groups.flatMap { it.toLines() })
        binding.lblGroupMarks.isVisible = groups.isNotEmpty()
    }

    private fun showTotal(total: Assessment?) {
        binding.lytTotal.root.isVisible = total != null
        binding.lblRemark.showOrHide(total?.message)
        if (total == null) return
        val share = shareOf(total.total_obtained.toMark(), total.total_mark.toMark())
        binding.lytTotal.show(
            total.total_obtained, total.total_mark, total.grade,
            listOf(MarkBarView.Part(share, R.color.sc_primary_strong))
        )
        binding.lytTotal.lblPercentageLabel.setText(R.string.sc_ex_overall_grade)
        binding.lytTotal.lytPercentage.isVisible = !total.grade.isNullOrBlank()
    }
}
