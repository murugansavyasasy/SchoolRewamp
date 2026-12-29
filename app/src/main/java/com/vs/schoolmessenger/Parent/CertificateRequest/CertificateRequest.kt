package com.vs.schoolmessenger.Parent.CertificateRequest

import android.app.Dialog
import android.content.Intent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.TextViewCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Dashboard.Parent.ParentDashboard
import com.vs.schoolmessenger.Parent.RequestLeave.show
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Repository.StatusMessageModel
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.LeaveRequests.colourWith
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScDropdown
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.Utils.showAsScSheet
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.CertificateRequestParentBinding
import com.vs.schoolmessenger.databinding.SheetCertificateSentBinding
import java.time.LocalDate

/** Asks the school for a certificate, and shows the requests sent before. */
class CertificateRequest : BaseActivity<CertificateRequestParentBinding>() {

    private var appViewModel: App? = null
    private var accessToken = ""
    private var types: List<String> = emptyList()
    private var type: String? = null
    private var isUrgent = false
    private var requests: List<CertificateListData> = emptyList()

    private var isLoadingTypes = false
    private var isLoadingHistory = false

    /** The missing reason is only pointed out once the parent has tried to send. */
    private var hasTriedToSend = false

    private val historyAdapter = CertificateRequestAdapter { request ->
        Constant.isCertificateData = request // read by CertificateViewActivity
        startActivity(Intent(this, CertificateViewActivity::class.java))
    }

    override fun getViewBinding() = CertificateRequestParentBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        // the name of the tapped menu; empty when a notification opens the page
        val title = Constant.isSelectedMenuName.ifBlank { getString(R.string.request_certificate) }
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, title)
        keepContentAboveKeyboard()
        binding.rcyHistory.adapter = historyAdapter
        binding.lytNone.lytGhosts.isVisible = false
        setupForm()
        setupSearch()
        showForm()

        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isCertificateType?.observe(this, ::onTypesAnswered)
            it.isCertificateRequestList?.observe(this, ::onHistoryAnswered)
            it.isSendCertificateRequest?.observe(this, ::onSent)
        }
        loadTypes()
        loadHistory()
    }

    // region Form

    private fun setupForm() {
        if (isLargeText) makeRoomForLargeText()
        binding.lblType.setOnClickListener { field ->
            if (types.isEmpty()) loadTypes()
            else ScDropdown.show(field, types, types.indexOf(type)) {
                type = types[it]
                showForm()
            }
        }
        binding.lblNotUrgent.setOnClickListener { pickUrgency(false) }
        binding.lblUrgent.setOnClickListener { pickUrgency(true) }
        binding.edtReason.doAfterTextChanged { showReasonError() }
        binding.btnRequest.setOnClickListener { send() }
    }

    /** A large label can take two lines: it stands above its field instead of on the border. */
    private fun makeRoomForLargeText() {
        binding.lytUrgency.stackOnLargeText()
        binding.viewHalves.isVisible = false
        binding.lblType.standUnder(binding.lblTypeLabel)
        binding.lytUrgency.standUnder(binding.lblUrgencyLabel)
        binding.edtReason.standUnder(binding.lblReasonLabel)
    }

    private fun View.standUnder(label: View) = updateLayoutParams<ConstraintLayout.LayoutParams> {
        topToTop = ConstraintLayout.LayoutParams.UNSET
        topToBottom = label.id
    }

    private fun pickUrgency(isUrgent: Boolean) {
        this.isUrgent = isUrgent
        showForm()
    }

    private fun showForm() {
        binding.lblType.text = type ?: getString(R.string.select_certificate)
        binding.lblType.colourWith(if (type == null) R.color.sc_ink_muted else R.color.sc_ink)
        binding.lblNotUrgent.showChoice(!isUrgent, R.color.sc_primary_soft, R.color.sc_primary_strong)
        binding.lblUrgent.showChoice(isUrgent, R.color.sc_ob_amber_soft, R.color.one_view_waiting_text)
        showReasonError()
    }

    private fun TextView.showChoice(isPicked: Boolean, @ColorRes soft: Int, @ColorRes strong: Int) {
        isSelected = isPicked
        setBackgroundColor(ContextCompat.getColor(context, if (isPicked) soft else R.color.white))
        colourWith(if (isPicked) strong else R.color.sc_ink)
        TextViewCompat.setCompoundDrawableTintList(
            this, ContextCompat.getColorStateList(context, if (isPicked) strong else R.color.sc_ink_muted)
        )
    }

    private fun reason() = binding.edtReason.text.toString().trim()

    private fun showReasonError() {
        val isMissing = hasTriedToSend && reason().isEmpty()
        binding.lblReasonError.isVisible = isMissing
        binding.edtReason.isActivated = isMissing
    }

    private fun send() {
        hasTriedToSend = true
        showReasonError()
        val picked = type ?: return loadTypes()
        if (reason().isEmpty()) return
        binding.edtReason.clearFocus()
        getSystemService<InputMethodManager>()?.hideSoftInputFromWindow(binding.edtReason.windowToken, 0)
        val request = JsonObject().apply {
            addProperty(APIKeyNames.requested_for, picked)
            addProperty(APIKeyNames.urgency_level, getString(if (isUrgent) R.string.urgent else R.string.not_urgent))
            addProperty(APIKeyNames.reason, reason())
        }
        Constant.showLoading(this)
        appViewModel?.sendCertificateRequest(accessToken, request, this)
    }

    private fun onSent(answer: StatusMessageModel?) {
        Constant.hideLoading(this)
        if (answer?.status != true) {
            EventPopups.failed(this, answer?.message, ::openDashboard)
            return
        }
        val dialog = Dialog(this, R.style.ScPickerSheet)
        val sheet = SheetCertificateSentBinding.inflate(layoutInflater)
        sheet.lblSentMessage.text = answer.message
        sheet.btnOk.setOnClickListener { dialog.dismiss() }
        dialog.setOnDismissListener { openDashboard() }
        dialog.showAsScSheet(this, sheet.root)
    }

    private fun openDashboard() {
        startActivity(Intent(this, ParentDashboard::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP))
        finish()
    }

    // endregion

    // region Loading

    private fun loadTypes() {
        isLoadingTypes = true
        Constant.showLoading(this)
        appViewModel?.getCertificateTypes(accessToken, this)
    }

    private fun loadHistory() {
        isLoadingHistory = true
        Constant.showLoading(this)
        appViewModel?.getCertificateRequestList(accessToken, this)
    }

    private fun stopLoading() {
        if (!isLoadingTypes && !isLoadingHistory) Constant.hideLoading(this)
    }

    private fun onTypesAnswered(answer: CertificatesTypesResponse?) {
        isLoadingTypes = false
        stopLoading()
        types = answer?.takeIf { it.status }?.data.orEmpty()
        type = types.firstOrNull()
        val message = answer?.message.orEmpty()
        binding.lblTypeError.text = message.ifBlank { getString(R.string.Something_went_wrong_Please_try_again) }
        binding.lblTypeError.isVisible = types.isEmpty()
        binding.lblType.isActivated = types.isEmpty()
        showForm()
    }

    private fun onHistoryAnswered(answer: CertificatesListResponse?) {
        isLoadingHistory = false
        stopLoading()
        requests = answer?.takeIf { it.status }?.data.orEmpty()
            .sortedByDescending { it.requestedDay ?: LocalDate.MIN }
        binding.toolbarLayout.imgSearchToolBar.isVisible = requests.isNotEmpty()
        if (requests.isEmpty()) binding.search.close()
        binding.lytHistory.isVisible = true
        when {
            requests.isNotEmpty() -> showHistory()
            answer == null -> showNone(getString(R.string.Something_went_wrong_Please_try_again), ::loadHistory)
            else -> showNone(answer.message.orEmpty().ifBlank { getString(R.string.no_certificate_found) })
        }
    }

    // endregion

    // region History

    private fun setupSearch() {
        binding.toolbarLayout.imgSearchToolBar.contentDescription = getString(R.string.sc_cert_search)
        binding.search.edtSearch.setHint(R.string.sc_cert_search)
        binding.search.openWith(binding.toolbarLayout.imgSearchToolBar)
        binding.search.edtSearch.doAfterTextChanged {
            binding.lytForm.isVisible = it.isNullOrBlank() // only the results while searching
            if (requests.isNotEmpty()) showHistory()
        }
    }

    private fun showHistory() {
        val words = binding.search.edtSearch.text.split(' ').filter { it.isNotBlank() }
        val found = requests.filter { request ->
            val texts = listOf(
                request.requested_on.asDay(this, "dd MMM yyyy"), request.requested_on,
                request.type, request.reason, request.status, request.urgency_level
            )
            words.all { word -> texts.any { it.orEmpty().contains(word, ignoreCase = true) } }
        }
        if (found.isEmpty()) showNone(getString(R.string.no_certificate_found))
        else {
            binding.lytNone.root.isVisible = false
            historyAdapter.show(found)
        }
    }

    private fun showNone(message: String, onTryAgain: (() -> Unit)? = null) {
        historyAdapter.show(emptyList())
        binding.lytNone.show(message, onTryAgain)
    }

    // endregion
}
