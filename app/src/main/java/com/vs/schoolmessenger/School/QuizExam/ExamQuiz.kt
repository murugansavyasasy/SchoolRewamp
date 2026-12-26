package com.vs.schoolmessenger.School.QuizExam

import android.content.Intent
import android.view.View
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.RecipientActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.clearErrorsOnTyping
import com.vs.schoolmessenger.School.Homework.isFilled
import com.vs.schoolmessenger.School.PTM.Utils.PtmPopups
import com.vs.schoolmessenger.School.QuizExam.Adapter.ExamQuizReport.ExamQuizReportAdapter
import com.vs.schoolmessenger.School.QuizExam.Model.AddQuestion.QuizRequestBody
import com.vs.schoolmessenger.School.QuizExam.Model.CreateQuiz.SaveCreateExamQuizDetails
import com.vs.schoolmessenger.School.QuizExam.Model.EditQuiz.SaveEditExamQuizDetails
import com.vs.schoolmessenger.School.QuizExam.Model.QuizReport.GetQuizExamReport
import com.vs.schoolmessenger.School.QuizExam.Model.QuizReport.GetQuizExamReportData
import com.vs.schoolmessenger.School.QuizExam.QuizExamReport.AddQuestion
import com.vs.schoolmessenger.School.QuizExam.QuizExamReport.QuizDataTempHolder
import com.vs.schoolmessenger.School.QuizExam.QuizExamReport.SubmitReport
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.KeyboardUtils
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.databinding.ExamQuizBinding

/** Create or edit a quiz, and the quizzes that were already sent. */
class ExamQuiz : BaseActivity<ExamQuizBinding>(), ExamQuizReportListener {

    override fun getViewBinding(): ExamQuizBinding = ExamQuizBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var editedQuiz: SaveEditExamQuizDetails? = null // null = a new quiz
    private var quizzes = emptyList<GetQuizExamReportData>()
    private var deletedId: String? = null

    private val quizAdapter = ExamQuizReportAdapter(this)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        keepContentAboveKeyboard()

        val staff = SharedPreference.getStaffDetails(this)
        accessToken = staff?.access_token.orEmpty()
        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.lblSchoolName.isVisible = true
        binding.toolbarLayout.lblSchoolName.text = staff?.school_name
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        @Suppress("DEPRECATION") // the typed version is only for Android 13 and newer
        editedQuiz = intent.getSerializableExtra(Constant.edit_quiz_exam_data) as? SaveEditExamQuizDetails
        setupForm()
        setupReports()

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isGetQuizExamReport?.observe(this, ::onLoaded)
            it.isEditQuiz?.observe(this) { answer -> onEdited(answer?.status == true, answer?.message) }
            it.isDeleteQuiz?.observe(this) { answer -> onDeleted(answer?.status == true, answer?.message) }
        }
        showForm()
    }

    // ---- Create and edit ----

    private fun setupForm() {
        binding.lytTexts.edtDescription.minimumHeight = resources.getDimensionPixelSize(R.dimen.one_twelve)
        binding.lytTexts.clearErrorsOnTyping()
        binding.edtCount.doAfterTextChanged { showCountError(null) }
        binding.btnFewer.setOnClickListener { changeCount(-1) }
        binding.btnMore.setOnClickListener { changeCount(1) }
        binding.btnNext.setOnClickListener { onNext() }
        binding.lblTabCreate.setOnClickListener { showForm() }
        fillForm()
    }

    /** With the edited quiz, or empty for a new one. */
    private fun fillForm() {
        val quiz = editedQuiz
        val isNew = quiz == null
        binding.lblTabCreate.setText(if (isNew) R.string.Create else R.string.edit)
        binding.lblNext.setText(if (isNew) R.string.next else R.string.Update)
        binding.imgNext.isVisible = isNew
        binding.lytTexts.edtTitle.setText(quiz?.title)
        binding.lytTexts.edtDescription.setText(quiz?.description)
        binding.edtCount.setText(quiz?.no_of_question)
        binding.chkNextLevel.isChecked = quiz?.level_flag == true

        // the API only changes the title and the description
        listOf(binding.edtCount, binding.btnFewer, binding.btnMore, binding.chkNextLevel).forEach {
            it.isEnabled = isNew
        }
        listOf(binding.lytCount, binding.chkNextLevel).forEach { it.alpha = if (isNew) 1f else LOCKED_ALPHA }
    }

    private fun questionCount() = binding.edtCount.text.toString().toIntOrNull() ?: 0

    private fun changeCount(by: Int) {
        binding.edtCount.setText((questionCount() + by).coerceIn(1, MOST_QUESTIONS).toString())
        binding.edtCount.setSelection(binding.edtCount.length())
    }

    private fun showCountError(message: Int?) {
        binding.edtCount.isActivated = message != null
        binding.lblCountError.isVisible = message != null
        message?.let(binding.lblCountError::setText)
    }

    private fun onNext() {
        val hasTexts = binding.lytTexts.isFilled()
        val countError = when {
            binding.edtCount.text.isNullOrBlank() -> R.string.sc_qz_count_error
            questionCount() == 0 -> R.string.no_of_question_greater_than_zero
            else -> null
        }
        showCountError(countError)
        if (hasTexts && countError != null) binding.edtCount.requestFocus()
        if (!hasTexts || countError != null) return

        val quiz = editedQuiz
        if (quiz == null) {
            QuizPopups.askAddQuestions(this, onLater = ::sendWithoutQuestions, onAddNow = ::addQuestions)
        } else {
            PtmPopups.confirm(
                this, getString(R.string.confirmation), getString(R.string.are_you_sure_you_want_to_update_the_quiz)
            ) { update(quiz) }
        }
    }

    private fun newQuiz(type: String) = SaveCreateExamQuizDetails(
        title = binding.lytTexts.edtTitle.text.trim().toString(),
        description = binding.lytTexts.edtDescription.text.trim().toString(),
        no_of_question = questionCount().toString(),
        level_flag = binding.chkNextLevel.isChecked,
        type = type
    )

    private fun addQuestions() {
        QuizDataTempHolder.quizDataBody = newQuiz(ADD_NOW)
        startActivity(Intent(this, AddQuestion::class.java))
    }

    private fun sendWithoutQuestions() {
        QuizDataTempHolder.quizDataBody = newQuiz(LATER)
        QuizTempHolder.quizBody = QuizRequestBody("", emptyList(), 0, false, false, emptyList())
        startActivity(Intent(this, RecipientActivity::class.java))
    }

    private fun update(quiz: SaveEditExamQuizDetails) {
        Constant.showLoading(this)
        val request = JsonObject().apply {
            addProperty("id", quiz.id)
            addProperty("title", binding.lytTexts.edtTitle.text.trim().toString())
            addProperty("description", binding.lytTexts.edtDescription.text.trim().toString())
        }
        appViewModel?.isEditQuiz(accessToken, request, this)
    }

    private fun onEdited(isDone: Boolean, message: String?) {
        Constant.hideLoading(this)
        if (isDone) EventPopups.done(this, message.orEmpty()) else EventPopups.failed(this, message) {}
    }

    private fun showForm() {
        chooseTab(binding.lblTabCreate)
        binding.toolbarLayout.imgSearchToolBar.isVisible = false
        binding.lytSearch.close()
        binding.rcyQuizzes.isVisible = false
        binding.lytEmpty.root.isVisible = false
    }

    // ---- Reports ----

    private fun setupReports() {
        binding.toolbarLayout.imgSearchToolBar.contentDescription = getString(R.string.sc_qz_search)
        binding.lytSearch.openWith(binding.toolbarLayout.imgSearchToolBar)
        binding.lytSearch.edtSearch.setHint(R.string.sc_qz_search)
        binding.lytSearch.edtSearch.doAfterTextChanged { if (isReportsShown && quizzes.isNotEmpty()) showQuizzes() }
        binding.rcyQuizzes.adapter = quizAdapter
        binding.lblTabReports.setOnClickListener { if (!isReportsShown) showReports() }
    }

    private val isReportsShown get() = binding.lblTabReports.isSelected

    /** Leaves the edited quiz, or the one that was being created. */
    private fun showReports() {
        KeyboardUtils.hideKeyboard(this)
        editedQuiz = null
        fillForm()
        QuizDataTempHolder.quizDataBody = null
        QuizTempHolder.quizBody = null
        chooseTab(binding.lblTabReports)
        loadQuizzes()
    }

    private fun chooseTab(chosen: View) {
        binding.lytTabs.children.forEach { it.isSelected = it === chosen }
        binding.lblTabCreate.showAsTab(R.drawable.ic_sc_pencil_line_bold)
        binding.lblTabReports.showAsTab(R.drawable.ic_sc_chart_bar_bold)
        val isForm = chosen === binding.lblTabCreate
        binding.scrollForm.isVisible = isForm
        binding.lytFooter.isVisible = isForm
    }

    private fun loadQuizzes() {
        Constant.showLoading(this)
        appViewModel?.isGetQuizExamReport(accessToken, REPORT_TYPE, this)
    }

    private fun onLoaded(answer: GetQuizExamReport?) {
        Constant.hideLoading(this)
        quizzes = answer?.takeIf { it.status }?.data.orEmpty()
        if (!isReportsShown) return // the form was opened again in the meantime
        binding.toolbarLayout.imgSearchToolBar.isVisible = quizzes.isNotEmpty()
        when {
            quizzes.isNotEmpty() -> showQuizzes()
            answer == null ->
                showNothing(getString(R.string.something_went_wrong_please_try_again_later), ::loadQuizzes)
            else -> showNothing(
                answer.message.takeUnless { answer.status || it.isNullOrBlank() } ?: getString(R.string.no_data_found)
            )
        }
    }

    private fun showNothing(message: String, onTryAgain: (() -> Unit)? = null) {
        binding.rcyQuizzes.isVisible = false
        binding.lytEmpty.show(message, onTryAgain = onTryAgain)
    }

    /** The quizzes that fit every word of the search. */
    private fun showQuizzes() {
        val search = binding.lytSearch.edtSearch.text.trim().toString()
        val words = search.split(Regex("\\s+"))
        val found = quizzes.filter { quiz ->
            val texts = with(quiz) { listOf(sent_by, title, description, subject, sent_time, level) }
            words.all { word -> texts.any { it.orEmpty().contains(word, ignoreCase = true) } }
        }
        quizAdapter.show(found)
        binding.rcyQuizzes.isVisible = found.isNotEmpty()
        if (found.isEmpty()) binding.lytEmpty.showNoMatch(getString(R.string.sc_qz_no_match, search))
        else binding.lytEmpty.root.isVisible = false
    }

    override fun onOptions(quiz: GetQuizExamReportData, button: View) {
        val options = buildList {
            if (quiz.can_edit) add(R.string.edit to { edit(quiz) })
            if (quiz.can_delete) add(R.string.delete to { askToDelete(quiz) })
        }
        ScDropdown.show(button, options.map { getString(it.first) }, selected = -1) { options[it].second() }
    }

    private fun edit(quiz: GetQuizExamReportData) = startActivity(
        Intent(this, ExamQuiz::class.java).putExtra(
            Constant.edit_quiz_exam_data, SaveEditExamQuizDetails(
                quiz.id.orEmpty(), quiz.title.orEmpty(), quiz.description.orEmpty(), quiz.no_of_questions.toString(),
                quiz.level_flag, EDIT
            )
        )
    )

    private fun askToDelete(quiz: GetQuizExamReportData) = PtmPopups.confirm(
        this, getString(R.string.confirmation), getString(R.string.are_you_sure_you_want_to_delete_this_quiz)
    ) {
        Constant.showLoading(this)
        deletedId = quiz.id
        appViewModel?.isDeleteQuiz(accessToken, JsonObject().apply { addProperty("id", quiz.id) }, this)
    }

    private fun onDeleted(isDone: Boolean, message: String?) {
        Constant.hideLoading(this)
        PtmPopups.message(
            this, getString(if (isDone) R.string.sc_tp_success_title else R.string.Oops),
            message ?: getString(R.string.something_went_wrong_please_try_again_later)
        )
        if (!isDone) return
        quizzes = quizzes.filterNot { it.id == deletedId }
        if (quizzes.isNotEmpty()) {
            showQuizzes()
        } else {
            binding.toolbarLayout.imgSearchToolBar.isVisible = false
            binding.lytSearch.close()
            showNothing(getString(R.string.no_data_found))
        }
    }

    override fun onAddQuestions(quiz: GetQuizExamReportData) {
        val submitted = quiz.submitted_count
        if (submitted <= 0) AddQuestion.open(this, quiz)
        else PtmPopups.confirm(
            this, getString(R.string.confirmation),
            resources.getQuantityString(R.plurals.sc_qz_submitted_by, submitted, submitted)
        ) { AddQuestion.open(this, quiz) }
    }

    override fun onSubmissions(quiz: GetQuizExamReportData) = SubmitReport.open(this, quiz)

    private companion object {
        const val REPORT_TYPE = "2"
        const val ADD_NOW = "ADD_NOW"
        const val LATER = "LATER"
        const val EDIT = "EDIT"
        const val MOST_QUESTIONS = 999 // three figures fit in the field
        const val LOCKED_ALPHA = 0.4f
    }
}
