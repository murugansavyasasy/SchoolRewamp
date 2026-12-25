package com.vs.schoolmessenger.School.Attachment

import android.content.Intent
import android.view.View
import androidx.annotation.DrawableRes
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.gson.Gson
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Attachment.DataClass.AttachmentDataReport
import com.vs.schoolmessenger.School.PTM.Utils.PtmPopups
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.applyScLightHeader
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.databinding.AttachmentReportBinding

/** Files history: what was sent, with edit and delete where the API allows it. */
class AttachmentReport : BaseActivity<AttachmentReportBinding>() {

    override fun getViewBinding(): AttachmentReportBinding = AttachmentReportBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var accessToken = ""

    /** The schools of the dropdown, empty for someone who does not choose one. */
    private var schools = emptyList<StaffDetails>()
    private var school: StaffDetails? = null // null = all schools
    private var records = emptyList<AttachmentDataReport>()

    private val historyAdapter = AttachmentReportAdapter(::openRecord, ::openOptions)

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = binding.statusBarBackground)
        applyScLightHeader(binding.statusBarBackground)
        keepContentAboveKeyboard()
        setupSchools()
        setupSearch()
        binding.rcyAttachment.adapter = historyAdapter
        binding.lblTryAgain.setOnClickListener { loadHistory() }

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isAttachmentReportResponse?.observe(this) { answer ->
                Constant.hideLoading(this)
                // Gson leaves a list that the API did not send as null
                records = (answer?.data as List<AttachmentDataReport>?).orEmpty()
                binding.toolbarLayout.imgSearchToolBar.isVisible = records.isNotEmpty()
                showRecords(emptyMessage = answer?.message)
            }
            it.isDeleteAttachment?.observe(this) { answer -> onDeleted(answer?.status == true, answer?.message) }
        }
        loadHistory()
    }

    private fun setupSchools() {
        val user = SharedPreference.getUserDetails(this)
        val own = SharedPreference.getStaffDetails(this)
        val all = user?.staff_details.orEmpty()
        if (user?.staff_role != Constant.isStaffRole && all.size > 1) schools = all
        accessToken = (if (user?.staff_role == Constant.isStaffRole) own else all.firstOrNull())?.access_token.orEmpty()

        binding.toolbarLayout.lblParentToolBar.text = Constant.isSelectedMenuName
        binding.toolbarLayout.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.toolbarLayout.lblSchoolName.isVisible = schools.isEmpty()
        binding.toolbarLayout.lblSchoolName.text = own?.school_name

        binding.lblSchool.isVisible = schools.isNotEmpty()
        binding.lblSchool.setText(R.string.sc_nb_all_schools)
        binding.lblSchool.setOnClickListener {
            val names = listOf(getString(R.string.sc_nb_all_schools)) + schools.map(StaffDetails::school_name)
            ScDropdown.show(it, names, selected = schools.indexOf(school) + 1) { i ->
                school = schools.getOrNull(i - 1)
                binding.lblSchool.text = names[i]
                // delete is sent with the token of the chosen school
                school?.let { chosen -> accessToken = chosen.access_token }
                binding.lytSearch.close()
                showRecords()
            }
        }
    }

    private fun setupSearch() {
        binding.toolbarLayout.imgSearchToolBar.contentDescription = getString(R.string.sc_fl_search)
        binding.lytSearch.openWith(binding.toolbarLayout.imgSearchToolBar)
        binding.lytSearch.edtSearch.setHint(R.string.sc_fl_search)
        binding.lytSearch.edtSearch.doAfterTextChanged { if (records.isNotEmpty()) showRecords() }
    }

    private fun loadHistory() {
        Constant.showLoading(this)
        appViewModel?.getAttachmentListReport(accessToken, this)
    }

    /**
     * The records of the chosen school that fit the search. The API sends those of all schools at once.
     * [emptyMessage] is what the API says about an empty history, null when it gave no answer.
     */
    private fun showRecords(emptyMessage: String? = null) {
        val search = binding.lytSearch.edtSearch.text.toString().trim()
        val ofSchool = records.filter { school == null || it.school_id == school?.school_id }
        val found = ofSchool.filter { record ->
            listOf<String?>(record.title, record.description, record.sent_by)
                .any { it.orEmpty().contains(search, ignoreCase = true) }
        }
        historyAdapter.show(found)
        binding.rcyAttachment.isVisible = found.isNotEmpty()
        binding.lytEmpty.isVisible = found.isEmpty()
        when {
            found.isNotEmpty() -> return
            records.isEmpty() -> showEmpty(
                emptyMessage ?: getString(R.string.something_went_wrong_please_try_again_later),
                R.drawable.ic_sc_file_text_duo, canTryAgain = emptyMessage == null
            )

            ofSchool.isEmpty() -> showEmpty(getString(R.string.no_list_found), R.drawable.ic_sc_file_text_duo)
            else -> showEmpty(getString(R.string.sc_fl_no_match, search), R.drawable.ic_sc_search, isSearch = true)
        }
    }

    private fun showEmpty(
        text: String, @DrawableRes icon: Int, canTryAgain: Boolean = false, isSearch: Boolean = false
    ) {
        binding.lblEmpty.text = text
        binding.imgEmpty.setImageResource(icon)
        binding.lblTryAgain.isVisible = canTryAgain
        binding.lblEmptyHelp.isVisible = isSearch
    }

    private fun openRecord(record: AttachmentDataReport) = FilesDetail.open(this, record)

    private fun openOptions(record: AttachmentDataReport, button: View) {
        val options = buildList {
            if (record.can_edit) add(R.string.edit to { editRecord(record) })
            if (record.can_delete) add(R.string.delete to { askToDelete(record) })
        }
        ScDropdown.show(button, options.map { getString(it.first) }, selected = -1) { options[it].second() }
    }

    private fun editRecord(record: AttachmentDataReport) {
        Constant.isClickEdit = true
        startActivity(
            Intent(this, Attachment::class.java).putExtra(Constant.attachment_data, Gson().toJson(record))
        )
    }

    private fun askToDelete(record: AttachmentDataReport) = PtmPopups.confirm(
        this, getString(R.string.confirmation), getString(R.string.are_you_sure_want_to_delete)
    ) {
        Constant.showLoading(this)
        val request = JsonObject().apply { addProperty(APIKeyNames.id, record.id) }
        appViewModel?.isAttachmentDelete(accessToken, request, this)
    }

    private fun onDeleted(isDone: Boolean, message: String?) {
        Constant.hideLoading(this)
        if (isDone) {
            loadHistory()
        } else {
            PtmPopups.message(
                this, getString(R.string.fail),
                message ?: getString(R.string.something_went_wrong_please_try_again_later)
            )
        }
    }
}
