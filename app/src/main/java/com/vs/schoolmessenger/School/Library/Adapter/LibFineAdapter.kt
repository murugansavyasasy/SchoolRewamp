package com.vs.schoolmessenger.School.Library.Adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.Library.FineAmountReportModel.LibraryFineAmountData
import com.vs.schoolmessenger.School.Library.LibFineSums
import com.vs.schoolmessenger.School.Library.LibUtils
import com.vs.schoolmessenger.School.Library.borrowerFacts
import com.vs.schoolmessenger.School.Library.isStaff
import com.vs.schoolmessenger.School.Library.joinSent
import com.vs.schoolmessenger.School.Library.libraryDay
import com.vs.schoolmessenger.School.Library.payerName
import com.vs.schoolmessenger.databinding.ItemLibraryFineBinding

/** The paid fines: who, for which book, how much, and the receipt. */
class LibFineAdapter(private val onReceipt: (LibraryFineAmountData) -> Unit) :
    RecyclerView.Adapter<LibFineAdapter.Holder>() {

    class Holder(val binding: ItemLibraryFineBinding) : RecyclerView.ViewHolder(binding.root)

    private var payments: List<LibraryFineAmountData> = emptyList()
    private var sums = LibFineSums(emptyList())

    fun show(payments: List<LibraryFineAmountData>, sums: LibFineSums) {
        this.payments = payments
        this.sums = sums
        notifyDataSetChanged()
    }

    override fun getItemCount() = payments.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val binding = ItemLibraryFineBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        binding.lytWho.stackOnLargeText()
        binding.lytPaid.stackOnLargeText()
        return Holder(binding)
    }

    override fun onBindViewHolder(holder: Holder, position: Int) = with(holder.binding) {
        val payment = payments[position]
        val context = root.context
        tvName.showOrHide(payment.payerName)
        tvMeta.showOrHide(
            context.borrowerFacts(payment.isStaff, payment.admNoEmpId, payment.className, payment.sectionName)
        )
        tvPaid.showOrHide(sums.paid(listOf(payment)))
        tvPaidOn.showOrHide(context.libraryDay(payment.paidDate))
        tvBookName.showOrHide(LibUtils.clean(payment.bookName))
        tvBookRef.showOrHide(context.joinSent(payment.bookNo, payment.barcodeNumber))
        tvAmounts.showOrHide(
            context.joinSent(
                context.amount(R.string.lib_fine, payment.fineAmount),
                context.amount(R.string.lib_discount, payment.discountAmount)
            )
        )
        tvClosure.showOrHide(context.papersOf(payment))
        // the receipt is made from the closure id
        tvViewReceipt.isVisible = LibUtils.clean(payment.closureId)?.toIntOrNull() != null
        tvViewReceipt.setOnClickListener { onReceipt(payment) }
    }

    /** The [amount] stays as the API wrote it. */
    private fun Context.amount(@StringRes name: Int, amount: String?): String? =
        LibUtils.clean(amount)?.let { "${getString(name)} $it" }

    /** "Closure #12 | Receipt #5" */
    private fun Context.papersOf(payment: LibraryFineAmountData): CharSequence {
        val receipt = LibUtils.id(payment.receiptId)?.let { getString(R.string.lib_receipt_no, it) }
        return joinSent(
            LibUtils.clean(payment.closureId)?.let { getString(R.string.lib_closure_no, it) },
            receipt ?: getString(R.string.lib_no_receipt)
        )
    }
}
