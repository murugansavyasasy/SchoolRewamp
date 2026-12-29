package com.vs.schoolmessenger.School.Library

import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.FeeDetails.showTag
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.Library.TransactionhistoryModel.LibraryTransactionData
import com.vs.schoolmessenger.databinding.ItemLibraryTimelineRowBinding
import com.vs.schoolmessenger.databinding.LibraryTransactionDetailBinding
import java.time.temporal.ChronoUnit

/** One transaction: the book, how the loan went, who had it, and the record. */
class TransactionDetailActivity : BaseActivity<LibraryTransactionDetailBinding>() {

    private class Step(val name: String, val day: String?, @ColorRes val color: Int, val note: String? = null)

    override fun getViewBinding(): LibraryTransactionDetailBinding =
        LibraryTransactionDetailBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        showLibraryHeader(
            binding.toolbarLayout, binding.statusBarBackground, R.string.lib_transaction, LibUtils.isParent(this)
        )
        val transaction: LibraryTransactionData? =
            Gson().fromJson(intent.getStringExtra(LibUtils.EXTRA_TRANSACTION), LibraryTransactionData::class.java)
        if (transaction == null) {
            finish()
            return
        }
        showBook(transaction)
        val steps = stepsOf(transaction)
        binding.lytLoan.isVisible = steps.isNotEmpty()
        steps.forEachIndexed { index, step -> addStep(step, isLast = index == steps.lastIndex) }
        showBorrower(transaction)
        showRecord(transaction)
    }

    private fun showBook(transaction: LibraryTransactionData) {
        binding.tvBookName.text = LibUtils.clean(transaction.bookName)
        val issue = LibUtils.clean(transaction.issueId)?.let { getString(R.string.lib_issue_no, it) }
        binding.tvBookRef.showOrHide(joinSent(transaction.bookNo, issue))
        binding.tagStatus.root.showTransactionState(transaction)
        // only when the status does not say it already
        val isExtra = transaction.isRenewed && transaction.state != LibTxnState.RENEWED
        binding.tagRenewed.root.showTag(getString(R.string.lib_renewed).takeIf { isExtra }, LibTxnState.RENEWED.look)
    }

    /** What the API knows about the loan, in the order it happened. */
    private fun stepsOf(transaction: LibraryTransactionData): List<Step> {
        val steps = mutableListOf<Step>()
        libraryDay(transaction.issuedOn)?.let {
            steps += Step(getString(R.string.lib_issued), it, R.color.sc_primary_strong)
        }
        if (transaction.isRenewed) {
            steps += Step(getString(R.string.lib_renewed), libraryDay(transaction.renewDate), R.color.sc_primary_strong)
        }
        libraryDay(transaction.dueDate)?.let { steps += Step(getString(R.string.lib_due), it, R.color.sc_ob_amber) }

        val state = transaction.state
        if (state == LibTxnState.RENEWED || state == LibTxnState.OTHERS) return steps
        val note = daysLate(transaction).takeIf { state == LibTxnState.RETURNED && it > 0 }
            ?.let { getString(R.string.lib_days_after_due, it) }
        steps += Step(getString(state.label), libraryDay(transaction.returnDate), state.look.text, note)
        return steps
    }

    private fun daysLate(transaction: LibraryTransactionData): Int {
        val due = LibUtils.parseDate(transaction.dueDate) ?: return 0
        val returned = LibUtils.parseDate(transaction.returnDate) ?: return 0
        return ChronoUnit.DAYS.between(due, returned).toInt()
    }

    private fun addStep(step: Step, isLast: Boolean) {
        val row = ItemLibraryTimelineRowBinding.inflate(layoutInflater, binding.lytTimeline, true)
        row.lytStep.stackOnLargeText()
        row.tvStep.text = step.name
        row.tvStepDate.showOrHide(step.day)
        row.tvStepNote.showOrHide(step.note)
        row.vDot.backgroundTintList = ContextCompat.getColorStateList(this, step.color)
        row.vLine.isVisible = !isLast
    }

    private fun showBorrower(transaction: LibraryTransactionData) {
        val facts = borrowerFacts(transaction)
        binding.lytBorrower.isVisible = transaction.borrowerName != null || facts.isNotEmpty()
        binding.tvBorrower.showOrHide(transaction.borrowerName)
        binding.tvBorrowerMeta.showOrHide(facts)
    }

    private fun showRecord(transaction: LibraryTransactionData) = with(binding.lytRecord) {
        addFactIfSent(R.string.lib_issue_id, transaction.issueId)
        addFactIfSent(R.string.lib_book_id, transaction.bookId)
        addFactIfSent(R.string.lib_barcode, transaction.barcodeNumber)
        addFactIfSent(R.string.lib_author, transaction.author)
        addFactIfSent(R.string.lib_remarks, transaction.remarks)
        addFactIfSent(R.string.lib_created_on, libraryDay(transaction.createdOn))
    }
}
