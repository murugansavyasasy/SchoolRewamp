package com.vs.schoolmessenger.School.Library

import android.content.Intent
import android.view.View
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.FeeDetails.FeeState
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.Library.Adapter.LibBorrowerAdapter
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.GhostRows
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.databinding.LibraryIssuedBooksBinding

/** Who has which books: with a search, and all, the overdue or the soon due ones. */
class IssuedBooksActivity : BaseActivity<LibraryIssuedBooksBinding>() {

    private enum class Filter(@StringRes val label: Int, val state: FeeState?) {
        ALL(R.string.lib_all, null),
        OVERDUE(R.string.lib_overdue, FeeState.BAD),
        DUE_SOON(R.string.lib_due_in_7_days, FeeState.WAITING)
    }

    private var borrowers: List<LibBorrower>? = null
    private var message: String? = null
    private var isParent = false

    private lateinit var issuedBooks: IssuedBooksSource
    private lateinit var chips: LibChipRow<Filter>
    private val adapter = LibBorrowerAdapter(::openBorrower)

    override fun getViewBinding(): LibraryIssuedBooksBinding = LibraryIssuedBooksBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        isParent = LibUtils.isParent(this)
        showLibraryHeader(binding.toolbarLayout, binding.statusBarBackground, R.string.lib_issued_books, isParent)
        keepContentAboveKeyboard()
        binding.lytSummary.stackOnLargeText()
        binding.etSearch.root.setHint(if (isParent) R.string.lib_search_students else R.string.lib_search_staff)
        binding.etSearch.root.doAfterTextChanged { showBorrowers() }
        binding.rvBorrowers.adapter = adapter
        binding.lytNothing.ghostRows.show(GhostRows.BOOKS)
        chips = LibChipRow(binding.lytChips, Filter.values().map { it to it.label }, ::showBorrowers)
        issuedBooks = IssuedBooksSource(this, isParent, ::onLoaded)
        showBorrowers()
        issuedBooks.load()
    }

    private fun onLoaded(borrowers: List<LibBorrower>?, message: String?) {
        this.borrowers = borrowers
        this.message = message.takeIf { borrowers.isNullOrEmpty() }
        showBorrowers()
        if (borrowers != null) return
        showOnly(binding.lytEmpty.root)
        binding.lytEmpty.showSign(
            getString(R.string.Something_went_wrong_Please_try_again), icon = R.drawable.ic_sc_books_duo,
            onTryAgain = issuedBooks::load
        )
    }

    private fun showBorrowers() {
        val search = binding.etSearch.root.text.trim()
        val found = borrowers.orEmpty().mapNotNull { it.matching(search) }
        val byFilter = Filter.values().associateWith { filter ->
            if (filter.state == null) found else found.mapNotNull { it.withBooks { book -> book.state == filter.state } }
        }
        byFilter.forEach { (filter, some) -> chips.show(filter, some.size) }

        val shown = byFilter.getValue(chips.chosen).sortedBy { it.mostUrgentDays }
        val books = shown.sumOf { it.books.size }
        val people = if (isParent) R.plurals.lib_students_count else R.plurals.lib_staff_member_count
        binding.tvResultSummary.text = listOf(
            resources.getQuantityString(people, shown.size, shown.size),
            resources.getQuantityString(R.plurals.lib_books_count, books, books)
        ).joinToString(", ")
        adapter.show(shown)
        binding.lytNothing.lblNothing.text =
            message.takeUnless { it.isNullOrBlank() } ?: getString(R.string.lib_no_borrowers)
        showOnly(
            when {
                borrowers == null -> null
                shown.isEmpty() -> binding.lytNothing.root
                else -> binding.rvBorrowers
            }
        )
    }

    /** All books of a borrower who fits [search], else only the books that fit it. */
    private fun LibBorrower.matching(search: CharSequence): LibBorrower? {
        fun String?.fits() = orEmpty().contains(search, ignoreCase = true)
        return if (name.fits() || code.fits()) this else withBooks { it.name.fits() || it.ref.fits() }
    }

    private fun LibBorrower.withBooks(fits: (LibLoanBook) -> Boolean): LibBorrower? =
        books.filter(fits).takeIf { it.isNotEmpty() }?.let { copy(books = it) }

    private fun showOnly(part: View?) {
        listOf(binding.rvBorrowers, binding.lytNothing.root, binding.lytEmpty.root).forEach { it.isVisible = it === part }
    }

    /** The page shows all books of the borrower, also those that are filtered out here. */
    private fun openBorrower(borrower: LibBorrower) {
        val full = borrowers?.firstOrNull { it.id == borrower.id && it.name == borrower.name } ?: borrower
        startActivity(
            Intent(this, BorrowerActivity::class.java)
                .putExtra(LibUtils.EXTRA_BORROWER, Gson().toJson(full))
                .putExtra(LibUtils.EXTRA_IS_PARENT, isParent)
        )
    }
}
