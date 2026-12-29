package com.vs.schoolmessenger.Parent.FeeDetails

import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.databinding.FeeDetailsBinding

/**
 * The fee page of the school, with the windows, files and UPI apps it opens.
 * Create it in onCreate, because it registers for the picked files. [onPaymentFinished] tells if it is paid.
 */
class FeePaymentPage(
    private val activity: ComponentActivity,
    private val binding: FeeDetailsBinding,
    private val onPaymentFinished: (isPaid: Boolean) -> Unit
) {
    private val popups = ArrayDeque<WebView>()
    private var address = ""
    private var isFirstLoad = true
    private var hasFailed = false

    private var onFilesPicked: ValueCallback<Array<Uri>>? = null
    private val filePicker = activity.registerForActivityResult(StartActivityForResult()) { result ->
        onFilesPicked?.onReceiveValue(pickedFiles(result))
        onFilesPicked = null
    }

    fun open(address: String) {
        this.address = address
        setUp(binding.webPayment)
        load()
    }

    /** Starts again: the windows of a payment that is not finished are closed. */
    fun refresh() {
        closeAllPopups()
        isFirstLoad = true
        binding.webPayment.reload()
    }

    /** False when there is nothing left to go back to. */
    fun goBack(): Boolean {
        if (closePopup()) return true
        if (!binding.webPayment.canGoBack()) return false
        binding.webPayment.goBack()
        return true
    }

    fun destroy() {
        closeAllPopups()
        binding.lytPages.removeView(binding.webPayment)
        binding.webPayment.destroy()
    }

    private fun load() {
        isFirstLoad = true
        if (address.isBlank()) showFailed() else binding.webPayment.loadUrl(address)
    }

    @SuppressLint("SetJavaScriptEnabled") // the payment page only works with it
    private fun setUp(page: WebView) {
        page.settings.apply {
            javaScriptEnabled = true
            javaScriptCanOpenWindowsAutomatically = true
            domStorageEnabled = true
            databaseEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            setSupportMultipleWindows(true)
            loadWithOverviewMode = true
            useWideViewPort = true
            setSupportZoom(true)
            builtInZoomControls = false
            displayZoomControls = false
            layoutAlgorithm = WebSettings.LayoutAlgorithm.SINGLE_COLUMN
            cacheMode = WebSettings.LOAD_DEFAULT
        }
        page.scrollBarStyle = View.SCROLLBARS_OUTSIDE_OVERLAY
        page.isScrollbarFadingEnabled = true
        page.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        page.webChromeClient = Windows()
        page.webViewClient = Pages()
    }

    private fun closePopup(): Boolean {
        val popup = popups.removeLastOrNull() ?: return false
        binding.lytPages.removeView(popup)
        popup.destroy()
        binding.lytPageLoading.isVisible = false // it can be closed while it still loads
        return true
    }

    private fun closeAllPopups() {
        while (popups.isNotEmpty()) closePopup()
    }

    private fun showLoading() {
        hasFailed = false
        binding.feePageLoading.isVisible = isFirstLoad
        binding.lytPageLoading.isVisible = true
        binding.lytPageFailed.root.isVisible = false
        binding.lytPages.isVisible = true
    }

    private fun showFailed() {
        binding.lytPages.isVisible = false // the web view shows an error page of its own
        binding.lytPageFailed.showSign(
            activity.getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::load
        )
    }

    private fun onLoaded(url: String) {
        binding.lytPageLoading.isVisible = false
        if (hasFailed) return
        isFirstLoad = false
        if (!binding.lytPayment.isVisible) return // another tab is open
        when {
            url.contains(PAID) -> onPaymentFinished(true)
            url.contains(NOT_PAID) -> onPaymentFinished(false)
        }
    }

    /** Once a payment runs, the pages of the bank show their own errors. */
    private fun onFailed() {
        hasFailed = true
        binding.lytPageLoading.isVisible = false
        if (isFirstLoad) showFailed()
    }

    private fun openUpiApp(address: Uri): Boolean {
        if (address.scheme !in UPI_SCHEMES) return false
        try {
            activity.startActivity(Intent(Intent.ACTION_VIEW, address))
        } catch (e: ActivityNotFoundException) {
            activity.showPaymentResult(
                isGood = false, R.string.error, R.string.check_if_you_have_upi_apps_installed_or_not
            )
        }
        return true
    }

    private fun pickedFiles(result: ActivityResult): Array<Uri>? {
        val data = result.data.takeIf { result.resultCode == Activity.RESULT_OK } ?: return null
        val several = data.clipData ?: return data.data?.let { arrayOf(it) }
        return Array(several.itemCount) { several.getItemAt(it).uri }
    }

    private inner class Pages : WebViewClient() {
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = openUpiApp(request.url)

        override fun onPageStarted(view: WebView, url: String, favicon: Bitmap?) = showLoading()

        override fun onPageFinished(view: WebView, url: String) = onLoaded(url)

        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
            if (request.isForMainFrame) onFailed()
        }
    }

    private inner class Windows : WebChromeClient() {
        override fun onProgressChanged(view: WebView, newProgress: Int) {
            binding.barPage.progress = newProgress
        }

        override fun onShowFileChooser(
            webView: WebView, filePathCallback: ValueCallback<Array<Uri>>, fileChooserParams: FileChooserParams
        ): Boolean {
            onFilesPicked?.onReceiveValue(null)
            onFilesPicked = filePathCallback
            return try {
                filePicker.launch(fileChooserParams.createIntent())
                true
            } catch (e: ActivityNotFoundException) {
                onFilesPicked = null
                false
            }
        }

        override fun onCreateWindow(
            view: WebView, isDialog: Boolean, isUserGesture: Boolean, resultMsg: Message
        ): Boolean {
            val transport = resultMsg.obj as? WebView.WebViewTransport ?: return false
            val popup = WebView(activity)
            setUp(popup)
            binding.lytPages.addView(
                popup,
                FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            )
            popups.addLast(popup)
            transport.webView = popup
            resultMsg.sendToTarget()
            return true
        }

        override fun onCloseWindow(window: WebView) {
            closePopup()
        }
    }

    private companion object {
        val UPI_SCHEMES = setOf("upi", "tez", "gpay", "phonepe", "paytmmp")

        // the addresses the fee page ends on, spelled like the page does
        const val PAID = "/#/paymentsucccess/success"
        const val NOT_PAID = "/#/paymentsucccess/failed"
    }
}
