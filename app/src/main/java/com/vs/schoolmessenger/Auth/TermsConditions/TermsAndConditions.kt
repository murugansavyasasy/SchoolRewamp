package com.vs.schoolmessenger.Auth.TermsConditions

import android.webkit.WebViewClient

import android.webkit.URLUtil
import android.webkit.WebView

import android.webkit.WebResourceRequest

import android.webkit.WebResourceError

import android.graphics.Bitmap
import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.StyleSpan
import androidx.core.content.ContextCompat

import com.vs.schoolmessenger.Utils.applyScLightHeader

import android.net.Uri
import android.util.Log
import android.view.View
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.BuildConfig
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.databinding.TermsAndConditionsBinding

class TermsAndConditions : BaseActivity<TermsAndConditionsBinding>(), View.OnClickListener {

    override fun getViewBinding(): TermsAndConditionsBinding {
        return TermsAndConditionsBinding.inflate(layoutInflater)
    }

    override fun setupViews() {
        super.setupViews()
        // Access a specific view using its ID
        isToolBarPrimarySchool(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )
        applyScLightHeader(binding.statusBarBackground)
        // The page art carries the SchoolChimes logo; a white-label build shows the page without it
        binding.imgWebErrorLogo.visibility = if (BuildConfig.BASE_APP) View.VISIBLE else View.GONE
        // Enable JavaScript
        val screen_name = intent.getStringExtra("screen_name") ?: ""
        binding.imgBack.setOnClickListener(this)

        var URL = ""
        binding.lblParentToolBar.text = when (screen_name) {
            "isTerms" -> {
                if (BuildConfig.BASE_APP) {
                    URL = BuildConfig.TERMS_URL
                } else {
                    val url = BuildConfig.TERMS_URL
                    URL = Uri.parse(url)
                        .buildUpon()
                        .appendQueryParameter("id", BuildConfig.SCHOOL_ID)
                        .build()
                        .toString()
                }
                getString(R.string.lblTermsCondition)
            }

            "isPrivacy" -> {
                if (BuildConfig.BASE_APP) {
                    URL = Constant.isGlobalVariableData?.privacy_policy ?: ""
                } else {
                    val url  = Constant.isGlobalVariableData?.wl_privacy?: ""
                    URL = Uri.parse(url)
                        .buildUpon()
                        .appendQueryParameter("id", BuildConfig.SCHOOL_ID)
                        .build()
                        .toString()
                }
                getString(R.string.privacy_policy)
            }

            "isAboutTheApp" -> {
                URL = Constant.isGlobalVariableData?.about_the_app ?: ""
                getString(R.string.about_the_app)

            }

            "HowToUse" -> {
                URL = Constant.isGlobalVariableData?.how_to_use ?: ""
                getString(R.string.how_to_use)
            }

            else -> ""
        }
        Log.d("URL",URL)
        // The link comes from the global-variables API; when none is sent, show the error view, not a blank page
        if (!URLUtil.isNetworkUrl(URL)) {
            binding.progressWeb.visibility = View.INVISIBLE
            binding.lblWebErrorBody.text = getString(R.string.something_went_wrong_please_try_again_later)
            binding.btnWebRetry.visibility = View.GONE // nothing to reload
            binding.scrollWebError.visibility = View.VISIBLE
            return
        }
        Constant.loadWebView(
            this,
            binding.webView,
            URL
        )
        // Redesign: the page's own loading bar / shimmer and a "Webpage not available" view replace the
        // global loader that loadWebView shows
        binding.webView.webViewClient = pageStateClient(URL)
        binding.btnWebRetry.setOnClickListener {
            binding.scrollWebError.visibility = View.GONE
            binding.webView.reload()
        }

    }

    private fun pageStateClient(url: String) = object : WebViewClient() {
        private var failed = false

        override fun onPageStarted(view: WebView, pageUrl: String, favicon: Bitmap?) {
            super.onPageStarted(view, pageUrl, favicon)
            failed = false
            binding.progressWeb.visibility = View.VISIBLE
            binding.shimmerWeb.visibility = View.VISIBLE
            binding.shimmerWeb.startShimmer()
        }

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            super.onReceivedError(view, request, error)
            if (!request.isForMainFrame) return
            failed = true
            // design: the failed URL (from the WebView request) in bold ink inside the message
            val link = request.url?.toString() ?: url
            val body = getString(R.string.sc_web_error_body, link)
            binding.lblWebErrorBody.text = SpannableString(body).apply {
                val start = body.indexOf(link)
                if (link.isNotEmpty() && start >= 0) {
                    setSpan(StyleSpan(Typeface.BOLD), start, start + link.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    setSpan(
                        ForegroundColorSpan(ContextCompat.getColor(this@TermsAndConditions, R.color.sc_ink)),
                        start, start + link.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
                    )
                }
            }
        }

        override fun onPageFinished(view: WebView, pageUrl: String) {
            super.onPageFinished(view, pageUrl)
            binding.progressWeb.visibility = View.INVISIBLE
            binding.shimmerWeb.stopShimmer()
            binding.shimmerWeb.visibility = View.GONE
            binding.scrollWebError.visibility = if (failed) View.VISIBLE else View.GONE
        }
    }

    override fun onClick(v: View?) {
        when (v?.id) {
            R.id.imgBack -> {
                finish()
            }
        }
    }
}