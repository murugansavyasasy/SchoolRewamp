package com.vs.schoolmessenger.School.Library

import android.content.Intent
import android.view.View
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.google.android.material.tabs.TabLayout
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.Library.Adapter.LibTransactionAdapter
import com.vs.schoolmessenger.School.Library.TransactionhistoryModel.LibraryTransactionData
import com.vs.schoolmessenger.School.Library.TransactionhistoryModel.LibraryTransactionResponse
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.GhostRows
import com.vs.schoolmessenger.Utils.LatestRequest
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.pickDay
import com.vs.schoolmessenger.databinding.LibraryTransactionHistoryBinding
import java.time.LocalDate
import java.util.Locale

/**
 * Every book that was added or issued (book-reports/transaction-history). The type and the days are asked from the API;
 * the search and the status work on the loaded list.
 */
class TransactionHistoryActivity : BaseActivity<LibraryTransactionHistoryBinding>() {

    /** [type] is the date_filter_type of the API; without days it sends the full list. */
    private data class Request(val type: String, val from: LocalDate?, val to: LocalDate?)

    private var appViewModel: App? = null
    private var transactions: List<LibraryTransactionData> = emptyList()
    private var message: String? = null

    private var type = TYPE_CREATED
    private var from = LocalDate.now()
    private var to = LocalDate.now()

    private lateinit var chips: LibChipRow<LibTxnState?>
    private val adapter = LibTransactionAdapter(::openDetail)

    private val request = LatestRequest<Request> {
        Constant.showLoading(this)
        // parent login: the token of the child, staff login: the token of the staff member
        val accessToken = LibUtils.accessToken(this, LibUtils.isParent(this))
        appViewModel?.gettransactionhistory(accessToken, it.type, it.from.forApi(), it.to.forApi(), this)
    }

    override fun getViewBinding(): LibraryTransactionHistoryBinding =
        LibraryTransactionHistoryBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        showLibraryHeader(
            binding.toolbarLayout, binding.statusBarBackground, R.string.lib_transaction_history, LibUtils.isParent(this)
        )
        binding.toolbarLayout.showLibraryButton(R.drawable.ic_sc_sliders_bold, R.string.lib_filter_transactions) {
            binding.lytDateFilter.isVisible = !binding.lytDateFilter.isVisible
        }
        keepContentAboveKeyboard()
        binding.etSearch.root.setHint(R.string.lib_search_transactions)
        binding.etSearch.root.doAfterTextChanged { if (transactions.isNotEmpty()) showTransactions() }
        binding.rvTransactions.adapter = adapter
        binding.lytNothing.ghostRows.show(GhostRows.LOANS)
        binding.tvAllCount.text = nameAndCount(R.string.lib_all, 0)
        val states = LibTxnState.values().map { it to it.label }
        chips = LibChipRow(binding.lytChips, listOf(null to R.string.lib_all) + states, ::showTransactions)

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.gettransactionhistory?.observe(this, ::onLoaded)
        }
        setupFilter()
        load()
    }

    private fun setupFilter() {
        if (isLargeText) { // room for a name on two lines
            binding.tabTypes.updateLayoutParams { height = resources.getDimensionPixelSize(R.dimen.fourty_eight_sp) }
        }
        binding.tabTypes.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
            override fun onTabSelected(tab: TabLayout.Tab) {
                type = if (tab.position == 0) TYPE_CREATED else TYPE_ISSUE
                load()
            }

            override fun onTabUnselected(tab: TabLayout.Tab) = Unit
            override fun onTabReselected(tab: TabLayout.Tab) = Unit
        })
        binding.lytDateRange.stackOnLargeText()
        binding.rowDateRange.setOnClickListener { binding.switchDateRange.performClick() }
        binding.switchDateRange.setOnClickListener {
            val isOn = binding.switchDateRange.isChecked()
            binding.lytDateRange.isVisible = isOn
            binding.toolbarLayout.showLibraryFilterInUse(isOn)
            setDays(LocalDate.now().minusMonths(1), LocalDate.now()) // the last month at first
        }
        binding.tvFromDate.setOnClickListener {
            pickDay(from, first = null, last = LocalDate.now()) { setDays(it, maxOf(it, to)) }
        }
        binding.tvToDate.setOnClickListener {
            pickDay(to, first = null, last = LocalDate.now()) { setDays(minOf(from, it), it) }
        }
    }

    private fun setDays(from: LocalDate, to: LocalDate) {
        this.from = from
        this.to = to
        binding.tvFromDate.text = from.inWords()
        binding.tvToDate.text = to.inWords()
        load()
    }

    private fun LocalDate.inWords() = format("d MMM yyyy", ScPickerSheet.localeOf(this@TransactionHistoryActivity))

    private fun LocalDate?.forApi(): String? = this?.format("dd/MM/yyyy", Locale.ENGLISH)

    private fun load() {
        transactions = emptyList()
        showOnly(null)
        val hasDays = binding.switchDateRange.isChecked()
        request.ask(Request(type, from.takeIf { hasDays }, to.takeIf { hasDays }))
    }

    private fun onLoaded(answer: LibraryTransactionResponse?) {
        Constant.hideLoading(this)
        if (!request.isAnswered()) return
        transactions = answer?.takeIf { it.status }?.data.orEmpty()
        message = answer?.message.takeIf { transactions.isEmpty() }
        showTransactions()
        if (answer != null) return
        showOnly(binding.lytEmpty.root)
        binding.lytEmpty.showSign(
            getString(R.string.Something_went_wrong_Please_try_again), icon = R.drawable.ic_sc_books_duo,
            onTryAgain = ::load
        )
    }

    private fun showTransactions() {
        val search = binding.etSearch.root.text.trim()
        val found = transactions.filter {
            listOf(it.bookName, it.bookNo, it.barcodeNumber, it.issuedTo, it.studentName, it.admNoEmpId)
                .any { text -> text.orEmpty().contains(search, ignoreCase = true) }
        }
        // a status without books has no chip
        if (chips.chosen != null && found.none { it.state == chips.chosen }) chips.choose(null)
        chips.show(null, found.size)
        LibTxnState.values().forEach { state ->
            val count = found.count { it.state == state }
            chips.show(state, count, isVisible = count > 0)
        }

        val shown = found.filter { chips.chosen == null || it.state == chips.chosen }
        adapter.show(shown)
        binding.lytNothing.lblNothing.text =
            message.takeUnless { it.isNullOrBlank() } ?: getString(R.string.lib_no_transactions)
        showOnly(if (shown.isEmpty()) binding.lytNothing.root else binding.rvTransactions)
    }

    private fun showOnly(part: View?) {
        listOf(binding.rvTransactions, binding.lytNothing.root, binding.lytEmpty.root)
            .forEach { it.isVisible = it === part }
        binding.scrollChips.isVisible = part === binding.rvTransactions
        binding.tvAllCount.isVisible = part === binding.lytNothing.root
    }

    private fun openDetail(transaction: LibraryTransactionData) = startActivity(
        Intent(this, TransactionDetailActivity::class.java)
            .putExtra(LibUtils.EXTRA_TRANSACTION, Gson().toJson(transaction))
            .putExtra(LibUtils.EXTRA_IS_PARENT, LibUtils.isParent(this))
    )

    private companion object {
        const val TYPE_CREATED = "created"   // Book Added
        const val TYPE_ISSUE = "issue"       // Book Issued
    }
}
