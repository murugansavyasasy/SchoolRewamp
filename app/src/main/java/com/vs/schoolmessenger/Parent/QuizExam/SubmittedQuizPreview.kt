package com.vs.schoolmessenger.Parent.QuizExam

import android.animation.ObjectAnimator
import android.view.animation.DecelerateInterpolator
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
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
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.databinding.SubmittedQuizPreviewBinding

/** The answers of a student. A parent opens it for their child, staff from the submissions of a quiz. */
class SubmittedQuizPreview : BaseActivity<SubmittedQuizPreviewBinding>() {

    override fun getViewBinding(): SubmittedQuizPreviewBinding = SubmittedQuizPreviewBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var studentId = "" // only sent by staff: the token of a parent already names the child
    private var quizId = ""
    private val isStaff by lazy { intent.getBooleanExtra(Constant.isQuizScreenRole, false) }

    override fun setupViews() {
        super.setupViews()
        if (isStaff) {
            isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
            applyScLightHeader(binding.statusBarBackground)
            binding.toolbarLayout.lblParentToolBar.setText(R.string.quiz_submission)
            binding.toolbarLayout.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
            binding.lytScore.stackOnLargeText()
            accessToken = SharedPreference.getStaffDetails(this)?.access_token.orEmpty()
            studentId = intent.getStringExtra(Constant.isSSStudentID).orEmpty()
            showStudent(
                intent.getStringExtra(Constant.isStudentName), intent.getStringExtra(Constant.isStandardName),
                intent.getStringExtra(Constant.isSectionName)
            )
        } else {
            showParentHeader(
                binding.toolbarLayout, binding.statusBarBackground, getString(R.string.quiz_submission)
            )
            accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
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
        val subject = intent.getStringExtra(Constant.isRSSubmittedSubject)
        val completedAt = filledIn(intent.getStringExtra(Constant.isRSSubmittedSubmittedOn))
            ?.let { "${getString(R.string.completed_at)} ${leftToRight(Constant.convertDateFormatType(it))}" }
        binding.lytResult.root.isVisible = !isStaff
        binding.lytScore.isVisible = isStaff
        binding.lytStaffCounts.isVisible = isStaff
        if (isStaff) showScore(submission, subject, completedAt)
        else binding.lytResult.show(submission, subject, completedAt)
        // the result of the parent already ends with a line
        binding.rcyAnswers.adapter = QuizCompletedAdapter(submission.quiz_details.orEmpty(), startsWithLine = isStaff)
    }

    private fun showScore(submission: GetMySubmissionData, subject: String?, completedAt: String?) {
        binding.lblMessage.showIfFilled(submission.message)
        binding.lblSubjectTitle.showIfFilled(subject)
        binding.lblCompletedAt.showIfFilled(completedAt)
        showPercent(submission.right_answer)
        binding.lblCorrectAnswer.showCount(R.string.correct, submission.right_answer)
        binding.lblWrongAnswer.showCount(R.string.wrong, submission.wrong_answer)
        binding.lblNotAnswer.showCount(R.string.not_answered1, submission.un_answer)
    }

    private fun showPercent(rightAnswers: String?) {
        val percent = percentOf(rightAnswers)
        binding.lytPercent.isVisible = percent != null
        if (percent == null) return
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
        const val PERCENT_MILLIS = 700L
    }
}
