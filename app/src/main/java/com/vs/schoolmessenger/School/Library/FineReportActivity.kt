package com.vs.schoolmessenger.School.Library

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.view.View
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.Library.Adapter.LibFineAdapter
import com.vs.schoolmessenger.School.Library.FineAmountReportModel.LibraryFineAmountData
import com.vs.schoolmessenger.School.Library.FineAmountReportModel.LibraryFineAmountResponse
import com.vs.schoolmessenger.School.Library.PaymentDetailsModel.PaymentDetailsResponse
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScDateRangeDialog
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.addFact
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.toCalendar
import com.vs.schoolmessenger.Utils.toLocalDate
import com.vs.schoolmessenger.databinding.LibraryFineReportBinding
import java.util.Calendar

/** The paid fines (book-reports/fine-amount-report) with their total, and the receipt of each (library-payment-details). */
class FineReportActivity : BaseActivity<LibraryFineReportBinding>() {

    private var appViewModel: App? = null
    private var accessToken = ""

    private var payments: List<LibraryFineAmountData>? = null
    private var sums = LibFineSums(emptyList())
    private var message: String? = null

    /** From the first to the last chosen day of payment, null for all days. */
    private var days: LongRange? = null

    private val adapter = LibFineAdapter(::loadReceipt)

    override fun getViewBinding(): LibraryFineReportBinding = LibraryFineReportBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        val isParent = LibUtils.isParent(this)
        // parent login: the token of the child, staff login: the token of the staff member
        accessToken = LibUtils.accessToken(this, isParent)
        showLibraryHeader(binding.toolbarLayout, binding.statusBarBackground, R.string.lib_fine_report, isParent)
        binding.toolbarLayout.showLibraryButton(R.drawable.ic_sc_calendar_dots, R.string.lib_paid_on, ::pickDays)
        keepContentAboveKeyboard()
        binding.lytPaymentsTitle.stackOnLargeText()
        binding.tvNetCollected.shrinkOnLargeText(R.dimen.twenty_six_sp)
        binding.etSearch.root.setHint(R.string.lib_search_fines)
        binding.etSearch.root.doAfterTextChanged { showPayments() }
        binding.tvDateRange.isSelected = true
        binding.tvDateRange.setOnClickListener { setDays(null) }
        binding.rvFines.adapter = adapter
        binding.lytNothing.ghostRows.isVisible = false // the design has no outlines here

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.getfineamountreport?.observe(this, ::onLoaded)
            it.libpaymentdetails?.observe(this, ::openReceipt)
        }
        showPayments()
        load()
    }

    private fun load() {
        Constant.showLoading(this)
        val countryId = SharedPreference.getCountryId(this).takeIf { it > 0 } ?: DEFAULT_COUNTRY
        appViewModel?.getfineamountreport(accessToken, countryId.toString(), this)
    }

    private fun onLoaded(answer: LibraryFineAmountResponse?) {
        Constant.hideLoading(this)
        val paid = answer?.takeIf { it.status }?.data.orEmpty().sortedByDescending { LibUtils.parseDate(it.paidDate) }
        payments = paid.takeIf { answer != null }
        sums = LibFineSums(paid)
        message = answer?.message.takeIf { paid.isEmpty() }
        showPayments()
        if (answer != null) return
        showOnly(binding.lytEmpty.root)
        binding.lytEmpty.showSign(
            getString(R.string.Something_went_wrong_Please_try_again), icon = R.drawable.ic_sc_receipt_duo,
            onTryAgain = ::load
        )
    }

    private fun showPayments() {
        val search = binding.etSearch.root.text.trim()
        val shown = payments.orEmpty().filter { payment ->
            isInDays(payment) && listOf(
                payment.studentName, payment.staffName, payment.admNoEmpId,
                payment.bookName, payment.bookNo, payment.barcodeNumber
            ).any { it.orEmpty().contains(search, ignoreCase = true) }
        }
        showTotals(shown)
        adapter.show(shown, sums)
        binding.lytNothing.lblNothing.text =
            message.takeUnless { it.isNullOrBlank() } ?: getString(R.string.lib_no_fines)
        showOnly(
            when {
                payments == null -> binding.lytEmpty.root.takeIf { it.isVisible } // a search keeps "Try again"
                shown.isEmpty() -> binding.lytNothing.root
                else -> binding.rvFines
            }
        )
    }

    /** The page has no totals when an amount of the API cannot be read. */
    private fun showTotals(shown: List<LibraryFineAmountData>) {
        val paid = sums.paid(shown)
        binding.lytTotals.isVisible = paid != null
        binding.tvNetCollected.text = paid
        binding.lytTotalFacts.removeAllViews()
        sums.fines(shown)?.let { binding.lytTotalFacts.addFact(getString(R.string.lib_fines_charged), it) }
        sums.discounts(shown)?.let { binding.lytTotalFacts.addFact(getString(R.string.lib_discounts_given), it) }
        binding.tvPaymentsCount.text =
            resources.getQuantityString(R.plurals.lib_payments_count, shown.size, shown.size)
    }

    private fun showOnly(part: View?) {
        listOf(binding.rvFines, binding.lytNothing.root, binding.lytEmpty.root).forEach { it.isVisible = it === part }
        binding.lytSums.isVisible = part != null && part !== binding.lytEmpty.root
    }

    private fun isInDays(payment: LibraryFineAmountData): Boolean {
        val chosen = days ?: return true
        val paidOn = LibUtils.parseDate(payment.paidDate) ?: return false
        return paidOn.toCalendar().timeInMillis in chosen
    }

    private fun pickDays() = ScDateRangeDialog(this, getString(R.string.lib_paid_on), days?.first, days?.last) { from, to ->
        setDays(from..to)
    }.show()

    private fun setDays(days: LongRange?) {
        this.days = days
        binding.toolbarLayout.showLibraryFilterInUse(days != null)
        binding.tvDateRange.isVisible = days != null
        if (days != null) {
            binding.tvDateRange.text = getString(R.string.sc_leave_dates, dayInWords(days.first), dayInWords(days.last))
        }
        showPayments()
    }

    private fun dayInWords(time: Long): String = Calendar.getInstance().apply { timeInMillis = time }
        .toLocalDate().format("d MMM yyyy", ScPickerSheet.localeOf(this))

    /** The id of the receipt API is the closure_id of the payment. */
    private fun loadReceipt(payment: LibraryFineAmountData) {
        val closureId = LibUtils.clean(payment.closureId)?.toIntOrNull() ?: return
        Constant.showLoading(this)
        appViewModel?.libpaymentdetails(accessToken, closureId, this)
    }

    private fun openReceipt(answer: PaymentDetailsResponse?) {
        Constant.hideLoading(this)
        val url = answer?.takeIf { it.status }?.data?.firstOrNull { it.isNotBlank() }
        if (url == null) {
            showMessage(answer?.message.takeUnless { it.isNullOrBlank() } ?: getString(R.string.lib_receipt_failed))
            return
        }
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            showMessage(getString(R.string.lib_no_app_to_open))
        }
    }

    private fun showMessage(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    private companion object {
        const val DEFAULT_COUNTRY = 1 // when no country is stored
    }
}
