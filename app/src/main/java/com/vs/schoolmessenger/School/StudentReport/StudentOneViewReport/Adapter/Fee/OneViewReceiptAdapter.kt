package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Fee

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewReceiptItem
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewDateUtil
import com.vs.schoolmessenger.databinding.ItemOneViewReceiptBinding

/**
 * Receipt rows. No download button (requirement): the eye opens the receipt in
 * FilesViewActivity via [onViewClick], like Certificates. invoice_path "" → "No file", no eye.
 */
class OneViewReceiptAdapter(
    private val onViewClick: (OneViewReceiptItem) -> Unit
) : RecyclerView.Adapter<OneViewReceiptAdapter.ReceiptViewHolder>() {

    private var receipts: List<OneViewReceiptItem> = emptyList()

    @SuppressLint("NotifyDataSetChanged")
    fun submit(newReceipts: List<OneViewReceiptItem>) {
        receipts = newReceipts
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ReceiptViewHolder {
        val binding = ItemOneViewReceiptBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ReceiptViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ReceiptViewHolder, position: Int) {
        holder.bind(receipts[position], showDivider = position > 0)
    }

    override fun getItemCount(): Int = receipts.size

    inner class ReceiptViewHolder(private val binding: ItemOneViewReceiptBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: OneViewReceiptItem, showDivider: Boolean) {
            binding.viewDivider.visibility = if (showDivider) View.VISIBLE else View.GONE
            binding.lblReceiptNo.text = item.invoice_no.orEmpty()
            val date = OneViewDateUtil.format(item.invoice_date)
            binding.lblReceiptDate.text = date
            binding.lblReceiptDate.visibility = if (date.isBlank()) View.GONE else View.VISIBLE
            binding.lblReceiptAmount.text = item.paid_amount?.trim()?.takeIf { it.isNotEmpty() } ?: "—"

            // No link (invoice_path empty) → eye hidden, "No file" shown instead.
            val hasFile = !item.invoice_path.isNullOrBlank()
            binding.imgViewReceipt.visibility = if (hasFile) View.VISIBLE else View.GONE
            binding.lblNoFile.visibility = if (hasFile) View.GONE else View.VISIBLE
            if (hasFile) {
                binding.imgViewReceipt.setOnClickListener { onViewClick(item) }
            } else {
                binding.imgViewReceipt.setOnClickListener(null)
            }
        }
    }
}
