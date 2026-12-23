package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Fee

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewOnlinePayment
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewDateUtil
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewFeeFormat
import com.vs.schoolmessenger.databinding.ItemOneViewLabelValueRowBinding
import com.vs.schoolmessenger.databinding.ItemOneViewOnlinePaymentBinding

/**
 * Online payment cards: provider pill + amount (as sent), receipt no., paid on, order ID,
 * transaction ID ("Not sent by gateway" when empty).
 */
class OneViewOnlinePaymentAdapter(
    private val payments: List<OneViewOnlinePayment>
) : RecyclerView.Adapter<OneViewOnlinePaymentAdapter.PaymentViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PaymentViewHolder {
        val binding = ItemOneViewOnlinePaymentBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return PaymentViewHolder(binding)
    }

    override fun onBindViewHolder(holder: PaymentViewHolder, position: Int) {
        holder.bind(payments[position])
    }

    override fun getItemCount(): Int = payments.size

    class PaymentViewHolder(private val binding: ItemOneViewOnlinePaymentBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: OneViewOnlinePayment) {
            val context = binding.root.context
            binding.lblOnlineProvider.text =
                OneViewFeeFormat.providerLabel(item.provider) ?: context.getString(R.string.one_view_fee_online)
            binding.lblOnlineAmount.text = item.receipt_amount.orDash()

            row(binding.rowOnlineReceiptNo, context.getString(R.string.one_view_fee_receipt_no),
                item.receipt_no.orDash())
            row(binding.rowOnlinePaidOn, context.getString(R.string.one_view_fee_paid_on),
                OneViewDateUtil.format(item.receipt_date).ifBlank { "—" })
            row(binding.rowOnlineOrderId, context.getString(R.string.one_view_fee_order_id),
                item.order_id.orDash())

            val txn = item.transaction_id?.trim().orEmpty()
            if (txn.isNotEmpty()) {
                row(binding.rowOnlineTxnId, context.getString(R.string.one_view_fee_txn_id), txn)
            } else {
                row(binding.rowOnlineTxnId, context.getString(R.string.one_view_fee_txn_id),
                    context.getString(R.string.one_view_fee_not_sent))
                binding.rowOnlineTxnId.lblRowValue.setTextColor(
                    ContextCompat.getColor(context, R.color.one_view_text_muted)
                )
                binding.rowOnlineTxnId.lblRowValue.typeface =
                    ResourcesCompat.getFont(context, R.font.anek_latin_medium)
                binding.rowOnlineTxnId.lblRowValue.textSize = 13f
            }
        }

        private fun row(row: ItemOneViewLabelValueRowBinding, label: String, value: String) {
            val context = row.root.context
            row.lblRowLabel.text = label
            row.lblRowValue.text = value
            row.lblRowValue.setTextColor(ContextCompat.getColor(context, R.color.one_view_text))
            row.lblRowValue.textSize = 14f
            row.lblRowValue.typeface = ResourcesCompat.getFont(context, R.font.anek_latin_bold)
        }

        private fun String?.orDash(): String = if (this.isNullOrBlank()) "—" else this.trim()
    }
}
