package com.vs.schoolmessenger.School.Library

import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Library.Adapter.LibTransactionAdapter
import com.vs.schoolmessenger.School.Library.Adapter.LibTxnRow
import com.vs.schoolmessenger.School.Library.TransactionhistoryModel.LibraryTransactionData
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.OnDateSelectedListener
import com.vs.schoolmessenger.databinding.LibraryTransactionHistoryBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Transaction history (book-reports/transaction-history).
 *
 * Date filter card (shown by default, btnFilter shows / hides it):
 *  - Book Added  -> date_filter_type = "created"
 *  - Book Issued -> date_filter_type = "issue"
 *  - From / To   -> from_date / to_date (dd/MM/yyyy), sent on Apply
 *  - Clear       -> no from/to dates (full list for the selected type)
 * Switching Book Added / Book Issued calls the API straight away.
 * Search and the status chips work locally on the loaded list.
 */
class TransactionHistoryActivity : BaseActivity<LibraryTransactionHistoryBinding>() {

    /** Status chips under the filter card (null state = All). */
    private enum class Quick(val state: LibTxnState?) {
        ALL(null),
        RETURNED(LibTxnState.RETURNED),     // API status
        RENEWED(LibTxnState.RENEWED),       // API status
        LOST(LibTxnState.LOST),             // API status
        SCRAPPED(LibTxnState.SCRAPPED),     // API status
        OTHERS(LibTxnState.OTHERS)          // nothing above matched
    }

    companion object {
        private const val TYPE_CREATED = "created"   // Book Added
        private const val TYPE_ISSUE = "issue"       // Book Issued
    }

    private var appViewModel: App? = null
    private var isAccessToken: String = ""

    private var all: List<LibraryTransactionData> = emptyList()
    private var loaded = false

    // ---- date filter state ----
    private var dateFilterType = TYPE_CREATED
    private var fromDate: String? = null      // dd-MM-yyyy (picker format)
    private var toDate: String? = null        // dd-MM-yyyy
    private var appliedFrom: String? = null   // what the last API call used
    private var appliedTo: String? = null

    private lateinit var chipRow: LibChipRow<Quick>
    private lateinit var adapter: LibTransactionAdapter

    override fun getViewBinding(): LibraryTransactionHistoryBinding =
        LibraryTransactionHistoryBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        LibUtils.applyInsets(this, binding.main, binding.lytHeader)

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()
        // parent login -> child token, staff login -> staff token
        isAccessToken = LibUtils.accessToken(this, LibUtils.isParent(this))

        binding.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        // filter card is open by default; the filter icon toggles it
        binding.lytDateFilter.visibility = View.VISIBLE
        binding.btnFilter.setOnClickListener {
            binding.lytDateFilter.visibility =
                if (binding.lytDateFilter.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        setupDateFilter()

        chipRow = LibChipRow(
            binding.lytChips,
            listOf(
                Quick.ALL to getString(R.string.lib_all),
                Quick.RETURNED to getString(R.string.lib_returned),
                Quick.RENEWED to getString(R.string.lib_renewed),
                Quick.LOST to getString(R.string.lib_lost),
                Quick.SCRAPPED to getString(R.string.lib_scrapped),
                Quick.OTHERS to getString(R.string.lib_others)
            ),
            Quick.ALL
        ) { render() }

        adapter = LibTransactionAdapter { openDetail(it) }
        binding.rvTransactions.layoutManager = LinearLayoutManager(this)
        binding.rvTransactions.adapter = adapter
        binding.etSearch.doAfterTextChanged { render() }

        observe()
        load()
    }

    /* ------------------------------ date filter card ------------------------------ */

    /** default range when the switch is turned on: last 1 month up to today */
    private fun setDefaultRange() {
        val pickerFormat = SimpleDateFormat("dd-MM-yyyy", Locale.ENGLISH)
        val cal = Calendar.getInstance()
        toDate = pickerFormat.format(cal.time)
        cal.add(Calendar.MONTH, -1)
        fromDate = pickerFormat.format(cal.time)
    }

    private fun setupDateFilter() {
        // "Filter by date range" switch: OFF by default -> no dates sent
        binding.switchDateRange.apply {
            thumbTintList = null
            trackTintList = null
            setThumbDrawable(
                androidx.appcompat.content.res.AppCompatResources
                    .getDrawable(context, R.drawable.switch_thumb_fee)
            )
            setTrackDrawable(
                androidx.appcompat.content.res.AppCompatResources
                    .getDrawable(context, R.drawable.switch_track_fee)
            )
            isChecked = false
        }
        binding.lytDateRange.visibility = View.GONE
        binding.switchDateRange.setOnCheckedChangeListener { _, checked ->
            if (checked) setDefaultRange()
            binding.lytDateRange.visibility = if (checked) View.VISIBLE else View.GONE
            bindDateFilter()
            load()      // ON -> default range, OFF -> full list (no dates)
        }

        binding.tabBookAdded.setOnClickListener { selectType(TYPE_CREATED) }
        binding.tabBookIssued.setOnClickListener { selectType(TYPE_ISSUE) }

        binding.tvFromDate.setOnClickListener {
            showDatePickerDialogSelectedDate(this, fromDate, object : OnDateSelectedListener {
                override fun onDateSelected(date: String) {
                    fromDate = date
                    // keep To >= From
                    val to = toDate
                    if (to != null && (LibUtils.daysBetween(date, to) ?: 0) < 0) toDate = date
                    bindDateFilter()
                }
            })
        }
        binding.tvToDate.setOnClickListener {
            showDatePickerDialogSelectedDate(this, toDate ?: fromDate, object : OnDateSelectedListener {
                override fun onDateSelected(date: String) {
                    toDate = date
                    val from = fromDate
                    if (from != null && (LibUtils.daysBetween(from, date) ?: 0) < 0) fromDate = date
                    bindDateFilter()
                }
            })
        }

        binding.btnApply.setOnClickListener {
            if (fromDate == null || toDate == null) {
                Toast.makeText(this, getString(R.string.lib_select_both_dates), Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            load()
        }

        // Clear -> back to the default range (switch stays ON)
        binding.btnClear.setOnClickListener {
            setDefaultRange()
            bindDateFilter()
            load()
        }

        bindDateFilter()
    }

    /** Book Added / Book Issued changed -> new date_filter_type -> reload. */
    private fun selectType(type: String) {
        if (dateFilterType == type) return
        dateFilterType = type
        bindDateFilter()
        load()
    }

    private fun bindDateFilter() {
        styleTypeTab(binding.tabBookAdded, dateFilterType == TYPE_CREATED)
        styleTypeTab(binding.tabBookIssued, dateFilterType == TYPE_ISSUE)
        binding.tvFromDate.text = fromDate?.let { LibUtils.displayDate(it) }
        binding.tvToDate.text = toDate?.let { LibUtils.displayDate(it) }
    }

    private fun styleTypeTab(tab: TextView, selected: Boolean) {
        tab.backgroundTintList = ColorStateList.valueOf(
            if (selected) ContextCompat.getColor(this, R.color.lib_header) else Color.TRANSPARENT
        )
        tab.setTextColor(
            ContextCompat.getColor(this, if (selected) android.R.color.white else R.color.lib_text)
        )
    }

    /** dd-MM-yyyy (picker) -> dd/MM/yyyy (API) */
    private fun toApiDate(date: String?): String? {
        val d = LibUtils.parseDate(date) ?: return null
        return SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).format(d)
    }

    /* ------------------------------ API ------------------------------ */

    private fun load() {
        // from/to are sent only together (API rule); otherwise just the type
        val from = toApiDate(fromDate)
        val to = toApiDate(toDate)
        val sendDates = binding.switchDateRange.isChecked && from != null && to != null
        appliedFrom = if (sendDates) fromDate else null
        appliedTo = if (sendDates) toDate else null

        Constant.showLoading(this)
        appViewModel!!.gettransactionhistory(
            isAccessToken,
            dateFilterType,
            if (sendDates) from else null,
            if (sendDates) to else null,
            this
        )
    }

    private fun observe() {
        appViewModel!!.gettransactionhistory?.observe(this) { response ->
            Constant.hideLoading(this)
            loaded = true
            if (response == null) {
                Toast.makeText(
                    this, getString(R.string.something_went_wrong_please_try_again_later),
                    Toast.LENGTH_SHORT
                ).show()
            }
            all = response?.takeIf { it.status }?.data.orEmpty()
            binding.tvEmpty.text =
                response?.takeIf { !it.status }?.message?.takeIf { it.isNotBlank() }
                    ?: getString(R.string.lib_no_transactions)
            render()
        }
    }

    /* ------------------------------ list ------------------------------ */

    private fun matchesSearch(t: LibraryTransactionData, query: String): Boolean {
        if (query.isEmpty()) return true
        return listOf(t.bookName, t.bookNo, t.barcodeNumber, t.issuedTo, t.studentName, t.admNoEmpId)
            .any { it?.lowercase(Locale.ROOT)?.contains(query) == true }
    }

    private fun matchesQuick(t: LibraryTransactionData, q: Quick) =
        q.state == null || t.state == q.state

    private fun render() {
        val q = binding.etSearch.text?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()
        val base = all.filter { matchesSearch(it, q) }
        Quick.values().forEach { key ->
            val count = base.count { matchesQuick(it, key) }
            chipRow.setCount(key, count)
            // only statuses that have data get a chip ("All" is always shown)
            chipRow.setVisible(key, key == Quick.ALL || count > 0)
        }
        // selected chip has no data any more -> back to All
        if (chipRow.selected != Quick.ALL && base.none { matchesQuick(it, chipRow.selected) }) {
            chipRow.select(Quick.ALL)
        }

        val shown = base.filter { matchesQuick(it, chipRow.selected) }
            .sortedByDescending { LibUtils.parseDate(it.issuedOn)?.time ?: 0L }

        // group by issue month (list is already newest first)
        val rows = mutableListOf<LibTxnRow>()
        shown.groupBy { LibUtils.monthHeader(it.issuedOn) }.forEach { (month, items) ->
            rows += LibTxnRow.Header(month, items.size)
            items.forEach { rows += LibTxnRow.Item(it) }
        }
        adapter.submit(rows)

        LibUtils.showOrGone(binding.tvEmpty, loaded && shown.isEmpty())
        // dot on the filter icon while a date range is applied
        LibUtils.showOrGone(binding.vFilterDot, appliedFrom != null && appliedTo != null)
    }

    private fun openDetail(t: LibraryTransactionData) {
        startActivity(
            Intent(this, TransactionDetailActivity::class.java)
                .putExtra(LibUtils.EXTRA_TRANSACTION, Gson().toJson(t))
        )
    }
}
