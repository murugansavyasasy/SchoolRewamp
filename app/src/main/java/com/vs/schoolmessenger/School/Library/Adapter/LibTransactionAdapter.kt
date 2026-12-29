package com.vs.schoolmessenger.School.Library.Adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.FeeDetails.FeeState
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.Library.LibTxnState
import com.vs.schoolmessenger.School.Library.LibUtils
import com.vs.schoolmessenger.School.Library.TransactionhistoryModel.LibraryTransactionData
import com.vs.schoolmessenger.School.Library.borrowerFacts
import com.vs.schoolmessenger.School.Library.borrowerName
import com.vs.schoolmessenger.School.Library.isRenewed
import com.vs.schoolmessenger.School.Library.libraryDay
import com.vs.schoolmessenger.School.Library.showTransactionState
import com.vs.schoolmessenger.School.Library.state
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.databinding.ItemLibraryMonthHeaderBinding
import com.vs.schoolmessenger.databinding.ItemLibraryTransactionBinding
import java.time.LocalDate

/** The transactions, newest first, under the month in which the book was issued. */
class LibTransactionAdapter(private val onOpen: (LibraryTransactionData) -> Unit) :
    RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private class MonthHolder(val binding: ItemLibraryMonthHeaderBinding) : RecyclerView.ViewHolder(binding.root)
    private class Holder(val binding: ItemLibraryTransactionBinding) : RecyclerView.ViewHolder(binding.root)

    private sealed interface Row {
        /** [firstDay] is null for books that were never issued. */
        class Month(val firstDay: LocalDate?, val count: Int) : Row
        class Transaction(val data: LibraryTransactionData) : Row
    }

    private var rows: List<Row> = emptyList()

    fun show(transactions: List<LibraryTransactionData>) {
        rows = transactions.sortedByDescending { LibUtils.parseDate(it.issuedOn) }
            .groupBy { LibUtils.parseDate(it.issuedOn)?.withDayOfMonth(1) }
            .flatMap { (month, some) -> listOf(Row.Month(month, some.size)) + some.map { Row.Transaction(it) } }
        notifyDataSetChanged()
    }

    override fun getItemCount() = rows.size

    override fun getItemViewType(position: Int) = if (rows[position] is Row.Month) MONTH else TRANSACTION

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        if (viewType == MONTH) {
            return MonthHolder(ItemLibraryMonthHeaderBinding.inflate(inflater, parent, false).apply { root.stackOnLargeText() })
        }
        val binding = ItemLibraryTransactionBinding.inflate(inflater, parent, false)
        binding.lytBook.stackOnLargeText()
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is Row.Month -> showMonth((holder as MonthHolder).binding, row)
            is Row.Transaction -> showTransaction((holder as Holder).binding, row.data)
        }
    }

    private fun showMonth(binding: ItemLibraryMonthHeaderBinding, month: Row.Month) {
        val context = binding.root.context
        binding.tvMonth.text = month.firstDay?.format("LLLL yyyy", ScPickerSheet.localeOf(context))
        binding.tvMonthCount.text =
            context.resources.getQuantityString(R.plurals.lib_transactions_count, month.count, month.count)
    }

    private fun showTransaction(binding: ItemLibraryTransactionBinding, transaction: LibraryTransactionData) = with(binding) {
        val context = root.context
        root.setOnClickListener { onOpen(transaction) }
        tvBookName.text = LibUtils.clean(transaction.bookName)
        tvBookRef.showOrHide(leftToRight(LibUtils.clean(transaction.bookNo)))
        tagStatus.root.showTransactionState(transaction)
        imgMove.showMove(transaction.state)
        tvBorrower.showOrHide(transaction.borrowerName)
        tvBorrowerMeta.showOrHide(context.borrowerFacts(transaction))
        tvDates.showOrHide(context.daysOf(transaction))
    }

    /** Points out of the library, and back into it for a returned book. */
    private fun ImageView.showMove(state: LibTxnState) {
        val isWithBorrower = state.look == FeeState.WAITING
        rotation = if (state == LibTxnState.RETURNED) HALF_TURN else 0f
        imageTintList =
            ContextCompat.getColorStateList(context, if (isWithBorrower) R.color.sc_primary_strong else state.look.text)
        backgroundTintList =
            ContextCompat.getColorStateList(context, if (isWithBorrower) R.color.sc_primary_soft else state.look.back)
    }

    /** "Issued 1 Dec 2026 | Due 8 Dec 2026 | Returned 7 Dec 2026" */
    private fun Context.daysOf(transaction: LibraryTransactionData): CharSequence {
        val isGone = transaction.state == LibTxnState.LOST || transaction.state == LibTxnState.SCRAPPED
        val end = if (isGone) transaction.state.label else R.string.lib_returned
        val renewed = libraryDay(transaction.renewDate)?.let { getString(R.string.lib_renewed_on, it) }
        val days = listOf(
            libraryDay(transaction.issuedOn)?.let { "${getString(R.string.lib_issued)} $it" },
            renewed ?: getString(R.string.lib_renewed).takeIf { transaction.isRenewed },
            libraryDay(transaction.dueDate)?.let { getString(R.string.lib_due_on, it) },
            libraryDay(transaction.returnDate)?.let { "${getString(end)} $it" }
        )
        if (isLargeText) return joinWithLine(days)
        return joinWithLine(days.map { it?.replace(' ', UNBROKEN_SPACE) }) // a line ends after a day, not in it
    }

    private companion object {
        const val MONTH = 0
        const val TRANSACTION = 1
        const val HALF_TURN = 180f
        const val UNBROKEN_SPACE = '\u00A0'
    }
}
