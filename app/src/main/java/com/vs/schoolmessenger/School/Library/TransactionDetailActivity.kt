package com.vs.schoolmessenger.School.Library

import android.content.res.ColorStateList
import android.view.View
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import com.google.gson.Gson
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Library.Adapter.LibTransactionAdapter
import com.vs.schoolmessenger.School.Library.TransactionhistoryModel.LibraryTransactionData
import com.vs.schoolmessenger.databinding.ItemLibraryTimelineRowBinding
import com.vs.schoolmessenger.databinding.LibraryTransactionDetailBinding

/** One transaction: book, loan timeline, borrower and the raw record. */
class TransactionDetailActivity : BaseActivity<LibraryTransactionDetailBinding>() {

    private data class Step(
        val label: String,
        val date: String,
        @ColorRes val dotColor: Int,
        val outlined: Boolean = false,
        val note: String? = null
    )

    override fun getViewBinding(): LibraryTransactionDetailBinding =
        LibraryTransactionDetailBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        LibUtils.applyInsets(this, binding.main, binding.lytHeader)
        binding.imgBack.setOnClickListener { onBackPressedDispatcher.onBackPressed() }

        val t = try {
            Gson().fromJson(
                intent.getStringExtra(LibUtils.EXTRA_TRANSACTION), LibraryTransactionData::class.java
            )
        } catch (e: Exception) {
            null
        }
        if (t == null) {
            finish()
            return
        }

        bindBook(t)
        bindTimeline(t)
        bindBorrower(t)
        bindRecord(t)
    }

    private fun bindBook(t: LibraryTransactionData) {
        val issueId = LibUtils.clean(t.issueId)
        binding.tvIssueBadge.text = getString(R.string.lib_issue_no, issueId ?: "—")
        LibUtils.showOrGone(binding.tvIssueBadge, issueId != null)

        binding.cover.tvCoverInitials.text = LibUtils.bookInitials(t.bookName)
        binding.tvBookName.text = LibUtils.clean(t.bookName) ?: "—"
        binding.tvBookRef.text = LibUtils.clean(t.bookNo) ?: "—"
        LibTransactionAdapter.bindStatusPill(binding.tvStatus, t)

        // extra "Renewed" pill only when the main pill is not already "Renewed"
        if (t.isRenewed && t.state != LibTxnState.RENEWED) {
            binding.tvRenewedPill.visibility = View.VISIBLE
            LibUtils.padPill(binding.tvRenewedPill)
            LibUtils.setStartIcon(binding.tvRenewedPill, R.drawable.lib_ic_renew, R.color.lib_neutral_text)
        }
    }

    private fun bindTimeline(t: LibraryTransactionData) {
        val steps = mutableListOf<Step>()
        steps += Step(getString(R.string.lib_issued), LibUtils.displayDate(t.issuedOn), R.color.lib_blue_text)

        if (t.isRenewed) {
            steps += Step(
                getString(R.string.lib_renewed), LibUtils.displayDate(t.renewDate), R.color.lib_blue_text
            )
        }

        steps += Step(
            getString(R.string.lib_due), LibUtils.displayDate(t.dueDate),
            R.color.lib_overdue_text, outlined = true
        )

        when (t.state) {
            LibTxnState.RETURNED -> {
                val late = LibUtils.daysBetween(t.dueDate, t.returnDate)
                val note = if (late != null && late > 0) getString(R.string.lib_days_after_due, late) else null
                steps += Step(
                    getString(R.string.lib_returned), LibUtils.displayDate(t.returnDate),
                    R.color.lib_navy, note = note
                )
            }

            LibTxnState.LOST -> steps += Step(
                getString(R.string.lib_lost), LibUtils.displayDate(t.returnDate), R.color.lib_navy,
                note = getString(R.string.lib_marked_lost)
            )

            LibTxnState.SCRAPPED -> steps += Step(
                getString(R.string.lib_scrapped), LibUtils.displayDate(t.returnDate), R.color.lib_navy
            )

            else -> Unit
        }

        binding.lytTimeline.removeAllViews()
        steps.forEachIndexed { i, s ->
            val row = ItemLibraryTimelineRowBinding.inflate(layoutInflater, binding.lytTimeline, false)
            row.tvStep.text = s.label
            row.tvStepDate.text = s.date

            if (s.outlined) {
                row.vDot.setBackgroundResource(R.drawable.lib_bg_dot_outline)
                row.vDot.backgroundTintList = null
            } else {
                row.vDot.setBackgroundResource(R.drawable.lib_bg_dot)
                row.vDot.backgroundTintList =
                    ColorStateList.valueOf(ContextCompat.getColor(this, s.dotColor))
            }

            if (s.note != null) {
                row.tvStepNote.visibility = View.VISIBLE
                row.tvStepNote.text = s.note
                LibUtils.setStartIcon(row.tvStepNote, R.drawable.lib_ic_alert, R.color.lib_overdue_text)
            }

            val last = i == steps.lastIndex
            row.vLine.visibility = if (last) View.INVISIBLE else View.VISIBLE
            if (last) row.root.getChildAt(1).setPadding(0, 0, 0, 0)
            binding.lytTimeline.addView(row.root)
        }
    }

    private fun bindBorrower(t: LibraryTransactionData) {
        binding.tvAvatar.text = LibUtils.initials(t.borrowerName)
        binding.tvBorrower.text = t.borrowerName ?: "—"
        binding.tvBorrowerMeta.text = LibTransactionAdapter.borrowerMeta(this, t)
    }

    private fun bindRecord(t: LibraryTransactionData) {
        val r = binding.lytRecord
        r.removeAllViews()
        LibUtils.addDetailRow(r, getString(R.string.lib_issue_id), t.issueId, mono = true)
        LibUtils.addDetailRow(r, getString(R.string.lib_book_id), t.bookId, mono = true)
        LibUtils.addDetailRow(r, getString(R.string.lib_barcode), t.barcodeNumber, mono = true)
        LibUtils.addDetailRow(r, getString(R.string.lib_author), t.author)
        LibUtils.addDetailRow(r, getString(R.string.lib_remarks), t.remarks)
        LibUtils.addDetailRow(
            r, getString(R.string.lib_created_on),
            LibUtils.clean(t.createdOn)?.let { LibUtils.displayDate(it) }
        )
    }
}
