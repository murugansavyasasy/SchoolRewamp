package com.vs.schoolmessenger.Parent.CertificateRequest

import android.annotation.SuppressLint
import android.content.Intent
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.annotation.StringRes
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.CommonFileData
import com.vs.schoolmessenger.CommonScreens.FilesViewActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.LeaveRequests.colourWith
import com.vs.schoolmessenger.School.LeaveRequests.tintWith
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.CertificateViewActivityBinding
import com.vs.schoolmessenger.databinding.ItemCertificateFactBinding

/** One request, sent along in [Constant.isCertificateData]: how far it is, and its file once it is issued. */
class CertificateViewActivity : BaseActivity<CertificateViewActivityBinding>() {

    override fun getViewBinding() = CertificateViewActivityBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        val request = Constant.isCertificateData ?: return finish()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, request.type.orEmpty())
        showProgress(request)
        showFact(R.string.requested_on, request.requested_on.asDay(this, FULL_DAY))
        if (request.isIssued) showFact(R.string.certificated_date, request.issued_on.asDay(this, FULL_DAY))
        showFact(R.string.certificate_type, request.type)
        showFact(R.string.reason, request.reason)
    }

    private fun showProgress(request: CertificateListData) {
        binding.lytSteps.stackOnLargeText()
        binding.imgReceived.isSelected = true
        if (request.isIssued) showIssued(request) else showWaiting(request)
        binding.lblMessage.isVisible = binding.lblMessage.text.isNotEmpty()
    }

    private fun showWaiting(request: CertificateListData) {
        binding.imgStatus.setImageResource(R.drawable.ic_sc_tp_hourglass)
        binding.imgStatus.tintWith(R.color.one_view_waiting_text)
        binding.lblStatus.colourWith(R.color.one_view_waiting_text)
        // the API says where a waiting request stands
        binding.lblStatus.text = request.status.orEmpty().ifBlank { getString(R.string.sc_cert_being_processed) }
        binding.lblMessage.text = request.message.orEmpty().ifBlank {
            getString(R.string.the_management_has_recived_your_request_and_it_is_currently_being_process)
        }
    }

    private fun showIssued(request: CertificateListData) {
        binding.imgStatus.setImageResource(R.drawable.ic_sc_check_bold_white)
        binding.imgStatus.isSelected = true
        binding.viewRunsOn.isInvisible = true
        binding.lblStatus.setText(R.string.sc_cert_issued)
        binding.lblStatus.colourWith(R.color.sc_primary_strong)
        binding.lblMessage.text = request.message.orEmpty().trim()
        binding.lytCertificate.isVisible = true
        binding.btnView.setOnClickListener { openFile(request.url.orEmpty()) }
        showPreview(request.url.orEmpty())
    }

    @SuppressLint("SetJavaScriptEnabled") // the online viewer does not work without it
    private fun showPreview(url: String) = binding.webCertificate.run {
        settings.javaScriptEnabled = true
        settings.domStorageEnabled = true
        settings.loadWithOverviewMode = true
        settings.useWideViewPort = true
        webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                binding.barCertificate.isVisible = false
            }
        }
        loadUrl(Constant.google_embredded_url + url)
    }

    override fun onDestroy() {
        binding.webCertificate.destroy()
        super.onDestroy()
    }

    private fun showFact(@StringRes name: Int, value: String?) {
        if (value.isNullOrBlank()) return
        val row = ItemCertificateFactBinding.inflate(layoutInflater, binding.lytFacts, true)
        row.lytFact.stackOnLargeText()
        if (isLargeText) row.lblValue.textAlignment = View.TEXT_ALIGNMENT_VIEW_START // under its name
        row.lblName.setText(name)
        row.lblValue.text = value.trim()
    }

    private fun openFile(url: String) {
        Constant.commonFileList.clear()
        Constant.commonFileList.add(CommonFileData(type = Constant.PDF, path = url))
        Constant.selectedFileIndex = 0
        startActivity(Intent(this, FilesViewActivity::class.java))
    }

    private companion object {
        const val FULL_DAY = "dd MMM yyyy"
    }
}
