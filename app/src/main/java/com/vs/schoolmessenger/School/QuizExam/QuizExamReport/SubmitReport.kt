package com.vs.schoolmessenger.School.QuizExam.QuizExamReport

import android.content.Context
import android.content.Intent
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.QuizExam.SubmittedQuizPreview
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.LessonPlan.filledIn
import com.vs.schoolmessenger.School.QuizExam.Adapter.SubmitReport.QuizSubmitReportAdapter
import com.vs.schoolmessenger.School.QuizExam.Model.QuizReport.GetQuizExamReportData
import com.vs.schoolmessenger.School.QuizExam.Model.QuizSubmissionList.GetQuizSubmissionList
import com.vs.schoolmessenger.School.QuizExam.Model.QuizSubmissionList.GetQuizSubmissionListData
import com.vs.schoolmessenger.School.QuizExam.show
import com.vs.schoolmessenger.School.QuizExam.showNoMatch
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.databinding.QuizSubmitReportBinding

/** The students a quiz was sent to, opened from a quiz of the reports. */
class SubmitReport : BaseActivity<QuizSubmitReportBinding>() {

    override fun getViewBinding(): QuizSubmitReportBinding = QuizSubmitReportBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var quizId = ""
    private var subject = ""
    private var students = emptyList<GetQuizSubmissionListData>()

    private val studentAdapter = QuizSubmitReportAdapter(::openAnswers)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        keepContentAboveKeyboard()

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        binding.toolbarLayout.lblParentToolBar.setText(R.string.quiz_submission_list)
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = staff?.school_name
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        quizId = intent.getStringExtra(Constant.quiz_Id).orEmpty()
        subject = intent.getStringExtra(Constant.subjectName).orEmpty()
        showQuiz()
        binding.lytSearch.openWith(binding.btnSearch)
        binding.lytSearch.edtSearch.setHint(R.string.sc_tp_search_students)
        binding.lytSearch.edtSearch.doAfterTextChanged { if (students.isNotEmpty()) showStudents() }
        binding.rcyStudents.adapter = studentAdapter

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isGetQuizSubmissionList?.observe(this, ::onLoaded)
        }
        loadStudents()
    }

    private fun showQuiz() {
        val description = filledIn(intent.getStringExtra(Constant.description))
        binding.lblSubject.text = subject
        binding.lblSubject.isVisible = filledIn(subject) != null
        binding.lblQuizTitle.text = intent.getStringExtra(Constant.title_)
        binding.lblQuizDescription.text = description
        binding.lytDescription.isVisible = description != null
        binding.viewDivider.isVisible = description != null && !isLargeText
        binding.lytQuiz.stackOnLargeText()
    }

    private fun loadStudents() {
        Constant.showLoading(this)
        appViewModel?.isGetQuizSubmissionList(accessToken, quizId, this)
    }

    private fun onLoaded(answer: GetQuizSubmissionList?) {
        Constant.hideLoading(this)
        students = answer?.takeIf { it.status }?.data.orEmpty()
        binding.btnSearch.isVisible = students.isNotEmpty()
        when {
            students.isNotEmpty() -> showStudents()
            answer == null -> binding.lytEmpty.show(
                getString(R.string.something_went_wrong_please_try_again_later), onTryAgain = ::loadStudents
            )
            else -> binding.lytEmpty.show(
                answer.message.takeUnless { answer.status || it.isNullOrBlank() } ?: getString(R.string.no_data_found)
            )
        }
    }

    /** The students that fit every word of the search. */
    private fun showStudents() {
        val search = binding.lytSearch.edtSearch.text.trim().toString()
        val words = search.split(Regex("\\s+"))
        val found = students.withIndex().filter { (_, student) ->
            val texts = with(student) { listOf(student_name, standard, section, submitted_on) }
            words.all { word -> texts.any { it.orEmpty().contains(word, ignoreCase = true) } }
        }
        studentAdapter.show(found)
        if (found.isEmpty()) binding.lytEmpty.showNoMatch(getString(R.string.sc_qz_no_student, search))
        else binding.lytEmpty.root.isVisible = false
    }

    /** For staff the page needs the student; a parent only sees their own child. */
    private fun openAnswers(student: GetQuizSubmissionListData) = startActivity(
        Intent(this, SubmittedQuizPreview::class.java)
            .putExtra(Constant.isRSSubmittedQuizId, student.id)
            .putExtra(Constant.isRSSubmittedSubject, subject)
            .putExtra(Constant.isRSSubmittedSubmittedOn, student.submitted_on)
            .putExtra(Constant.isSSStudentID, student.student_id)
            .putExtra(Constant.isStudentName, student.student_name)
            .putExtra(Constant.isSectionName, student.section)
            .putExtra(Constant.isStandardName, student.standard)
            .putExtra(Constant.isQuizScreenRole, true)
    )

    companion object {
        fun open(context: Context, quiz: GetQuizExamReportData) = context.startActivity(
            Intent(context, SubmitReport::class.java)
                .putExtra(Constant.quiz_Id, quiz.id)
                .putExtra(Constant.title_, quiz.title)
                .putExtra(Constant.description, quiz.description)
                .putExtra(Constant.subjectName, quiz.subject)
        )
    }
}
