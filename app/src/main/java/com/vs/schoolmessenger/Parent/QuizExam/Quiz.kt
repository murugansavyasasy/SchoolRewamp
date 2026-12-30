package com.vs.schoolmessenger.Parent.QuizExam

import android.content.Intent
import android.view.View
import androidx.activity.addCallback
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.google.android.material.tabs.TabLayout
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.QuizExam.Adapter.QuizAdapter
import com.vs.schoolmessenger.Parent.QuizExam.Model.QuizExamList.GetQuizExamList
import com.vs.schoolmessenger.Parent.QuizExam.Model.QuizExamList.GetQuizExamListData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.QuizExam.showNoMatch
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.GhostRows
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.backToParentDashboard
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.Utils.takeChildOfNotification
import com.vs.schoolmessenger.databinding.QuizBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The quizzes of the child: the ones to take, and the completed ones with their answers. */
class Quiz : BaseActivity<QuizBinding>() {

    override fun getViewBinding(): QuizBinding = QuizBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var quizzes = emptyList<GetQuizExamListData>()
    private val quizAdapter = QuizAdapter(::openQuiz)

    private val isUpcoming: Boolean
        get() = binding.tabQuiz.selectedTabPosition <= 0

    override fun setupViews() {
        super.setupViews()
        takeChildOfNotification()
        // the name of the tapped menu; empty when a notification brings none
        val title = Constant.isSelectedMenuName.ifBlank { getString(R.string.quiz) }
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, title)
        keepContentAboveKeyboard()
        onBackPressedDispatcher.addCallback(this) { backToParentDashboard() }
        setupSearch()
        setupTabs()
        binding.rvQuizzes.adapter = quizAdapter
        binding.lytNothing.ghostRows.show(GhostRows.ANSWERS)

        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isQuizExamList?.observe(this, ::onLoaded)
        }
        loadQuizzes()
    }

    private fun setupSearch() {
        val button = binding.toolbarLayout.imgSearchToolBar
        button.contentDescription = getString(R.string.sc_qz_search)
        binding.search.openWith(button)
        binding.search.edtSearch.setHint(R.string.sc_qz_search)
        binding.search.edtSearch.doAfterTextChanged { if (quizzes.isNotEmpty()) showQuizzes() }
    }

    private fun setupTabs() {
        listOf(R.string.upcoming, R.string.completed).forEach {
            binding.tabQuiz.addTab(binding.tabQuiz.newTab().setText(it))
        }
        if (isLargeText) {
            binding.tabQuiz.tabMode = TabLayout.MODE_SCROLLABLE
            binding.tabQuiz.updateLayoutParams { // the tabs do not grow with their text by themselves
                height = (resources.getDimension(R.dimen.fourty_eight) * resources.configuration.fontScale).toInt()
            }
        }
        binding.tabQuiz.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) = loadQuizzes()
            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    private fun loadQuizzes() {
        quizzes = emptyList()
        binding.search.close()
        binding.toolbarLayout.imgSearchToolBar.isVisible = false
        showOnly(null)
        Constant.showLoading(this)
        appViewModel?.isQuizExamList(accessToken, TYPE_QUIZ, if (isUpcoming) STATUS_UPCOMING else STATUS_COMPLETED, this)
    }

    private fun onLoaded(answer: GetQuizExamList?) {
        Constant.hideLoading(this)
        if (answer == null) {
            showOnly(binding.lytEmpty.root)
            binding.lytEmpty.showSign(
                getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::loadQuizzes
            )
            return
        }
        quizzes = answer.takeIf { it.status }?.data.orEmpty()
        binding.toolbarLayout.imgSearchToolBar.isVisible = quizzes.isNotEmpty()
        if (quizzes.isEmpty()) {
            val message = answer.message?.takeUnless { answer.status || it.isBlank() }
            binding.lytNothing.lblNothing.text = message ?: getString(R.string.no_data_available)
            showOnly(binding.lytNothing.root)
            return
        }
        showQuizzes()
        binding.rvQuizzes.scrollToPosition(0)
        if (isUpcoming) highlightQuizOfNotification()
    }

    /** The quizzes that fit every word of the search. */
    private fun showQuizzes() {
        val search = binding.search.edtSearch.text.trim().toString()
        val words = search.split(Regex("\\s+"))
        val found = quizzes.filter { quiz ->
            val texts = with(quiz) {
                listOf(
                    title, description, subject, sent_by, created_on, Constant.convertDateFormatType(created_on.orEmpty()),
                    max_mark.toString(), no_of_questions.toString(), level.toString()
                )
            }
            words.all { word -> texts.any { it.orEmpty().contains(word, ignoreCase = true) } }
        }
        quizAdapter.show(found, canPlay = isUpcoming)
        showOnly(if (found.isEmpty()) binding.lytEmpty.root else binding.rvQuizzes)
        if (found.isEmpty()) binding.lytEmpty.showNoMatch(getString(R.string.sc_qz_no_match, search))
    }

    private fun showOnly(part: View?) {
        listOf(binding.rvQuizzes, binding.lytNothing.root, binding.lytEmpty.root).forEach { it.isVisible = it === part }
    }

    private fun openQuiz(quiz: GetQuizExamListData) = startActivity(
        if (isUpcoming) Intent(this, AttendQuiz::class.java).putExtra(Constant.isRSQuizId, quiz.quiz_id)
        else Intent(this, SubmittedQuizPreview::class.java)
            .putExtra(Constant.isRSSubmittedQuizId, quiz.quiz_id)
            .putExtra(Constant.isRSSubmittedSubject, quiz.subject)
            .putExtra(Constant.isRSSubmittedSubmittedOn, quiz.submitted_on)
            .putExtra(Constant.isQuizScreenRole, false)
    )

    /** The quiz a notification is about gets a colour for a moment. */
    private fun highlightQuizOfNotification() {
        val quizId = intent.getStringExtra(Constant.header_id) ?: return
        val index = quizzes.indexOfFirst { it.id == quizId }
        if (index < 0) return
        binding.rvQuizzes.scrollToPosition(index)
        quizAdapter.highlight(quizzes[index])
        lifecycleScope.launch {
            delay(Constant.TIME_OUT)
            quizAdapter.highlight(null)
        }
    }

    private companion object { // what quiz-exam-list asks for
        const val TYPE_QUIZ = "2"
        const val STATUS_UPCOMING = "1"
        const val STATUS_COMPLETED = "2"
    }
}
