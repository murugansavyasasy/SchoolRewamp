package com.vs.schoolmessenger.Parent.Noticeboard

import android.view.View
import androidx.activity.addCallback
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.Noticeboard.Adapter.NoticeAdapter
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.NoticeBoard.Model.NoticeBoardStaffResponse
import com.vs.schoolmessenger.School.NoticeBoard.Model.NoticeStaffData
import com.vs.schoolmessenger.School.QuizExam.showNoMatch
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.GhostRows
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.backToParentDashboard
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.Utils.takeChildOfNotification
import com.vs.schoolmessenger.databinding.ParentReceivedBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The notices of the school for the chosen child. */
class NoticeBoard : BaseActivity<ParentReceivedBinding>() {

    override fun getViewBinding(): ParentReceivedBinding = ParentReceivedBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var notices = emptyList<NoticeStaffData>()
    private val noticeAdapter = NoticeAdapter(::openNotice)

    override fun setupViews() {
        super.setupViews()
        takeChildOfNotification()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, Constant.isSelectedMenuName)
        keepContentAboveKeyboard()
        onBackPressedDispatcher.addCallback(this) { backToParentDashboard() }
        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        setupSearch()
        binding.rvReceived.adapter = noticeAdapter
        binding.lytNothing.ghostRows.show(GhostRows.NOTICES)

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isNoticeBoardReport?.observe(this, ::onLoaded)
        }
        loadNotices()
    }

    private fun setupSearch() {
        val button = binding.toolbarLayout.imgSearchToolBar
        button.contentDescription = getString(R.string.sc_nb_search_hint)
        button.isVisible = false
        binding.search.openWith(button)
        binding.search.edtSearch.setHint(R.string.sc_nb_search_hint)
        binding.search.edtSearch.doAfterTextChanged { showFound() }
    }

    private fun loadNotices() {
        showOnly(null)
        Constant.showLoading(this)
        appViewModel?.isNoticeBoardReport(accessToken, this)
    }

    private fun onLoaded(answer: NoticeBoardStaffResponse?) {
        Constant.hideLoading(this)
        if (answer == null) {
            showOnly(binding.lytEmpty.root)
            binding.lytEmpty.showSign(
                getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::loadNotices
            )
            return
        }
        // Gson leaves a list or text that the API did not send as null
        notices = if (answer.status) (answer.data as List<NoticeStaffData>?).orEmpty() else emptyList()
        binding.toolbarLayout.imgSearchToolBar.isVisible = notices.isNotEmpty()
        if (notices.isEmpty()) {
            binding.lytNothing.lblNothing.text =
                (answer.message as String?)?.takeUnless { it.isBlank() } ?: getString(R.string.no_data_found)
            showOnly(binding.lytNothing.root)
            return
        }
        showFound()
        addRewardPoints()
        highlightNoticeOfNotification()
    }

    /** The notices that fit the search. */
    private fun showFound() {
        if (notices.isEmpty()) return
        val query = binding.search.edtSearch.text.trim()
        val found = notices.filter { notice ->
            listOf<String?>(notice.title, notice.description, notice.dayText(this), notice.postedTime)
                .any { it.orEmpty().contains(query, ignoreCase = true) }
        }
        noticeAdapter.show(found)
        showOnly(if (found.isEmpty()) binding.lytEmpty.root else binding.rvReceived)
        if (found.isEmpty()) binding.lytEmpty.showNoMatch(getString(R.string.sc_nt_not_found))
    }

    private fun openNotice(notice: NoticeStaffData) = ParentNoticeDetail.open(
        this, NoticePage(notice.title, notice.description, notice.created_on, notice.sent_by, notice.files)
    )

    private fun showOnly(part: View?) {
        listOf(binding.rvReceived, binding.lytNothing.root, binding.lytEmpty.root).forEach { it.isVisible = it === part }
    }

    private fun addRewardPoints() {
        val request = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@NoticeBoard))
            addProperty(APIKeyNames.activity, Constant.add_points_view_noticeboard)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_parent)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints(accessToken, request, this)
    }

    /** The notice a notification is about gets a colour for a moment. Its header_id is the id of the notice. */
    private fun highlightNoticeOfNotification() {
        val id = intent.getStringExtra(Constant.header_id) ?: return
        val index = notices.indexOfFirst { it.id == id }
        if (index < 0) return
        binding.rvReceived.scrollToPosition(index)
        noticeAdapter.highlight(notices[index])
        lifecycleScope.launch {
            delay(Constant.TIME_OUT)
            noticeAdapter.highlight(null)
        }
    }
}
