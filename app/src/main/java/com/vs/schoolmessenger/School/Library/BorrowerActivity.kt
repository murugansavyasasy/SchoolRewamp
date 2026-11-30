package com.vs.schoolmessenger.School.Library

import android.view.LayoutInflater
import android.view.View
import androidx.core.content.ContextCompat
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.databinding.ItemLibraryLoanBookBinding
import com.vs.schoolmessenger.databinding.LibraryBorrowerBinding

/** Borrower profile + every book on loan with its full details. */
class BorrowerActivity : BaseActivity<LibraryBorrowerBinding>() {

    override fun getViewBinding(): LibraryBorrowerBinding =
        LibraryBorrowerBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        LibUtils.applyInsets(this, binding.main, binding.lytHeader)
        binding.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val borrower = try {
            Gson().fromJson(intent.getStringExtra(LibUtils.EXTRA_BORROWER), LibBorrower::class.java)
        } catch (e: Exception) {
            null
        }
        if (borrower == null) {
            finish()
            return
        }
        bindProfile(borrower)
        bindBooks(borrower)
    }

    private fun bindProfile(b: LibBorrower) {
        binding.tvAvatar.text = LibUtils.initials(b.name)
        binding.tvName.text = LibUtils.clean(b.name) ?: "—"
        binding.tvRole.text = getString(if (b.isStaff) R.string.lib_staff else R.string.lib_student)
        binding.tvCodeLabel.text =
            getString(if (b.isStaff) R.string.lib_employee_id else R.string.lib_admission_no)
        binding.tvCode.text = LibUtils.clean(b.code) ?: "—"

        val classSection = LibUtils.classSection(b.className, b.sectionName)
        binding.tvClass.text = classSection ?: "—"
        // staff usually have no class -> hide that column
        binding.lytClass.visibility =
            if (b.isStaff && classSection == null) View.INVISIBLE else View.VISIBLE
    }

    private fun bindBooks(b: LibBorrower) {
        val books = b.books.sortedBy { it.daysLeft }
        binding.tvLoansLabel.text = getString(R.string.lib_books_on_loan, books.size)
        binding.lytLoans.removeAllViews()

        books.forEach { book ->
            val v = ItemLibraryLoanBookBinding.inflate(LayoutInflater.from(this), binding.lytLoans, false)

            v.cover.tvCoverInitials.text = LibUtils.bookInitials(book.name)
            v.tvBookName.text = LibUtils.clean(book.name) ?: "—"
            v.tvBookRef.text = LibUtils.clean(book.ref) ?: "—"

            v.tvCategory.text = LibUtils.clean(book.category)
            LibUtils.showOrGone(v.tvCategory, LibUtils.clean(book.category) != null)
            v.tvLanguage.text = LibUtils.clean(book.language)
            LibUtils.showOrGone(v.tvLanguage, LibUtils.clean(book.language) != null)

            v.tvIssuedOn.text = LibUtils.displayDate(book.issuedOn)
            v.tvDueOn.text = LibUtils.displayDate(book.dueOn)

            val days = book.daysLeft
            when {
                days < 0 -> {
                    v.tvTimeLeftLabel.text = getString(R.string.lib_overdue_by)
                    v.tvTimeLeft.text = getString(R.string.lib_n_days, -days)
                    v.tvTimeLeft.setTextColor(ContextCompat.getColor(this, R.color.lib_overdue_text))
                }
                days == 0 -> {
                    v.tvTimeLeft.text = getString(R.string.lib_today)
                    v.tvTimeLeft.setTextColor(ContextCompat.getColor(this, R.color.lib_overdue_text))
                }
                else -> {
                    v.tvTimeLeft.text = getString(R.string.lib_n_days, days)
                    v.tvTimeLeft.setTextColor(
                        ContextCompat.getColor(
                            this, if (days <= 7) R.color.lib_overdue_text else R.color.lib_blue_text
                        )
                    )
                }
            }

            val d = v.lytDetails
            LibUtils.addDetailRow(d, getString(R.string.lib_book_id), book.bookId, mono = true)
            LibUtils.addDetailRow(d, getString(R.string.lib_category), book.category)
            LibUtils.addDetailRow(d, getString(R.string.lib_language), book.language)
            LibUtils.addDetailRow(d, getString(R.string.lib_shelf_no), book.shelf)
            LibUtils.addDetailRow(d, getString(R.string.lib_author), book.author)
            LibUtils.addDetailRow(d, getString(R.string.lib_publisher), book.publisher)
            LibUtils.addDetailRow(d, getString(R.string.lib_edition), book.edition)
            LibUtils.addDetailRow(d, getString(R.string.lib_classification), book.classification)
            LibUtils.addDetailRow(d, getString(R.string.lib_book_cost), book.cost)

            binding.lytLoans.addView(v.root)
        }
    }
}
