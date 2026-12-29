package com.vs.schoolmessenger.School.Library

import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.databinding.ItemLibraryLoanBookBinding
import com.vs.schoolmessenger.databinding.LibraryBorrowerBinding

/** A borrower and every book they have, with its full details. */
class BorrowerActivity : BaseActivity<LibraryBorrowerBinding>() {

    override fun getViewBinding(): LibraryBorrowerBinding = LibraryBorrowerBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        showLibraryHeader(
            binding.toolbarLayout, binding.statusBarBackground, R.string.lib_borrower, LibUtils.isParent(this)
        )
        val borrower: LibBorrower? =
            Gson().fromJson(intent.getStringExtra(LibUtils.EXTRA_BORROWER), LibBorrower::class.java)
        if (borrower == null) {
            finish()
            return
        }
        showProfile(borrower)
        binding.tvLoansLabel.text = nameAndCount(R.string.lib_books_on_loan, borrower.books.size)
        borrower.books.sortedBy { it.daysLeft ?: Int.MAX_VALUE }.forEach(::addBook)
    }

    private fun showProfile(borrower: LibBorrower) {
        binding.tvName.text = LibUtils.clean(borrower.name)
        val number = if (borrower.isStaff) R.string.lib_employee_id else R.string.lib_admission_no
        binding.lytProfile.addFactIfSent(number, borrower.code)
        binding.lytProfile.addFactIfSent(
            R.string.lib_class_section, LibUtils.classSection(borrower.className, borrower.sectionName)
        )
    }

    private fun addBook(book: LibLoanBook) {
        val item = ItemLibraryLoanBookBinding.inflate(layoutInflater, binding.lytLoans, true)
        item.lytBook.lytBook.stackOnLargeText()
        item.lytBook.showBook(book)
        with(item.lytDetails) {
            addFactIfSent(R.string.lib_issued_on, libraryDay(book.issuedOn))
            addFactIfSent(R.string.lib_book_id, book.bookId)
            addFactIfSent(R.string.lib_category, book.category)
            addFactIfSent(R.string.lib_language, book.language)
            addFactIfSent(R.string.lib_shelf_no, book.shelf)
            addFactIfSent(R.string.lib_author, book.author)
            addFactIfSent(R.string.lib_publisher, book.publisher)
            addFactIfSent(R.string.lib_edition, book.edition)
            addFactIfSent(R.string.lib_classification, book.classification)
            addFactIfSent(R.string.lib_book_cost, book.cost)
        }
    }
}
