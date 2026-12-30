package com.vs.schoolmessenger.Parent.Communication

import android.view.View
import android.widget.Toast
import androidx.activity.addCallback
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.ConcatAdapter
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.Attachment.Adapter.ShowOlderAdapter
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.QuizExam.showNoMatch
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.GhostRows
import com.vs.schoolmessenger.Utils.ReadAndDateFilter
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.backToParentDashboard
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.Utils.takeChildOfNotification
import com.vs.schoolmessenger.databinding.ParentReceivedBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The voice and text messages the school sent for the chosen child; older ones come from the archive. */
class CommunicationParent : BaseActivity<ParentReceivedBinding>() {

    override fun getViewBinding(): ParentReceivedBinding = ParentReceivedBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var messages = emptyList<VoiceData>()
    private var hasAskedOlder = false

    private lateinit var filter: ReadAndDateFilter
    private lateinit var typeFilter: MessageTypeFilter
    private val player by lazy { MessagePlayer(this) }
    private val messageAdapter by lazy { MessageAdapter(player, onRead = ::markAsRead) }
    private val olderAdapter = ShowOlderAdapter(::loadOlder)

    override fun setupViews() {
        super.setupViews()
        takeChildOfNotification()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, Constant.isSelectedMenuName)
        keepContentAboveKeyboard()
        onBackPressedDispatcher.addCallback(this) { backToParentDashboard() }
        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        setupSearch()
        setupList()

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isGetCommmunicationlistload?.observe(this, ::onLoaded)
            it.isGetCommmunicationlist?.observe(this, ::onOlderLoaded)
        }
        loadMessages()
    }

    /** The filters open and close together with the search, and closing lets go of all of them. */
    private fun setupSearch() {
        filter = ReadAndDateFilter(binding.lytFilter, onChange = ::showFound)
        typeFilter = MessageTypeFilter(binding.lytFilter.lytStates, onChange = ::showFound)
        val button = binding.toolbarLayout.imgSearchToolBar
        button.contentDescription = getString(R.string.sc_am_search_hint)
        button.isVisible = false
        binding.search.openWith(button) { isOpen ->
            binding.lytFilter.root.isVisible = isOpen
            if (!isOpen) {
                filter.reset()
                typeFilter.reset()
            }
        }
        binding.search.edtSearch.setHint(R.string.sc_am_search_hint)
        binding.search.edtSearch.doAfterTextChanged { showFound() }
    }

    private fun setupList() {
        binding.rvReceived.adapter = ConcatAdapter(messageAdapter, olderAdapter)
        binding.lytNothing.lblNothing.updatePadding(bottom = resources.getDimensionPixelSize(R.dimen.eighteen))
        binding.lytNothing.ghostRows.show(GhostRows.MESSAGES)
        binding.lytNothing.btnOlder.root.setOnClickListener { loadOlder() }
    }

    private fun loadMessages() {
        showOnly(null)
        Constant.showLoading(this)
        appViewModel?.isGetCommmunicationlistload(accessToken, this)
    }

    private fun onLoaded(answer: VoiceDataResponse?) {
        Constant.hideLoading(this)
        if (answer == null) {
            showOnly(binding.lytEmpty.root)
            binding.lytEmpty.showSign(
                getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::loadMessages
            )
            return
        }
        messages = answer.records
        showMessages(answer)
        if (answer.status) addRewardPoints()
    }

    private fun loadOlder() {
        binding.search.edtSearch.text.clear()
        Constant.showLoading(this)
        appViewModel?.isGetCommmunicationlist(accessToken, this)
    }

    /** The older messages come after the others. Without an answer the button stays, to try again. */
    private fun onOlderLoaded(answer: VoiceDataResponse?) {
        Constant.hideLoading(this)
        if (answer == null) {
            Toast.makeText(this, R.string.Something_went_wrong_Please_try_again, Toast.LENGTH_SHORT).show()
            return
        }
        hasAskedOlder = true
        val older = answer.records.onEach { it.is_archive = true }
        olderAdapter.show(canShowOlder = false, message = answer.messageOrDefault.takeIf { older.isEmpty() })
        messages = messages + older
        showMessages(answer)
    }

    private val VoiceDataResponse.records: List<VoiceData>
        get() = if (status) data.orEmpty() else emptyList()

    private val VoiceDataResponse.messageOrDefault: String
        get() = message?.takeUnless { it.isBlank() } ?: getString(R.string.no_data_found)

    private fun showMessages(answer: VoiceDataResponse) {
        binding.toolbarLayout.imgSearchToolBar.isVisible = messages.isNotEmpty()
        if (messages.isEmpty()) {
            binding.lytNothing.lblNothing.text = answer.messageOrDefault
            binding.lytNothing.btnOlder.root.isVisible = !hasAskedOlder
            showOnly(binding.lytNothing.root)
            return
        }
        showFound()
        highlightMessageOfNotification()
    }

    /** The messages that fit the search and the filters. */
    private fun showFound() {
        if (messages.isEmpty()) return
        player.pause()
        val query = binding.search.edtSearch.text.trim()
        val found = messages.filter { message ->
            filter.fits(message.day, message.is_unread == true) && typeFilter.fits(message) &&
                    message.searchTexts().any { it.orEmpty().contains(query, ignoreCase = true) }
        }
        showCounts()
        messageAdapter.show(found)
        showOnly(if (found.isEmpty()) binding.lytEmpty.root else binding.rvReceived)
        if (found.isEmpty()) binding.lytEmpty.showNoMatch(getString(R.string.sc_msg_not_found))
    }

    /** What the parent can see; the content of a voice message is only an address. */
    private fun VoiceData.searchTexts() =
        listOf(title, content.takeUnless { isVoice }, type, dayText(this@CommunicationParent), time, sent_by)

    private fun showCounts() =
        filter.showCounts(all = messages.size, unread = messages.count { it.is_unread == true })

    private fun showOnly(part: View?) {
        listOf(binding.rvReceived, binding.lytNothing.root, binding.lytEmpty.root).forEach { it.isVisible = it === part }
    }

    private fun markAsRead(message: VoiceData) {
        showCounts()
        val request = JsonObject().apply {
            addProperty(APIKeyNames.type, message.type)
            addProperty(APIKeyNames.detail_id, message.id)
        }
        if (message.is_archive == true) appViewModel?.isUpdateStatusArchive(accessToken, request, this)
        else appViewModel?.isUpdateStatusCommunication(accessToken, request, this)
    }

    private fun addRewardPoints() {
        val request = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@CommunicationParent))
            addProperty(APIKeyNames.activity, Constant.add_points_messages)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_parent)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints(accessToken, request, this)
    }

    /** The message a notification is about gets a colour for a moment. */
    private fun highlightMessageOfNotification() {
        val headerId = intent.getStringExtra(Constant.header_id) ?: return
        val index = messages.indexOfFirst { it.header_id == headerId }
        if (index < 0) return
        binding.rvReceived.scrollToPosition(index)
        messageAdapter.highlight(messages[index])
        lifecycleScope.launch {
            delay(Constant.TIME_OUT)
            messageAdapter.highlight(null)
        }
    }

    override fun onPause() {
        player.pause()
        super.onPause()
    }

    override fun onDestroy() {
        player.release()
        super.onDestroy()
    }
}
