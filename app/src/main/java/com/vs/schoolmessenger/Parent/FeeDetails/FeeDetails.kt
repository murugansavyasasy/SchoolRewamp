package com.vs.schoolmessenger.Parent.FeeDetails

import android.content.Intent
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.addCallback
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.core.view.marginEnd
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.tabs.TabLayout
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.CommonFileData
import com.vs.schoolmessenger.CommonScreens.FilesViewActivity
import com.vs.schoolmessenger.Parent.FeeDetails.Model.FeeInvoiceResponse
import com.vs.schoolmessenger.Parent.FeeDetails.Model.FeeInvoiceResponse.InvoiceData
import com.vs.schoolmessenger.Parent.FeeDetails.Model.InvoiceDetailsResponse
import com.vs.schoolmessenger.Parent.FeeDetails.Model.OnlinePaymentData
import com.vs.schoolmessenger.Parent.FeeDetails.Model.OnlinePaymentResponse
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProof.FeePaymentProof
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.GhostRows
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.Utils.takeChildOfNotification
import com.vs.schoolmessenger.databinding.FeeDetailsBinding

/** The fees of the child: the fee page of the school, the receipts and the online payments. */
class FeeDetails : BaseActivity<FeeDetailsBinding>() {

    override fun getViewBinding(): FeeDetailsBinding = FeeDetailsBinding.inflate(layoutInflater)

    private enum class Tab(@StringRes val title: Int, @StringRes val search: Int?) {
        PAYMENT(R.string.payment, null),
        RECEIPTS(R.string.receipt, R.string.sc_fee_search_receipts),
        TRANSACTIONS(R.string.all_transaction, R.string.sc_fee_search_transactions)
    }

    private var appViewModel: App? = null
    private var accessToken = ""
    private var paymentPage: FeePaymentPage? = null
    private var receipts = emptyList<InvoiceData>()
    private var payments = emptyList<OnlinePaymentData>()
    private var openedReceiptNo = ""

    private val receiptAdapter = FeeReceiptAdapter(::openReceipt)
    private val paymentAdapter = OnlinePaymentAdapter(::checkStatus)

    private val tab: Tab
        get() = Tab.values().getOrElse(binding.tabFees.selectedTabPosition) { Tab.PAYMENT }

    override fun setupViews() {
        super.setupViews()
        takeChildOfNotification()
        showParentHeader(binding.toolbarLayout, binding.statusBarBackground, Constant.isSelectedMenuName)
        keepContentAboveKeyboard()
        accessToken = SharedPreference.getChildDetails(this)?.access_token.orEmpty()
        binding.search.openWith(binding.toolbarLayout.imgSearchToolBar)
        binding.search.edtSearch.doAfterTextChanged { showList() }
        setupTabs()
        setupPaymentPage()
        binding.btnViewProof.setOnClickListener { startActivity(Intent(this, FeePaymentProof::class.java)) }

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isFeeInvoices?.observe(this, ::onReceiptsLoaded)
            it.getisInvoiceDetails?.observe(this, ::onReceiptLoaded)
            it.isOnlinePaymentResponse?.observe(this, ::onPaymentsLoaded)
            it.isPaymentStatusResponse?.observe(this) { onStatusChecked() }
        }
        showTab()
    }

    override fun onDestroy() {
        paymentPage?.destroy()
        super.onDestroy()
    }

    // region Tabs

    private fun setupTabs() {
        Tab.values().forEach { binding.tabFees.addTab(binding.tabFees.newTab().setText(it.title)) }
        binding.tabFees.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                receipts = emptyList()
                payments = emptyList()
                binding.search.close()
                showTab()
            }

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
    }

    private fun showTab() {
        Constant.hideLoading(this)
        val isPayment = tab == Tab.PAYMENT
        binding.lytPayment.isVisible = isPayment
        binding.lytLists.isVisible = !isPayment
        binding.lytProofBar.isVisible = tab == Tab.TRANSACTIONS
        binding.toolbarLayout.imgSearchToolBar.isVisible = tab == Tab.TRANSACTIONS
        tab.search?.let {
            binding.search.edtSearch.setHint(it)
            binding.toolbarLayout.imgSearchToolBar.contentDescription = getString(it)
        }
        showRefresh(isPayment)
        if (!isPayment) loadList()
    }

    /** The name of the child ends where the button starts. */
    private fun showRefresh(isShown: Boolean) {
        binding.btnRefresh.isVisible = isShown
        binding.btnRefresh.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        val searchIcon = resources.getDimensionPixelSize(R.dimen.fourty)
        val refresh = binding.btnRefresh.measuredWidth + binding.btnRefresh.marginEnd
        binding.toolbarLayout.lytTitleAndName.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            marginEnd = if (isShown) maxOf(refresh, searchIcon) else searchIcon
        }
    }

    private fun loadList() {
        showOnly(null)
        Constant.showLoading(this)
        if (tab == Tab.RECEIPTS) {
            binding.rvFees.adapter = receiptAdapter
            appViewModel?.getStudentInvoices(accessToken, this)
        } else {
            binding.rvFees.adapter = paymentAdapter
            appViewModel?.isOnlinePayment(accessToken, this)
        }
    }

    // endregion

    // region Payment

    private fun setupPaymentPage() {
        val child = SharedPreference.getChildDetails(this)
        val address = Constant.isGlobalVariableData?.fees_url.orEmpty() // the API leaves two places to fill in
            .replace(Constant.isStudentID, child?.child_id.orEmpty())
            .replace(Constant.isSchoolID, child?.school_id.orEmpty())
        val page = FeePaymentPage(this, binding, ::onPaymentFinished)
        paymentPage = page
        page.open(address)

        if (isLargeText) binding.btnRefresh.text = null // only the icon fits next to a large name
        binding.btnRefresh.contentDescription = getString(R.string.refresh)
        binding.btnRefresh.setOnClickListener { page.refresh() }
        onBackPressedDispatcher.addCallback(this) {
            if (tab == Tab.PAYMENT && page.goBack()) return@addCallback
            isEnabled = false
            onBackPressedDispatcher.onBackPressed()
        }
    }

    private fun onPaymentFinished(isPaid: Boolean) {
        if (isPaid) {
            addRewardPoints()
            showPaymentResult(
                isGood = true, R.string.payment_done, R.string.payment_successful_view_download_receipt_on_receipt_tab
            )
        } else {
            showPaymentResult(isGood = false, R.string.payment_failed, R.string.please_try_again_later)
        }
    }

    private fun addRewardPoints() {
        val request = JsonObject().apply {
            addProperty(APIKeyNames.mobile_number, SharedPreference.getMobileNumber(this@FeeDetails))
            addProperty(APIKeyNames.activity, Constant.add_points_pay_fees)
            addProperty(APIKeyNames.user_type, Constant.user_type_as_parent)
            addProperty(APIKeyNames.menu_id, Constant.SELECTED_MENU_ID)
        }
        appViewModel?.isAddRewardPoints("", request, this)
    }

    // endregion

    // region Receipts and transactions

    private fun onReceiptsLoaded(answer: FeeInvoiceResponse?) {
        if (tab != Tab.RECEIPTS) return
        receipts = answer?.takeIf { it.status }?.data.orEmpty()
        binding.toolbarLayout.imgSearchToolBar.isVisible = receipts.isNotEmpty()
        onListLoaded(answer != null, answer?.message, receipts.isNotEmpty())
        highlightReceipt()
    }

    private fun onPaymentsLoaded(answer: OnlinePaymentResponse?) {
        if (tab != Tab.TRANSACTIONS) return
        payments = answer?.takeIf { it.status }?.data.orEmpty()
        onListLoaded(answer != null, answer?.message, payments.isNotEmpty())
    }

    private fun onListLoaded(isAnswered: Boolean, message: String?, hasData: Boolean) {
        Constant.hideLoading(this)
        when {
            hasData -> showList()
            isAnswered -> showNothing(message.takeUnless { it.isNullOrBlank() } ?: getString(R.string.no_data_found))
            else -> {
                showOnly(binding.lytEmpty.root)
                binding.lytEmpty.showSign(
                    getString(R.string.Something_went_wrong_Please_try_again), onTryAgain = ::loadList
                )
            }
        }
    }

    /** The receipts or payments that fit the search. */
    private fun showList() {
        val query = binding.search.edtSearch.text.trim()
        fun fits(vararg texts: String?) = texts.any { it.orEmpty().contains(query, ignoreCase = true) }
        val hasFound = when {
            receipts.isNotEmpty() -> receipts.filter { fits(it.invoice_no, it.invoice_date, it.invoice_amount) }
                .also(receiptAdapter::show).isNotEmpty()

            payments.isNotEmpty() -> payments
                .filter { fits(it.order_id, it.total_amount, it.student_id, it.order_status) }
                .also(paymentAdapter::show).isNotEmpty()

            else -> return
        }
        if (hasFound) showOnly(binding.rvFees) else showNothing(getString(R.string.no_data_found), isSearch = true)
    }

    private fun showNothing(message: String, isSearch: Boolean = false) {
        binding.lytNothing.lblNothing.text = message
        binding.lytNothing.lblNothing.textAlignment =
            if (isSearch) View.TEXT_ALIGNMENT_CENTER else View.TEXT_ALIGNMENT_VIEW_START
        binding.lytNothing.ghostRows.show(if (tab == Tab.RECEIPTS) GhostRows.RECEIPTS else GhostRows.TRANSACTIONS)
        showOnly(binding.lytNothing.root)
    }

    private fun showOnly(part: View?) {
        listOf(binding.rvFees, binding.lytNothing.root, binding.lytEmpty.root).forEach { it.isVisible = it === part }
    }

    /** The receipt a notification is about gets a colour for a moment. */
    private fun highlightReceipt() {
        val receiptId = intent.getIntExtra(Constant.msg_id, -1)
        val index = receipts.indexOfFirst { it.id?.toIntOrNull() == receiptId }
        if (index < 0) return
        binding.rvFees.scrollToPosition(index)
        receiptAdapter.highlight(receipts[index])
        binding.rvFees.postDelayed({ receiptAdapter.highlight(null) }, Constant.TIME_OUT)
    }

    private fun openReceipt(receipt: InvoiceData) {
        openedReceiptNo = receipt.invoice_no.orEmpty()
        Constant.showLoading(this)
        appViewModel?.getInvoiceDetails(accessToken, receipt.id.orEmpty(), this)
    }

    private fun onReceiptLoaded(answer: InvoiceDetailsResponse?) {
        Constant.hideLoading(this)
        val link = answer?.takeIf { it.status }?.data?.firstOrNull()
        if (link.isNullOrBlank()) {
            val message = answer?.message.takeUnless { it.isNullOrBlank() }
                ?: getString(R.string.unable_to_fetch_invoice)
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            return
        }
        Constant.commonFileList.clear()
        Constant.commonFileList.add(CommonFileData(type = Constant.PDF, path = link))
        Constant.selectedFileIndex = 0
        startActivity(Intent(this, FilesViewActivity::class.java).putExtra(Constant.subjectName, openedReceiptNo))
    }

    private fun checkStatus(payment: OnlinePaymentData) {
        Constant.showLoading(this)
        val request = JsonObject().apply { addProperty("id", payment.id) }
        appViewModel?.isPaymentStatus(accessToken, request, this)
    }

    /** The list then shows the state the server has now. */
    private fun onStatusChecked() {
        if (tab == Tab.TRANSACTIONS) appViewModel?.isOnlinePayment(accessToken, this) else Constant.hideLoading(this)
    }

    // endregion
}
