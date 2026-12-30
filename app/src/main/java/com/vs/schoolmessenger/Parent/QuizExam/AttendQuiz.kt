package com.vs.schoolmessenger.Parent.QuizExam

import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.QuizExam.Model.GetQuestion.GetQuestionDetails
import com.vs.schoolmessenger.Parent.QuizExam.Model.GetQuestion.GetQuizQuestions
import com.vs.schoolmessenger.Parent.QuizExam.Model.SubmitQuiz.SubmitQuizResponse
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Attachment.showLargePrints
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.School.QuizExam.QuizPopups
import com.vs.schoolmessenger.School.QuizExam.optionLetter
import com.vs.schoolmessenger.School.QuizExam.showPicture
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.School.QuizExam.toFileItems
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.GhostRows
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.backToParentDashboard
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.ItemQuizChoiceBinding
import com.vs.schoolmessenger.databinding.QuizExamBinding

/** The child takes a quiz: one question at a time, then all answers are sent. */
class AttendQuiz : BaseActivity<QuizExamBinding>() {

    override fun getViewBinding(): QuizExamBinding = QuizExamBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var quizId = "" // of the tapped quiz, from quiz-exam-list
    private var questions = emptyList<GetQuestionDetails>()
    private var answers = QuizAnswers(questions)
    private var current = 0

    override fun setupViews() {
        super.setupViews()
        val title = Constant.isSelectedMenuName.ifBlank { getString(R.string.quiz) }
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, title)
        binding.lytNothing.ghostRows.show(GhostRows.ANSWERS)
        binding.lytButtons.stackOnLargeText()
        binding.btnPrevious.setOnClickListener { showQuestion(current - 1) }
        binding.btnNext.setOnClickListener { if (current < questions.lastIndex) showQuestion(current + 1) else askToSubmit() }

        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        quizId = intent.getStringExtra(Constant.isRSQuizId).orEmpty()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isGetQuestion?.observe(this, ::onLoaded)
            it.isSubmitQuiz?.observe(this, ::onSubmitted)
        }
        loadQuestions()
    }

    private fun loadQuestions() {
        showOnly(null)
        Constant.showLoading(this)
        appViewModel?.isGetQuestions(accessToken, quizId, this)
    }

    private fun onLoaded(answer: GetQuizQuestions?) {
        Constant.hideLoading(this)
        questions = answer?.takeIf { it.status }?.data.orEmpty()
        when {
            questions.isNotEmpty() -> {
                answers = QuizAnswers(questions)
                addSheetParts()
                showOnly(binding.lytQuestion)
                showQuestion(0)
            }

            answer == null -> {
                showOnly(binding.lytEmpty.root)
                binding.lytEmpty.showSign(
                    getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::loadQuestions
                )
            }

            else -> {
                val message = answer.message?.takeUnless { answer.status || it.isBlank() }
                binding.lytNothing.lblNothing.text = message ?: getString(R.string.no_data_available)
                showOnly(binding.lytNothing.root)
            }
        }
    }

    private fun showOnly(part: View?) {
        listOf(binding.lytQuestion, binding.lytNothing.root, binding.lytEmpty.root).forEach { it.isVisible = it === part }
    }

    /** One part of the bar for each question. */
    private fun addSheetParts() {
        val gap = resources.getDimensionPixelSize(if (questions.size > MANY_QUESTIONS) R.dimen.one else R.dimen.three)
        binding.lytSheet.removeAllViews()
        questions.indices.forEach { index ->
            val part = View(this).apply { setBackgroundResource(R.drawable.sc_art_r4) }
            val place = LinearLayout.LayoutParams(0, 0, 1f)
            if (index > 0) place.marginStart = gap
            binding.lytSheet.addView(part, place)
        }
    }

    private fun showQuestion(index: Int) {
        val question = questions.getOrNull(index) ?: return
        current = index
        binding.lblQuestion.text = "${index + 1}. ${question.question.orEmpty().trim()}"
        val files = question.file_path.toFileItems()
        binding.lytFiles.isVisible = files.isNotEmpty()
        binding.lytFiles.removeAllViews()
        if (files.isNotEmpty()) binding.lytFiles.showLargePrints(files) { NoticeBoardUi.openFile(this, files, files[it]) }
        addOptions(question)
        binding.btnPrevious.isEnabled = index > 0
        binding.btnNext.setText(if (index == questions.lastIndex) R.string.submit else R.string.next)
        binding.scrollQuestion.scrollTo(0, 0)
        showAnswers()
    }

    private fun addOptions(question: GetQuestionDetails) {
        binding.lytOptions.removeAllViews()
        question.options.orEmpty().forEachIndexed { index, option ->
            val row = ItemQuizChoiceBinding.inflate(LayoutInflater.from(this), binding.lytOptions, true)
            row.lblBubble.text = optionLetter(index)
            row.lblOption.text = option.value
            row.lblOption.isVisible = !option.value.isNullOrBlank()
            row.imgOption.showPicture(option.image)
            row.root.tag = option.option
            row.root.setOnClickListener {
                answers.choose(question, option.option.orEmpty())
                showAnswers()
            }
        }
    }

    /** The chosen answer of the open question, and the bar with all questions. */
    private fun showAnswers() {
        val chosen = answers.answerOf(questions[current])
        binding.lytOptions.children.forEach { it.isSelected = chosen != null && it.tag == chosen }
        binding.lblAnswered.text = getString(R.string.sc_qz_answered, "${answers.answered}", "${answers.total}")
        val tall = resources.getDimensionPixelSize(R.dimen.fourteen)
        val low = resources.getDimensionPixelSize(R.dimen.eight)
        binding.lytSheet.children.forEachIndexed { index, part ->
            val isAnswered = answers.answerOf(questions[index]) != null
            val colour = if (isAnswered) R.color.sc_primary_strong else R.color.sc_radio_ring
            part.backgroundTintList = ContextCompat.getColorStateList(this, colour)
            part.updateLayoutParams { height = if (index == current) tall else low }
        }
    }

    private fun askToSubmit() = QuizPopups.askSubmit(this, answers.total - answers.answered) {
        Constant.showLoading(this)
        appViewModel?.isSubmitQuiz(accessToken, answers.toRequest(quizId), this)
    }

    private fun onSubmitted(answer: SubmitQuizResponse?) {
        Constant.hideLoading(this)
        if (answer?.status == true) {
            HomeworkPopups.success(
                this, answer.message.orEmpty(), { EventPopups.showSign(it, R.drawable.ic_sc_seal_check_duo) }
            ) { backToParentDashboard() }
        } else EventPopups.failed(this, answer?.message) {}
    }

    private companion object {
        const val MANY_QUESTIONS = 40 // their parts need the room between them
    }
}
