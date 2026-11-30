package com.vs.schoolmessenger.School.Library.Adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Library.FineAmountReportModel.LibraryFineAmountData
import com.vs.schoolmessenger.School.Library.LibUtils
import com.vs.schoolmessenger.databinding.ItemLibraryFineBinding

/** Fine payment card: borrower, book, Fine / Discount / Paid and closure / receipt. */
class LibFineAdapter(
    private val onReceipt: (LibraryFineAmountData) -> Unit
) : RecyclerView.Adapter<LibFineAdapter.Holder>() {

    private var items: List<LibraryFineAmountData> = emptyList()

    fun submit(list: List<LibraryFineAmountData>) {
        items = list
        notifyDataSetChanged()
    }

    class Holder(val b: ItemLibraryFineBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        ItemLibraryFineBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val f = items[position]
        val b = holder.b
        val c = b.root.context

        val isStaff = isStaff(f)
        val name = borrowerName(f)
        b.tvAvatar.text = LibUtils.initials(name)
        b.tvName.text = name ?: "—"
        b.tvMeta.text = LibUtils.joinDot(
            c.getString(if (isStaff) R.string.lib_staff else R.string.lib_student),
            f.admNoEmpId,
            LibUtils.classSection(f.className, f.sectionName)
        )
        b.tvPaidOn.text = LibUtils.displayDate(f.paidDate)

        b.tvBookTile.text = LibUtils.bookInitials(f.bookName)
        b.tvBookName.text = LibUtils.clean(f.bookName) ?: "—"
        b.tvBookRef.text = LibUtils.joinDot(f.bookNo, f.barcodeNumber).ifEmpty { "—" }

        val symbol = LibUtils.currencySymbol(f.fineAmount)
            .ifEmpty { LibUtils.currencySymbol(f.discountAmount) }
        val fine = LibUtils.parseAmount(f.fineAmount)
        val discount = LibUtils.parseAmount(f.discountAmount)
        b.tvFine.text = LibUtils.clean(f.fineAmount) ?: LibUtils.formatAmount(symbol, fine)
        // shown exactly as the API sends it (e.g. "₹90.00")
        b.tvDiscount.text = LibUtils.clean(f.discountAmount) ?: LibUtils.formatAmount(symbol, 0.0)
        b.tvPaid.text = LibUtils.formatAmount(symbol, fine - discount)

        val receipt = receiptId(f)
        val closure = LibUtils.clean(f.closureId)
        b.tvClosure.text = LibUtils.joinDot(
            closure?.let { c.getString(R.string.lib_closure_no, it) },
            if (receipt > 0) c.getString(R.string.lib_receipt_no, receipt.toString())
            else c.getString(R.string.lib_no_receipt)
        )
        // receipt can be generated from the closure id
        LibUtils.showOrGone(b.tvViewReceipt, closure?.toIntOrNull() != null)
        b.tvViewReceipt.setOnClickListener { onReceipt(f) }
    }

    companion object {
        /** API sends "0" (or "--") for the id that does not apply */
        private fun validId(id: String?): String? = LibUtils.clean(id)?.takeIf { it != "0" }

        fun isStaff(f: LibraryFineAmountData) =
            validId(f.staffId) != null && validId(f.studentId) == null

        fun borrowerName(f: LibraryFineAmountData): String? =
            if (isStaff(f)) LibUtils.clean(f.staffName) ?: LibUtils.clean(f.studentName)
            else LibUtils.clean(f.studentName) ?: LibUtils.clean(f.staffName)

        fun receiptId(f: LibraryFineAmountData): Int = LibUtils.clean(f.receiptId)?.toIntOrNull() ?: 0
    }
}
