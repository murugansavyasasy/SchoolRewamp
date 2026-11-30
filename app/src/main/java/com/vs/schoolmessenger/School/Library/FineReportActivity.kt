package com.vs.schoolmessenger.School.Library

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.core.util.Pair
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.android.material.datepicker.CalendarConstraints
import com.google.android.material.datepicker.DateValidatorPointBackward
import com.google.android.material.datepicker.MaterialDatePicker
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Library.Adapter.LibFineAdapter
import com.vs.schoolmessenger.School.Library.FineAmountReportModel.LibraryFineAmountData
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.LibraryFineReportBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** Fine report (book-reports/fine-amount-report) + receipt (library-payment-details). */
class FineReportActivity : BaseActivity<LibraryFineReportBinding>() {

    private var appViewModel: App? = null
    private var isAccessToken: String = ""

    private var all: List<LibraryFineAmountData> = emptyList()
    private var loaded = false

    // paid-date range (start-of-day millis, local time), null = no range
    private var rangeFrom: Long? = null
    private var rangeTo: Long? = null

    private lateinit var adapter: LibFineAdapter

    override fun getViewBinding(): LibraryFineReportBinding =
        LibraryFineReportBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        LibUtils.applyInsets(this, binding.main, binding.lytHeader)

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()
        // parent login -> child token, staff login -> staff token
        isAccessToken = LibUtils.accessToken(this, LibUtils.isParent(this))
        binding.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }
        binding.imgCalendar.setOnClickListener { openDateRange() }
        binding.tvDateRange.setOnClickListener {
            rangeFrom = null
            rangeTo = null
            render()
        }

        adapter = LibFineAdapter { openReceipt(it) }
        binding.rvFines.layoutManager = LinearLayoutManager(this)
        binding.rvFines.adapter = adapter
        binding.etSearch.doAfterTextChanged { render() }

        observe()
        load()
    }

    private fun load() {
        Constant.showLoading(this)
        val countryId = SharedPreference.getCountryId(this).takeIf { it > 0 } ?: 1
        appViewModel!!.getfineamountreport(isAccessToken, countryId.toString(), this)
    }

    private fun observe() {
        appViewModel!!.getfineamountreport?.observe(this) { response ->
            Constant.hideLoading(this)
            loaded = true
            if (response == null) {
                Toast.makeText(
                    this, getString(R.string.something_went_wrong_please_try_again_later),
                    Toast.LENGTH_SHORT
                ).show()
            }
            all = response?.takeIf { it.status }?.data.orEmpty()
            if (response != null && !response.status && !response.message.isNullOrBlank()) {
                binding.tvEmpty.text = response.message
            }
            render()
        }

        appViewModel!!.libpaymentdetails?.observe(this) { response ->
            Constant.hideLoading(this)
            val url = response?.takeIf { it.status }?.data?.firstOrNull { it.isNotBlank() }
            if (url == null) {
                Toast.makeText(
                    this, response?.message?.takeIf { it.isNotBlank() }
                        ?: getString(R.string.lib_receipt_failed),
                    Toast.LENGTH_SHORT
                ).show()
                return@observe
            }
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(this, getString(R.string.lib_no_app_to_open), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun render() {
        val q = binding.etSearch.text?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()

        val shown = all.filter { f ->
            val hit = q.isEmpty() || listOf(
                f.studentName, f.staffName, f.admNoEmpId, f.bookName, f.bookNo, f.barcodeNumber
            ).any { it?.lowercase(Locale.ROOT)?.contains(q) == true }
            hit && inRange(f)
        }.sortedByDescending { LibUtils.parseDate(it.paidDate)?.time ?: 0L }

        // summary
        val symbol = all.firstNotNullOfOrNull {
            LibUtils.currencySymbol(it.fineAmount).ifEmpty { null }
        } ?: ""
        val fines = shown.sumOf { LibUtils.parseAmount(it.fineAmount) }
        val discounts = shown.sumOf { LibUtils.parseAmount(it.discountAmount) }
        binding.tvNetCollected.text = LibUtils.formatAmount(symbol, fines - discounts)
        binding.tvFinesCharged.text = LibUtils.formatAmount(symbol, fines)
        binding.tvDiscountsGiven.text = LibUtils.formatAmount(symbol, discounts)
        binding.tvPaymentsCount.text =
            resources.getQuantityString(R.plurals.lib_payments_count, shown.size, shown.size)

        // date range pill
        if (rangeFrom != null && rangeTo != null) {
            val fmt = SimpleDateFormat("d MMM yyyy", Locale.ENGLISH)
            binding.tvDateRange.text = "${fmt.format(Date(rangeFrom!!))} – ${fmt.format(Date(rangeTo!!))}"
            LibUtils.showOrGone(binding.tvDateRange, true)
        } else {
            LibUtils.showOrGone(binding.tvDateRange, false)
        }

        adapter.submit(shown)
        LibUtils.showOrGone(binding.tvEmpty, loaded && shown.isEmpty())
    }

    private fun inRange(f: LibraryFineAmountData): Boolean {
        val from = rangeFrom ?: return true
        val to = rangeTo ?: return true
        val paid = LibUtils.parseDate(f.paidDate)?.let { LibUtils.startOfDay(it) } ?: return false
        return paid in from..to
    }

    private fun openDateRange() {
        val picker = MaterialDatePicker.Builder.dateRangePicker()
            .setTitleText(getString(R.string.lib_paid_on))
            .setCalendarConstraints(
                CalendarConstraints.Builder()
                    .setValidator(DateValidatorPointBackward.now())
                    .build()
            )
            .apply {
                val f = rangeFrom
                val t = rangeTo
                if (f != null && t != null) setSelection(Pair(localToUtc(f), localToUtc(t)))
            }
            .build()

        picker.addOnPositiveButtonClickListener { sel ->
            val start = sel.first ?: return@addOnPositiveButtonClickListener
            val end = sel.second ?: start
            rangeFrom = utcToLocalDay(start)
            rangeTo = utcToLocalDay(end)
            render()
        }
        picker.show(supportFragmentManager, "lib_fine_range")
    }

    /** MaterialDatePicker works in UTC midnight millis. */
    private fun utcToLocalDay(utcMillis: Long): Long {
        val utc = SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date(utcMillis))
        return LibUtils.startOfDay(LibUtils.parseDate(utc) ?: Date(utcMillis))
    }

    private fun localToUtc(localMillis: Long): Long {
        val day = SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH).format(Date(localMillis))
        return SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.parse(day)!!.time
    }

    private fun openReceipt(f: LibraryFineAmountData) {
        val closureId = LibUtils.clean(f.closureId)?.toIntOrNull() ?: return
        Constant.showLoading(this)
        // id = closure_id (receipt_id is no longer sent)
        appViewModel!!.libpaymentdetails(isAccessToken, closureId, this)
    }
}
