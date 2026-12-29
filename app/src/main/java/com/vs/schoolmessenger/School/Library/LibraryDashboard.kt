package com.vs.schoolmessenger.School.Library

import android.content.Intent
import android.view.View
import android.widget.LinearLayout
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.FeeDetails.FeeState
import com.vs.schoolmessenger.Parent.FeeDetails.showTag
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.databinding.ItemLibraryReportBinding
import com.vs.schoolmessenger.databinding.LibraryViewBinding

/** Home of the library, for the staff ([LibraryActivity]) and for a parent (StudentLibrary). */
class LibraryDashboard(
    private val activity: BaseActivity<*>, private val binding: LibraryViewBinding, private val isParent: Boolean
) {
    private val issuedBooks = IssuedBooksSource(activity, isParent) { borrowers, _ -> onLoaded(borrowers) }

    fun setup() {
        activity.showLibraryHeader(binding.toolbarLayout, binding.statusBarBackground, R.string.lib_title, isParent)
        binding.toolbarLayout.lblSchoolName.showOrHide(activity.getString(R.string.lib_subtitle))
        binding.lytOut.stackOnLargeText()
        binding.lytOutCount.stackOnLargeText()
        binding.lytBorrowerNumbers.stackOnLargeText()
        binding.tvBooksOutCount.shrinkOnLargeText(R.dimen.fourty_eight_sp)
        binding.tvBorrowers.setText(if (isParent) R.string.lib_students else R.string.lib_staff)
        binding.cardBorrowers.setOnClickListener { open(IssuedBooksActivity::class.java) }
        showReport(
            binding.rowTransactions, R.drawable.ic_sc_clock_counter_clockwise, R.string.lib_transaction_history,
            R.string.lib_transaction_history_sub, TransactionHistoryActivity::class.java
        )
        showReport(
            binding.rowFines, R.drawable.ic_sc_receipt, R.string.lib_fine_report,
            R.string.lib_fine_report_sub, FineReportActivity::class.java
        )
    }

    /** Call from onResume, so the numbers are new after coming back from another page. */
    fun load() = issuedBooks.load()

    private fun showReport(
        row: ItemLibraryReportBinding, @DrawableRes icon: Int, @StringRes title: Int, @StringRes sub: Int, page: Class<*>
    ) {
        row.imgReport.setImageResource(icon)
        row.tvReport.setText(title)
        row.tvReportSub.setText(sub)
        row.root.setOnClickListener { open(page) }
    }

    private fun onLoaded(borrowers: List<LibBorrower>?) {
        binding.lytNumbers.isVisible = borrowers != null
        binding.lytEmpty.root.isVisible = borrowers == null
        if (borrowers != null) return showNumbers(borrowers)
        binding.lytEmpty.showSign(
            activity.getString(R.string.Something_went_wrong_Please_try_again), icon = R.drawable.ic_sc_books_duo,
            onTryAgain = ::load
        )
    }

    private fun showNumbers(borrowers: List<LibBorrower>) {
        val books = borrowers.flatMap { it.books }
        val overdue = books.count { it.state == FeeState.BAD }
        val onLoan = books.size - overdue
        val word = activity.resources.getQuantityString(R.plurals.lib_books_word, books.size)

        binding.tvBooksOutCount.text = books.size.toString()
        binding.tvBooksOutLabel.text = word
        binding.tvOnLoanLegend.text = activity.getString(R.string.lib_n_on_loan, onLoan)
        binding.tvOverdueLegend.isVisible = overdue > 0
        binding.tvOverdueLegend.text = activity.getString(R.string.lib_n_overdue, overdue)
        showShare(binding.vOnLoanBar, onLoan)
        showShare(binding.vOverdueBar, overdue)
        binding.vBarGap.isVisible = onLoan > 0 && overdue > 0

        binding.tvBooks.text = books.size.toString()
        binding.tvBooksWord.text = word
        binding.tvBorrowerCount.text = borrowers.size.toString()
        binding.tvBorrowersWord.text = activity.resources.getQuantityString(
            if (isParent) R.plurals.lib_students_word else R.plurals.lib_staff_word, borrowers.size
        )
        showOverdueTag(overdue)
    }

    private fun showOverdueTag(overdue: Int) = with(binding.tagOverdue.root) {
        val isAny = overdue > 0
        val state = if (isAny) FeeState.WAITING else FeeState.GOOD // red is also the colour of some schools
        showTag(
            if (isAny) context.getString(R.string.lib_n_overdue, overdue) else context.getString(R.string.lib_none_overdue),
            state
        )
        showStartIcon(if (isAny) R.drawable.ic_sc_warning_bold else R.drawable.ic_sc_check_bold, state.text, R.dimen.fourteen)
        compoundDrawablePadding = resources.getDimensionPixelSize(R.dimen.five)
    }

    private fun showShare(bar: View, books: Int) {
        bar.isVisible = books > 0
        bar.updateLayoutParams<LinearLayout.LayoutParams> { weight = books.toFloat() }
    }

    private fun open(page: Class<*>) =
        activity.startActivity(Intent(activity, page).putExtra(LibUtils.EXTRA_IS_PARENT, isParent))
}
