package com.vs.schoolmessenger.Parent.FeeDetails

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTable.orDash
import com.vs.schoolmessenger.Parent.FeeDetails.Model.FeeInvoiceResponse.InvoiceData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.databinding.FeeReceiptListItemsBinding

/** The receipts of the child. A tap on one opens its file. */
class FeeReceiptAdapter(private val onOpen: (InvoiceData) -> Unit) :
    RecyclerView.Adapter<FeeReceiptAdapter.ReceiptHolder>() {

    private var receipts = emptyList<InvoiceData>()
    private var highlighted: InvoiceData? = null

    fun show(receipts: List<InvoiceData>) {
        this.receipts = receipts
        notifyDataSetChanged()
    }

    /** Gives [receipt] another background, null takes it away. */
    fun highlight(receipt: InvoiceData?) {
        val changed = listOfNotNull(highlighted, receipt).map(receipts::indexOf)
        highlighted = receipt
        changed.filter { it >= 0 }.forEach(::notifyItemChanged)
    }

    override fun getItemCount(): Int = receipts.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReceiptHolder {
        val binding = FeeReceiptListItemsBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        binding.lytTexts.stackOnLargeText()
        return ReceiptHolder(binding)
    }

    override fun onBindViewHolder(holder: ReceiptHolder, position: Int) = holder.bind(receipts[position])

    inner class ReceiptHolder(private val binding: FeeReceiptListItemsBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(receipt: InvoiceData) = with(binding) {
            lblReceiptNo.text = receipt.invoice_no.orDash()
            lblReceiptDay.showOrHide(root.context.dayAndTime(receipt.invoice_date))
            lblReceiptAmount.text = leftToRight(receipt.invoice_amount).orDash()
            if (receipt === highlighted) {
                root.setBackgroundColor(ContextCompat.getColor(root.context, R.color.sc_primary_soft))
            } else {
                root.setBackgroundResource(R.drawable.sc_dash_row_press)
            }
            root.setOnClickListener { onOpen(receipt) }
        }
    }
}
