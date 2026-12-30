package com.vs.schoolmessenger.Parent.Attachment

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
import com.vs.schoolmessenger.School.Attachment.AttachmentReportAdapter
import com.vs.schoolmessenger.School.Attachment.DataClass.AttachmentDataReport
import com.vs.schoolmessenger.School.Attachment.DataClass.AttachmentReportResponse
import com.vs.schoolmessenger.School.Attachment.FilesDetail
import com.vs.schoolmessenger.School.Attachment.day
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

/** The files the school sent for the chosen child; older ones come from the archive. */
class Attachment : BaseActivity<ParentReceivedBinding>() {

    override fun getViewBinding(): ParentReceivedBinding = ParentReceivedBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""
    private var files = emptyList<AttachmentDataReport>()
    private var emptyMessage = ""
    private var hasAskedOlder = false

    private lateinit var filter: ReadAndDateFilter
    private val fileAdapter = AttachmentReportAdapter(onOpen = ::openFile, onRead = ::markAsRead)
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
            it.isAttachmentResponse?.observe(this, ::onLoaded)
            it.isAttachmentResponseArchive?.observe(this, ::onOlderLoaded)
        }
        loadFiles()
    }

    private fun setupSearch() {
        val button = binding.toolbarLayout.imgSearchToolBar
        button.contentDescription = getString(R.string.sc_fl_search)
        button.isVisible = false
        binding.search.openWith(button)
        binding.search.edtSearch.setHint(R.string.sc_fl_search)
        binding.search.edtSearch.doAfterTextChanged { if (files.isNotEmpty()) showFiles() }
    }

    private fun setupList() {
        filter = ReadAndDateFilter(binding.lytFilter, onChange = ::showFiles)
        binding.rvReceived.adapter = ConcatAdapter(fileAdapter, olderAdapter)
        binding.lytNothing.lblNothing.updatePadding(bottom = resources.getDimensionPixelSize(R.dimen.eighteen))
        binding.lytNothing.ghostRows.show(GhostRows.FILES)
        binding.lytNothing.btnOlder.root.setOnClickListener { loadOlder() }
    }

    private fun loadFiles() {
        showOnly(null)
        Constant.showLoading(this)
        appViewModel?.getAttachment(accessToken, this)
    }

    private fun onLoaded(answer: AttachmentReportResponse?) {
        Constant.hideLoading(this)
        if (answer == null) {
            showOnly(binding.lytEmpty.root)
            binding.lytEmpty.showSign(
                getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::loadFiles
            )
            return
        }
        files = answer.records
        emptyMessage = answer.messageOrDefault
        showFiles()
        if (files.isEmpty()) return
        addRewardPoints()
        highlightFileOfNotification()
    }

    private fun loadOlder() {
        binding.search.edtSearch.text.clear()
        Constant.showLoading(this)
        appViewModel?.getAttachmentArchive(accessToken, this)
    }

    /** The older files come after the others. Without an answer the button stays, to try again. */
    private fun onOlderLoaded(answer: AttachmentReportResponse?) {
        Constant.hideLoading(this)
        if (answer == null) {
            Toast.makeText(this, R.string.Something_went_wrong_Please_try_again, Toast.LENGTH_SHORT).show()
            return
        }
        hasAskedOlder = true
        val older = answer.records.onEach { it.is_archive = true }
        olderAdapter.show(canShowOlder = false, message = answer.messageOrDefault.takeIf { older.isEmpty() })
        files = files + older
        emptyMessage = answer.messageOrDefault
        showFiles()
    }

    private val AttachmentReportResponse.records: List<AttachmentDataReport>
        // Gson leaves a list that the API did not send as null
        get() = if (status) (data as List<AttachmentDataReport>?).orEmpty() else emptyList()

    private val AttachmentReportResponse.messageOrDefault: String
        get() = (message as String?).takeUnless { it.isNullOrBlank() } ?: getString(R.string.no_data_found)

    /** The files that fit the filter and the search. */
    private fun showFiles() {
        val query = binding.search.edtSearch.text.trim()
        val found = files.filter { file ->
            filter.fits(file.day, file.is_unread) &&
                    listOf<String?>(file.title, file.description, file.sent_by)
                        .any { it.orEmpty().contains(query, ignoreCase = true) }
        }
        binding.toolbarLayout.imgSearchToolBar.isVisible = files.isNotEmpty()
        binding.lytFilter.root.isVisible = files.isNotEmpty()
        showCounts()
        fileAdapter.show(found)
        if (found.isNotEmpty()) showOnly(binding.rvReceived)
        else showNothing(if (files.isEmpty()) emptyMessage else getString(R.string.no_data_found))
    }

    private fun showCounts() = filter.showCounts(all = files.size, unread = files.count { it.is_unread })

    private fun showNothing(message: String) {
        binding.lytNothing.lblNothing.text = message
        binding.lytNothing.btnOlder.root.isVisible = !hasAskedOlder
        showOnly(binding.lytNothing.root)
    }

    private fun showOnly(part: View?) {
        listOf(binding.rvReceived, binding.lytNothing.root, binding.lytEmpty.root).forEach { it.isVisible = it === part }
    }

    private fun openFile(file: AttachmentDataReport) = FilesDetail.open(this, file, isForChild = true)

    private fun markAsRead(file: AttachmentDataReport) {
        showCounts()
        val request = JsonObject().apply {
            addProperty(APIKeyNames.type, Constant.ATTACHMENT)
            addProperty(APIKeyNames.detail_id, file.id)
        }
        if (file.is_archive) appViewModel?.isUpdateStatusArchive(accessToken, request, this)
        else appViewModel?.isUpdateStatusCommunication(accessToken, request, this)
    }

    private fun addRewardPoints() {
        val request = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@Attachment))
            addProperty(APIKeyNames.activity, Constant.add_points_view_attachments)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_parent)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints(accessToken, request, this)
    }

    /** The file a notification is about gets a colour for a moment. */
    private fun highlightFileOfNotification() {
        val headerId = intent.getStringExtra(Constant.header_id) ?: return
        val index = files.indexOfFirst { it.header_id == headerId }
        if (index < 0) return
        binding.rvReceived.scrollToPosition(index)
        fileAdapter.highlight(files[index])
        lifecycleScope.launch {
            delay(Constant.TIME_OUT)
            fileAdapter.highlight(null)
        }
    }
}
