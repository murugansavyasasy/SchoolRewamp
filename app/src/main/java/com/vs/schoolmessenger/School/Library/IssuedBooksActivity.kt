package com.vs.schoolmessenger.School.Library

import android.content.Intent
import android.content.res.ColorStateList
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.Library.Adapter.LibBorrowerAdapter
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.databinding.LibraryIssuedBooksBinding
import java.util.Locale

/** Issued books: Students / Staff tabs, search, All / Overdue / Due in 7 days. */
class IssuedBooksActivity : BaseActivity<LibraryIssuedBooksBinding>() {

    private enum class Filter { ALL, OVERDUE, DUE_SOON }

    private var appViewModel: App? = null
    private var isAccessToken: String = ""

    private var isStaffTab = false
    private var students: List<LibBorrower> = emptyList()
    private var staff: List<LibBorrower> = emptyList()
    private var pendingCalls = 0
    private var isParent = false

    private lateinit var chipRow: LibChipRow<Filter>
    private lateinit var adapter: LibBorrowerAdapter

    override fun getViewBinding(): LibraryIssuedBooksBinding =
        LibraryIssuedBooksBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        LibUtils.applyInsets(this, binding.main, binding.lytHeader)

        appViewModel = ViewModelProvider(this)[App::class.java]
        appViewModel!!.init()
        // parent login -> child token + students only, staff login -> staff token + staff only
        isParent = LibUtils.isParent(this)
        isAccessToken = LibUtils.accessToken(this, isParent)
        isStaffTab = !isParent

        // only one borrower type per login, so the Students / Staff switch is not needed
        (binding.tabStudents.parent as? View)?.visibility = View.GONE

        binding.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        chipRow = LibChipRow(
            binding.lytChips,
            listOf(
                Filter.ALL to getString(R.string.lib_all),
                Filter.OVERDUE to getString(R.string.lib_overdue),
                Filter.DUE_SOON to getString(R.string.lib_due_in_7_days)
            ),
            Filter.ALL
        ) { render() }

        adapter = LibBorrowerAdapter { openBorrower(it) }
        binding.rvBorrowers.layoutManager = LinearLayoutManager(this)
        binding.rvBorrowers.adapter = adapter

        binding.etSearch.doAfterTextChanged { render() }

        styleTabs()
        observe()
        load()
    }

    private fun load() {
        pendingCalls = 1
        Constant.showLoading(this)
        if (isParent) {
            appViewModel!!.getissuedbookstudents(isAccessToken, this)
        } else {
            appViewModel!!.getissuedbookstaff(isAccessToken, this)
        }
    }

    private fun observe() {
        if (isParent) {
            appViewModel!!.getissuedbookstudents?.observe(this) { response ->
                students = response?.takeIf { it.status }?.data.orEmpty().map { it.toBorrower() }
                onLoaded(response?.takeIf { !it.status }?.message)
            }
        } else {
            appViewModel!!.getissuedbookstaff?.observe(this) { response ->
                staff = response?.takeIf { it.status }?.data.orEmpty().map { it.toBorrower() }
                onLoaded(response?.takeIf { !it.status }?.message)
            }
        }
    }

    private fun onLoaded(errorMessage: String?) {
        pendingCalls = 0
        Constant.hideLoading(this)
        if (!errorMessage.isNullOrBlank()) binding.tvEmpty.text = errorMessage
        render()
    }

    private fun styleTabs() {
        fun style(tab: View, label: android.widget.TextView, badge: android.widget.TextView, on: Boolean) {
            tab.backgroundTintList = ColorStateList.valueOf(
                if (on) ContextCompat.getColor(this, android.R.color.white)
                else android.graphics.Color.TRANSPARENT
            )
            label.setTextColor(
                ContextCompat.getColor(this, if (on) R.color.lib_text else android.R.color.white)
            )
            badge.backgroundTintList = ColorStateList.valueOf(
                ContextCompat.getColor(this, if (on) R.color.lib_navy else R.color.lib_segment_badge)
            )
        }
        style(binding.tabStudents, binding.tvTabStudents, binding.tvTabStudentsCount, !isStaffTab)
        style(binding.tabStaff, binding.tvTabStaff, binding.tvTabStaffCount, isStaffTab)
        binding.etSearch.hint =
            getString(if (isStaffTab) R.string.lib_search_staff else R.string.lib_search_students)
    }

    /** Applies search + chip filter and refreshes list, counts and summary. */
    private fun render() {
        val source = if (isStaffTab) staff else students
        val query = binding.etSearch.text?.toString()?.trim()?.lowercase(Locale.ROOT).orEmpty()

        val searched = if (query.isEmpty()) source else source.mapNotNull { borrower ->
            val borrowerHit = listOf(borrower.name, borrower.code).any {
                it?.lowercase(Locale.ROOT)?.contains(query) == true
            }
            if (borrowerHit) borrower
            else {
                val books = borrower.books.filter { b ->
                    listOf(b.name, b.ref).any { it?.lowercase(Locale.ROOT)?.contains(query) == true }
                }
                if (books.isEmpty()) null else borrower.copy(books = books)
            }
        }

        fun withBooks(list: List<LibBorrower>, keep: (LibLoanBook) -> Boolean) =
            list.mapNotNull { br ->
                val books = br.books.filter(keep)
                if (books.isEmpty()) null else br.copy(books = books)
            }

        val overdue = withBooks(searched) { it.isOverdue }
        val dueSoon = withBooks(searched) { it.isDueSoon }

        chipRow.setCount(Filter.ALL, searched.size)
        chipRow.setCount(Filter.OVERDUE, overdue.size)
        chipRow.setCount(Filter.DUE_SOON, dueSoon.size)

        val shown = when (chipRow.selected) {
            Filter.ALL -> searched
            Filter.OVERDUE -> overdue
            Filter.DUE_SOON -> dueSoon
        }.sortedBy { it.mostUrgentDays }

        val bookCount = shown.sumOf { it.books.size }
        binding.tvResultSummary.text = LibUtils.joinDot(
            resources.getQuantityString(
                if (isStaffTab) R.plurals.lib_staff_member_count else R.plurals.lib_students_count,
                shown.size, shown.size
            ),
            resources.getQuantityString(R.plurals.lib_books_count, bookCount, bookCount)
        )

        adapter.submit(shown)
        LibUtils.showOrGone(binding.tvEmpty, shown.isEmpty() && pendingCalls == 0)
    }

    private fun openBorrower(borrower: LibBorrower) {
        // always pass the full borrower (not the filtered copy)
        val full = (if (borrower.isStaff) staff else students)
            .firstOrNull { it.id == borrower.id && it.name == borrower.name } ?: borrower
        startActivity(
            Intent(this, BorrowerActivity::class.java)
                .putExtra(LibUtils.EXTRA_BORROWER, Gson().toJson(full))
        )
    }
}
