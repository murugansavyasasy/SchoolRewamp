package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Reports

import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.CommonScreens.CommonFileData
import com.vs.schoolmessenger.CommonScreens.FilesViewActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewFileType
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewEmptyState
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Fee.OneViewDiscountAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Fee.OneViewFeeBreakdownAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Fee.OneViewOnlinePaymentAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Fee.OneViewReceiptAdapter
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewDiscountsData
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewFeeDetailsData
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewOnlinePayment
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewReceiptItem
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewFeeBar
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewMoneySum
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewOptionalParams
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.StudentOneViewFeeBinding

/**
 * Student One View → Fee (reporting URL, access token, country_id on every call).
 *  - Fee details tab: fee-details (totals, fee breakdown with payments) and discounts
 *  - Payments tab: receipts (fee_category chips: All / 1 school / 2 transport / 3 hostel) and
 *    online-payments
 * Each tab's 2 APIs are called only the first time that tab is opened; re-tapping a tab or
 * switching back to an already-loaded tab makes no call.
 *
 * NO money is calculated on the device — every amount is shown exactly as the API formats it
 * for the country (₹, $, KD ...). The totals bar uses paid_percentage from the API.
 */
class StudentOneViewFee : BaseActivity<StudentOneViewFeeBinding>() {

    companion object {
        const val EXTRA_STUDENT_ID = "student_id"
        const val EXTRA_ACADEMIC_YEAR_ID = "academic_year_id"
        const val EXTRA_SUBTITLE = "student_subtitle"     // "Name · Class – Section"

        // receipts fee_category values (API doc)
        private const val CATEGORY_SCHOOL = "1"
        private const val CATEGORY_TRANSPORT = "2"
        private const val CATEGORY_HOSTEL = "3"
    }

    override fun getViewBinding(): StudentOneViewFeeBinding {
        return StudentOneViewFeeBinding.inflate(layoutInflater)
    }

    private var appViewModel: App? = null
    private var isAccessToken: String = ""
    private var studentId = -1
    private var academicYearId = -1
    private var optionalParams = OneViewOptionalParams.NONE   // from One View (profile / StudentReport)
    private var countryId = 0

    // Each tab calls its 2 APIs only the first time it is opened (lazy, once).
    //  - Fee details: fee-details + discounts   - Payments: receipts + online-payments
    // A tab is marked loaded only when at least one of its calls succeeded, so a failed tab
    // retries when the user comes back to it from the other tab. Re-tapping the tab that is
    // already selected never calls anything.
    private var isDetailsTabSelected: Boolean? = null   // null = nothing selected yet
    private var detailsPending = 0
    private var paymentsPending = 0
    private var detailsLoaded = false
    private var paymentsLoaded = false
    private var detailsError: String? = null
    private var paymentsError: String? = null
    private var feeDetailsOk = false
    private var discountsOk = false
    private var receiptsOk = false
    private var onlineOk = false

    private var selectedCategory: String? = null     // null = All
    private lateinit var receiptAdapter: OneViewReceiptAdapter

    override fun setupViews() {
        super.setupViews()
        isToolBarPrimarySchool(
            mainViewId = R.id.main,
            statusBarBgView = binding.statusBarBackground
        )

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()

        isAccessToken = SharedPreference.getStaffDetails(this)?.access_token.orEmpty()
        countryId = SharedPreference.getCountryId(this)
        studentId = intent.getIntExtra(EXTRA_STUDENT_ID, -1)
        academicYearId = intent.getIntExtra(EXTRA_ACADEMIC_YEAR_ID, -1)
        optionalParams = OneViewOptionalParams.fromIntent(intent)   // is_older_details / fee_category_id

        // Toolbar: "Fee" + "Name · Class – Section"
        binding.toolbarLayout.lblParentToolBar.text = getString(R.string.one_view_fee)
        val subtitle = intent.getStringExtra(EXTRA_SUBTITLE).orEmpty()
        binding.toolbarLayout.lblSchoolName.text = subtitle
        binding.toolbarLayout.lblSchoolName.visibility =
            if (subtitle.isBlank()) View.GONE else View.VISIBLE
        binding.toolbarLayout.imgBack.setOnClickListener {
            onBackPressedDispatcher.onBackPressed()
        }

        binding.rcyFeeBreakdown.layoutManager = LinearLayoutManager(this)
        binding.rcyDiscounts.layoutManager = LinearLayoutManager(this)
        binding.rcyReceipts.layoutManager = LinearLayoutManager(this)
        binding.rcyOnlinePayments.layoutManager = LinearLayoutManager(this)
        receiptAdapter = OneViewReceiptAdapter { receipt -> openReceipt(receipt) }
        binding.rcyReceipts.adapter = receiptAdapter

        binding.tabFeeDetails.setOnClickListener { selectTab(details = true) }
        binding.tabPayments.setOnClickListener { selectTab(details = false) }

        binding.chipCategoryAll.setOnClickListener { selectCategory(null) }
        binding.chipCategorySchool.setOnClickListener { selectCategory(CATEGORY_SCHOOL) }
        binding.chipCategoryTransport.setOnClickListener { selectCategory(CATEGORY_TRANSPORT) }
        binding.chipCategoryHostel.setOnClickListener { selectCategory(CATEGORY_HOSTEL) }

        observeResponses()

        if (studentId == -1 || academicYearId == -1) {
            showError(getString(R.string.something_went_wrong_please_try_again_later))
            return
        }
        binding.lytNoData.visibility = View.GONE
        binding.svContent.visibility = View.VISIBLE
        selectTab(details = true)   // opens on Fee details → loads only its 2 APIs
    }

    // ---------------------------------------------------------------- loading (per tab, once)

    private fun loadFeeDetailsTab() {
        if (detailsLoaded || detailsPending > 0) return
        detailsPending = 2
        detailsError = null
        feeDetailsOk = false
        discountsOk = false
        Constant.showLoading(this)
        appViewModel!!.getOneViewFeeDetails(isAccessToken, studentId, academicYearId, countryId, optionalParams.feeCategoryId, this)
        appViewModel!!.getOneViewDiscounts(isAccessToken, studentId, academicYearId, countryId, optionalParams.isOlderDetails, this)
    }

    private fun loadPaymentsTab() {
        if (paymentsLoaded || paymentsPending > 0) return
        paymentsPending = 2
        paymentsError = null
        receiptsOk = false
        onlineOk = false
        Constant.showLoading(this)
        appViewModel!!.getOneViewReceipts(isAccessToken, studentId, academicYearId, countryId, selectedCategory, optionalParams.isOlderDetails, this)
        appViewModel!!.getOneViewOnlinePayments(isAccessToken, studentId, academicYearId, countryId, optionalParams.isOlderDetails, this)
    }

    private fun observeResponses() {
        appViewModel!!.oneViewFeeDetails?.observe(this) { response ->
            val data = response?.takeIf { it.status }?.data?.firstOrNull()
            if (data == null) detailsError = detailsError ?: errorText(response?.message)
            feeDetailsOk = data != null
            bindFeeDetails(data)
            onDetailsCallFinished()
        }

        appViewModel!!.oneViewDiscounts?.observe(this) { response ->
            val data = response?.takeIf { it.status }?.data?.firstOrNull()
            if (data == null) detailsError = detailsError ?: errorText(response?.message)
            discountsOk = data != null
            bindDiscounts(data)
            onDetailsCallFinished()
        }

        appViewModel!!.oneViewReceipts?.observe(this) { response ->
            val data = response?.takeIf { it.status }?.data?.firstOrNull()
            if (data == null) paymentsError = paymentsError ?: errorText(response?.message)
            bindReceipts(data?.receipts.orEmpty())
            if (paymentsPending > 0) {
                receiptsOk = data != null
                onPaymentsCallFinished()
            } else {
                // fee_category chip reload (Payments tab already loaded)
                hideLoadingIfIdle()
            }
        }

        appViewModel!!.oneViewOnlinePayments?.observe(this) { response ->
            val data = response?.takeIf { it.status }?.data?.firstOrNull()
            if (data == null) paymentsError = paymentsError ?: errorText(response?.message)
            onlineOk = data != null
            bindOnlinePayments(data?.payments.orEmpty())
            onPaymentsCallFinished()
        }
    }

    private fun onDetailsCallFinished() {
        if (detailsPending <= 0) return
        detailsPending--
        if (detailsPending > 0) return
        hideLoadingIfIdle()
        detailsLoaded = feeDetailsOk || discountsOk
        if (!detailsLoaded) showTabError(detailsError)
    }

    private fun onPaymentsCallFinished() {
        if (paymentsPending <= 0) return
        paymentsPending--
        if (paymentsPending > 0) return
        hideLoadingIfIdle()
        paymentsLoaded = receiptsOk || onlineOk
        if (!paymentsLoaded) showTabError(paymentsError)
    }

    private fun hideLoadingIfIdle() {
        if (detailsPending <= 0 && paymentsPending <= 0) Constant.hideLoading(this)
    }

    private fun errorText(message: String?): String =
        message?.takeIf { it.isNotBlank() } ?: getString(R.string.something_went_wrong_please_try_again_later)

    // Both calls of a tab failed: the tab shows its empty states, plus the API message.
    private fun showTabError(message: String?) {
        Toast.makeText(this, message ?: getString(R.string.no_data_found), Toast.LENGTH_SHORT).show()
    }

    // ---------------------------------------------------------------- tabs

    private fun selectTab(details: Boolean) {
        if (isDetailsTabSelected == details) return   // same tab tapped again → nothing
        isDetailsTabSelected = details
        binding.lytFeeDetails.visibility = if (details) View.VISIBLE else View.GONE
        binding.lytPayments.visibility = if (details) View.GONE else View.VISIBLE
        styleTab(binding.tabFeeDetails, details)
        styleTab(binding.tabPayments, !details)
        if (details) loadFeeDetailsTab() else loadPaymentsTab()
    }

    private fun styleTab(tab: TextView, selected: Boolean) {
        if (selected) {
            tab.setBackgroundResource(R.drawable.bg_one_view_segment_selected)
            tab.elevation = resources.displayMetrics.density
        } else {
            tab.background = null
            tab.elevation = 0f
        }
        tab.setTextColor(
            ContextCompat.getColor(this, if (selected) R.color.one_view_text else R.color.one_view_text_secondary)
        )
    }

    // ---------------------------------------------------------------- fee details tab

    private fun bindFeeDetails(data: OneViewFeeDetailsData?) {
        if (data == null) {
            binding.cardFeeTotals.visibility = View.GONE
            binding.lblBreakdownHeader.visibility = View.GONE
            binding.rcyFeeBreakdown.visibility = View.GONE
            OneViewEmptyState.show(binding.emptyFees, R.drawable.ic_one_view_fee,
                getString(R.string.one_view_fee_breakdown), getString(R.string.one_view_fee_no_fees))
            return
        }
        binding.cardFeeTotals.visibility = View.VISIBLE
        binding.lblFeeTotal.text = data.total_fee_amount.orDash()
        binding.lblTotalPaid.text = data.total_paid_amount.orDash()
        binding.lblTotalPending.text = data.total_pending_amount.orDash()
        binding.lblTotalDiscount.text = data.total_discount_amount.orDash()

        // Blue / orange / green bar + "Discount · x%": each amount ÷ total, exact (OneViewFeeBar).
        // Hidden if the amounts cannot be read safely or the total is 0.
        val split = OneViewFeeBar.split(
            data.total_fee_amount, data.total_paid_amount, data.total_pending_amount, data.total_discount_amount
        )
        OneViewFeeBar.bind(
            binding.lytFeePaidBar, binding.segTotalPaid, binding.segTotalPending, binding.segTotalDiscount,
            split, showLabels = true
        )
        binding.lblTotalDiscountLabel.text = if (split != null && split.discount.signum() > 0) {
            getString(R.string.one_view_discount_percent, OneViewMoneySum.percentLabel(split.discount))
        } else {
            getString(R.string.one_view_discount)
        }

        // "66.67% paid" pill: paid_percentage from the API; calculated share only if it is missing.
        val paidPct = data.paid_percentage?.trim()?.takeIf { it.isNotEmpty() }
            ?: split?.let { OneViewMoneySum.percentLabel(it.paid) }
        binding.lblFeePaidPercent.visibility = if (paidPct == null) View.GONE else View.VISIBLE
        binding.lblFeePaidPercent.text = paidPct?.let { getString(R.string.one_view_fee_paid_pct, it) }.orEmpty()

        val fees = data.fees.orEmpty()
        binding.lblBreakdownHeader.visibility = View.VISIBLE
        binding.rcyFeeBreakdown.adapter = OneViewFeeBreakdownAdapter(fees)
        binding.rcyFeeBreakdown.visibility = if (fees.isEmpty()) View.GONE else View.VISIBLE
        OneViewEmptyState.toggle(binding.emptyFees, fees.isEmpty(), R.drawable.ic_one_view_fee,
            getString(R.string.one_view_fee_breakdown), getString(R.string.one_view_fee_no_fees))
    }

    private fun bindDiscounts(data: OneViewDiscountsData?) {
        val list = data?.discounts.orEmpty()
        // "2 · ₹1,500.00": count from the API (list size as fallback) + total of discount_amount,
        // added exactly by OneViewMoneySum. If the total cannot be worked out safely, only the count.
        val count = data?.count?.trim()?.takeIf { it.isNotEmpty() } ?: list.size.toString()
        val total = if (list.isEmpty()) null else OneViewMoneySum.sum(list.map { it.discount_amount })
        binding.lblDiscountCount.text =
            if (total == null) count else getString(R.string.one_view_fee_count_total, count, total)
        binding.rcyDiscounts.adapter = OneViewDiscountAdapter(list)
        binding.rcyDiscounts.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
        binding.lytDiscountsCard.visibility = if (list.isEmpty()) View.GONE else View.VISIBLE
        OneViewEmptyState.toggle(binding.emptyDiscounts, list.isEmpty(), R.drawable.ic_one_view_tag,
            getString(R.string.one_view_fee_discounts), getString(R.string.one_view_fee_no_discounts))
    }

    // ---------------------------------------------------------------- payments tab

    private fun selectCategory(category: String?) {
        // Same chip again, or Payments still on its first load → no call
        if (category == selectedCategory || paymentsPending > 0) return
        selectedCategory = category
        styleChip(binding.chipCategoryAll, category == null)
        styleChip(binding.chipCategorySchool, category == CATEGORY_SCHOOL)
        styleChip(binding.chipCategoryTransport, category == CATEGORY_TRANSPORT)
        styleChip(binding.chipCategoryHostel, category == CATEGORY_HOSTEL)

        // Reload receipts for the picked fee_category (null = all)
        Constant.showLoading(this)
        appViewModel!!.getOneViewReceipts(isAccessToken, studentId, academicYearId, countryId, selectedCategory, optionalParams.isOlderDetails, this)
    }

    private fun styleChip(chip: TextView, selected: Boolean) {
        chip.setBackgroundResource(
            if (selected) R.drawable.bg_one_view_term_chip_selected else R.drawable.bg_one_view_term_chip
        )
        chip.setTextColor(
            ContextCompat.getColor(this, if (selected) R.color.white else R.color.one_view_text_secondary)
        )
    }

    private fun bindReceipts(receipts: List<OneViewReceiptItem>) {
        binding.lblReceiptCount.text = receipts.size.toString()
        // "Received" = total of the listed receipts' paid_amount (current fee_category chip).
        // The API sends no total, so OneViewMoneySum adds the formatted amounts exactly and
        // writes the total in the same currency style. If it cannot be sure (blank/unreadable
        // amount, mixed currencies) it returns null and the card is hidden — never a wrong total.
        val received = OneViewMoneySum.sum(receipts.map { it.paid_amount })
        binding.lblReceivedAmount.text = received.orEmpty()
        binding.cardReceived.visibility = if (received.isNullOrEmpty()) View.GONE else View.VISIBLE
        receiptAdapter.submit(receipts)
        binding.rcyReceipts.visibility = if (receipts.isEmpty()) View.GONE else View.VISIBLE
        binding.lytReceiptsCard.visibility = if (receipts.isEmpty()) View.GONE else View.VISIBLE
        OneViewEmptyState.toggle(binding.emptyReceipts, receipts.isEmpty(), R.drawable.ic_one_view_receipt,
            getString(R.string.one_view_fee_receipts), getString(R.string.one_view_fee_no_receipts))
    }

    private fun bindOnlinePayments(payments: List<OneViewOnlinePayment>) {
        binding.lblOnlineCount.text =
            if (payments.size == 1) getString(R.string.one_view_fee_one_payment)
            else getString(R.string.one_view_fee_n_payments, payments.size.toString())
        binding.rcyOnlinePayments.adapter = OneViewOnlinePaymentAdapter(payments)
        binding.rcyOnlinePayments.visibility = if (payments.isEmpty()) View.GONE else View.VISIBLE
        OneViewEmptyState.toggle(binding.emptyOnline, payments.isEmpty(), R.drawable.ic_one_view_card,
            getString(R.string.one_view_fee_online_payments), getString(R.string.one_view_fee_no_online))
    }

    /**
     * Eye icon → common FilesViewActivity with this one receipt (index 0), same as Certificates.
     *  - path ← invoice_path
     *  - type ← invoice_document_type via OneViewFileType (not sent / unknown → PDF).
     */
    private fun openReceipt(receipt: OneViewReceiptItem) {
        val path = receipt.invoice_path?.trim().orEmpty()
        if (path.isEmpty()) return
        val type = OneViewFileType.resolve(receipt.invoice_document_type)

        Constant.commonFileList.clear()
        Constant.commonFileList.add(CommonFileData(type = type, path = path))
        Constant.selectedFileIndex = 0
        Log.d("OneViewReceipt", "Opening $type: $path")
        startActivity(Intent(this, FilesViewActivity::class.java))
    }

    // ---------------------------------------------------------------- helpers

    private fun String?.orDash(): String =
        if (this.isNullOrBlank()) getString(R.string.one_view_empty_value) else this.trim()

    private fun showError(message: String) {
        binding.svContent.visibility = View.GONE
        binding.lytNoData.visibility = View.VISIBLE
        OneViewEmptyState.show(binding.emptyState, R.drawable.ic_one_view_fee, getString(R.string.one_view_fee), message)
    }
}
