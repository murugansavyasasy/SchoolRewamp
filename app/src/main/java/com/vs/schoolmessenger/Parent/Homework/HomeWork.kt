package com.vs.schoolmessenger.Parent.Homework

import android.view.View
import androidx.activity.addCallback
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.Homework.HomeWorkModelClass.GetHomeworkData
import com.vs.schoolmessenger.Parent.Homework.HomeWorkModelClass.GetHomeworkDetails
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.DayStrip
import com.vs.schoolmessenger.Utils.GhostRows
import com.vs.schoolmessenger.Utils.LatestRequest
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.backToParentDashboard
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.Utils.takeChildOfNotification
import com.vs.schoolmessenger.databinding.ParentHomeworkActivityBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.util.Locale

/** The homework of the chosen child, one day at a time. */
class HomeWork : BaseActivity<ParentHomeworkActivityBinding>() {

    override fun getViewBinding(): ParentHomeworkActivityBinding = ParentHomeworkActivityBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var homeworks = emptyList<GetHomeworkDetails>()

    private lateinit var dayStrip: DayStrip
    private val homeworkAdapter = HomeworkAdapter(::openHomework)
    private val homeworkRequest = LatestRequest<LocalDate> { day ->
        Constant.showLoading(this)
        appViewModel?.isHomeWorkDetails(accessToken, this, day.format(Constant.ddMMyyyy, Locale.ENGLISH))
    }

    override fun setupViews() {
        super.setupViews()
        takeChildOfNotification()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, Constant.isSelectedMenuName)
        keepContentAboveKeyboard()
        onBackPressedDispatcher.addCallback(this) { backToParentDashboard() }
        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        setupSearch()
        binding.rvHomework.adapter = homeworkAdapter
        binding.lytNothing.ghostRows.show(GhostRows.TASKS)

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isHomeWorkDetailsList?.observe(this, ::onLoaded)
        }
        val today = LocalDate.now()
        val days = generateSequence(today.minusMonths(MONTHS_BACK)) { it.plusDays(1) }.takeWhile { it <= today }
        dayStrip = DayStrip(binding.lytDays, days.toList()) { loadHomework() }
        loadHomework()
    }

    private fun setupSearch() {
        val button = binding.toolbarLayout.imgSearchToolBar
        button.contentDescription = getString(R.string.sc_hw_search_hint)
        binding.search.openWith(button)
        binding.search.edtSearch.setHint(R.string.sc_hw_search_hint)
        binding.search.edtSearch.doAfterTextChanged { if (homeworks.isNotEmpty()) showHomework() }
    }

    private fun loadHomework() {
        homeworks = emptyList()
        binding.search.close()
        binding.toolbarLayout.imgSearchToolBar.isVisible = false
        binding.lblDate.text = dayStrip.chosen.format("EEEE, dd MMM", ScPickerSheet.localeOf(this))
        showOnly(null)
        homeworkRequest.ask(dayStrip.chosen)
    }

    private fun onLoaded(answer: GetHomeworkData?) {
        Constant.hideLoading(this)
        if (!homeworkRequest.isAnswered()) return
        if (answer == null) {
            showOnly(binding.lytEmpty.root)
            binding.lytEmpty.showSign(
                getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::loadHomework
            )
            return
        }
        if (answer.status) addRewardPoints()
        // Gson leaves a list or text that the API did not send as null
        homeworks = if (answer.status) (answer.data as List<GetHomeworkDetails>?).orEmpty() else emptyList()
        if (homeworks.isEmpty()) {
            val message = (answer.message as String?).takeUnless { it.isNullOrBlank() }
            showNothing(message ?: getString(R.string.no_homework_found))
            return
        }
        binding.toolbarLayout.imgSearchToolBar.isVisible = true
        showHomework()
        highlightHomeworkOfNotification()
    }

    /** The homework of the day that fits the search. */
    private fun showHomework() {
        val search = binding.search.edtSearch.text.trim()
        val found = homeworks.filter { homework ->
            listOf<String?>(homework.subject_name, homework.title, homework.description)
                .any { it.orEmpty().contains(search, ignoreCase = true) }
        }
        homeworkAdapter.show(found)
        if (found.isEmpty()) showNothing(getString(R.string.no_matching_homework_found)) else showOnly(binding.rvHomework)
    }

    private fun showNothing(message: String) {
        binding.lytNothing.lblNothing.text = message
        showOnly(binding.lytNothing.root)
    }

    private fun showOnly(part: View?) {
        listOf(binding.rvHomework, binding.lytNothing.root, binding.lytEmpty.root)
            .forEach { it.isVisible = it === part }
    }

    private fun openHomework(homework: GetHomeworkDetails) {
        if (homework.is_unread) markAsRead(homework)
        HomeworkDetail.open(this, homework)
    }

    private fun markAsRead(homework: GetHomeworkDetails) {
        homework.is_unread = false
        showHomework()
        val request = JsonObject().apply {
            addProperty(APIKeyNames.type, Constant.HOMEWORK)
            addProperty(APIKeyNames.detail_id, homework.detail_id)
        }
        appViewModel?.isUpdateStatusCommunication(accessToken, request, this)
    }

    /** Back from the page of a homework that was marked as completed there. */
    override fun onResume() {
        super.onResume()
        val id = Constant.isCompletedHomeworkId ?: return
        Constant.isCompletedHomeworkId = null
        val completed = homeworks.find { it.id == id } ?: return
        completed.is_completed = true
        showHomework()
    }

    private fun addRewardPoints() {
        val request = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@HomeWork))
            addProperty(APIKeyNames.activity, Constant.add_points_homework)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_parent)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints(accessToken, request, this)
    }

    /** The homework a notification is about gets a colour for a moment. */
    private fun highlightHomeworkOfNotification() {
        val messageId = intent.getIntExtra(Constant.msg_id, NO_MESSAGE)
        if (messageId == NO_MESSAGE) return
        val index = homeworks.indexOfFirst { (it.id as String?)?.toIntOrNull() == messageId }
        if (index < 0) return
        binding.rvHomework.scrollToPosition(index)
        homeworkAdapter.highlight(homeworks[index])
        lifecycleScope.launch {
            delay(Constant.TIME_OUT)
            homeworkAdapter.highlight(null)
        }
    }

    private companion object {
        const val MONTHS_BACK = 6L
        const val NO_MESSAGE = -1
    }
}
