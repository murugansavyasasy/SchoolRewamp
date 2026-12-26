package com.vs.schoolmessenger.Parent.QuizExam

import android.animation.ObjectAnimator
import android.view.animation.DecelerateInterpolator
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.QuizExam.Adapter.QuizCompletedAdapter
import com.vs.schoolmessenger.Parent.QuizExam.Model.MySubmission.GetMySubmission
import com.vs.schoolmessenger.Parent.QuizExam.Model.MySubmission.GetMySubmissionData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.LessonPlan.filledIn
import com.vs.schoolmessenger.School.QuizExam.show
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.databinding.SubmittedQuizPreviewBinding

/** The answers of a student. A parent opens it for their child, staff from the submissions of a quiz. */
class SubmittedQuizPreview : BaseActivity<SubmittedQuizPreviewBinding>() {

    override fun getViewBinding(): SubmittedQuizPreviewBinding = SubmittedQuizPreviewBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var studentId = "" // only sent by staff: the token of a parent already names the child
    private var quizId = ""

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        binding.toolbarLayout.lblParentToolBar.setText(R.string.quiz_submission)
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.lytScore.stackOnLargeText()

        if (intent.getBooleanExtra(Constant.isQuizScreenRole, false)) {
            accessToken = SharedPreference.getStaffDetails(this)?.access_token.orEmpty()
            studentId = intent.getStringExtra(Constant.isSSStudentID).orEmpty()
            showStudent(
                intent.getStringExtra(Constant.isStudentName), intent.getStringExtra(Constant.isStandardName),
                intent.getStringExtra(Constant.isSectionName)
            )
        } else {
            val child = SharedPreference.getChildDetails(this)
            accessToken = child?.access_token.orEmpty()
            showStudent(child?.name, child?.standard_name, child?.section_name)
        }
        quizId = intent.getStringExtra(Constant.isRSSubmittedQuizId).orEmpty()

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isGetMySubmission?.observe(this, ::onLoaded)
        }
        loadAnswers()
    }

    private fun showStudent(name: String?, standard: String?, section: String?) {
        val className = listOfNotNull(filledIn(standard), filledIn(section)).joinToString("-")
        binding.toolbarLayout.lblSchoolName.text = listOfNotNull(filledIn(name), filledIn(className)).joinToString(", ")
        binding.toolbarLayout.lblSchoolName.isVisible = binding.toolbarLayout.lblSchoolName.text.isNotEmpty()
    }

    private fun loadAnswers() {
        Constant.showLoading(this)
        appViewModel?.isGetMySubmission(accessToken, quizId, studentId, this)
    }

    private fun onLoaded(answer: GetMySubmission?) {
        Constant.hideLoading(this)
        val submission = answer?.takeIf { it.status }?.data?.firstOrNull()
        binding.scrollAnswers.isVisible = submission != null
        binding.lytEmpty.root.isVisible = false
        when {
            submission != null -> showAnswers(submission)
            answer == null -> binding.lytEmpty.show(
                getString(R.string.something_went_wrong_please_try_again_later), onTryAgain = ::loadAnswers
            )
            else -> binding.lytEmpty.show(
                answer.message.takeUnless { answer.status || it.isNullOrBlank() } ?: getString(R.string.no_data_found)
            )
        }
    }

    private fun showAnswers(submission: GetMySubmissionData) {
        binding.lblMessage.showIfFilled(submission.message)
        binding.lblSubjectTitle.showIfFilled(intent.getStringExtra(Constant.isRSSubmittedSubject))
        val submittedOn = filledIn(intent.getStringExtra(Constant.isRSSubmittedSubmittedOn))
        binding.lblCompletedAt.showIfFilled(
            submittedOn?.let { "${getString(R.string.completed_at)} ${Constant.convertDateFormatType(it)}" }
        )
        showPercent(submission.right_answer)
        binding.lblCorrectAnswer.showCount(R.string.correct, submission.right_answer)
        binding.lblWrongAnswer.showCount(R.string.wrong, submission.wrong_answer)
        binding.lblNotAnswer.showCount(R.string.not_answered1, submission.un_answer)
        binding.rcyAnswers.adapter = QuizCompletedAdapter(submission.quiz_details.orEmpty())
    }

    /** [rightAnswers] is "15/20"; without a total there is no percentage. */
    private fun showPercent(rightAnswers: String?) {
        val parts = rightAnswers.orEmpty().split("/").map { it.trim().toIntOrNull() }
        val right = parts.first()
        val total = parts.getOrNull(1) ?: 0
        binding.lytPercent.isVisible = right != null && total > 0
        if (right == null || total <= 0) return
        val percent = right * FULL / total
        binding.lblQuizPercent.text = getString(R.string.one_view_percent, percent.toString())
        ObjectAnimator.ofInt(binding.quizPercent, Constant.progress, 0, percent).apply {
            duration = PERCENT_MILLIS
            interpolator = DecelerateInterpolator()
            start()
        }
    }

    private fun TextView.showCount(@StringRes label: Int, count: String?) =
        showIfFilled(filledIn(count)?.let { "${getString(label)}: $it" })

    private fun TextView.showIfFilled(value: String?) {
        text = filledIn(value)
        isVisible = text.isNotEmpty()
    }

    private companion object {
        const val FULL = 100
        const val PERCENT_MILLIS = 700L
    }
}
