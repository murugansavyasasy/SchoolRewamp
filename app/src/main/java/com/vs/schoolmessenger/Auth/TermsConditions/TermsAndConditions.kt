package com.vs.schoolmessenger.Auth.TermsConditions

import android.webkit.WebViewClient

import android.webkit.WebView

import android.webkit.WebResourceRequest

import android.webkit.WebResourceError

import android.graphics.Bitmap

import com.vs.schoolmessenger.Utils.SpotArt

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
        SpotArt.bind(
            binding.layoutWebErrorArt.root, R.drawable.ic_sc_clipboard_text_duo, R.color.sc_primary_soft,
            R.drawable.ic_sc_link_break_red
        )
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
            binding.lblWebErrorBody.text = getString(R.string.sc_web_error_body, request.url?.toString() ?: url)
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