package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Fee

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewFeeItem
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewDateUtil
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewFeeBar
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewFeeFormat
import com.vs.schoolmessenger.databinding.ItemOneViewFeeBreakdownBinding
import com.vs.schoolmessenger.databinding.ItemOneViewFeePaymentBinding

/**
 * "Fee breakdown" cards (fee-details → fees[]). Every amount is shown exactly as the API sent it.
 *  - status: Not assigned (amount 0 / pending_amount empty) › Paid (pending_status "1") › Unpaid
 *  - paid_details: newest list from the API, first [COLLAPSED_ROWS] shown, "Show all n payments" toggle
 */
class OneViewFeeBreakdownAdapter(
    private val fees: List<OneViewFeeItem>
) : RecyclerView.Adapter<OneViewFeeBreakdownAdapter.FeeViewHolder>() {

    companion object {
        private const val COLLAPSED_ROWS = 3
    }

    private val expanded = mutableSetOf<Int>()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FeeViewHolder {
        val binding = ItemOneViewFeeBreakdownBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return FeeViewHolder(binding)
    }

    override fun onBindViewHolder(holder: FeeViewHolder, position: Int) {
        holder.bind(fees[position], position)
    }

    override fun getItemCount(): Int = fees.size

    inner class FeeViewHolder(private val binding: ItemOneViewFeeBreakdownBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(fee: OneViewFeeItem, position: Int) {
            val context = binding.root.context
            binding.lblFeeName.text = fee.fee_name.orEmpty()
            binding.lblFeeGroup.text = fee.fee_group_type_name.orEmpty()
            binding.lblFeeGroup.visibility = if (fee.fee_group_type_name.isNullOrBlank()) View.GONE else View.VISIBLE

            bindStatus(fee)

            // Thin paid / pending / discount bar: each amount ÷ fee amount (exact, OneViewFeeBar).
            // Hidden for "Not assigned" fees or when the amounts cannot be read safely.
            val split = if (OneViewFeeFormat.isNotAssigned(fee.amount, fee.pending_amount)) null
            else OneViewFeeBar.split(fee.amount, fee.student_paid, fee.pending_amount, fee.discount_given)
            OneViewFeeBar.bind(
                binding.lytFeeItemBar, binding.segItemPaid, binding.segItemPending, binding.segItemDiscount,
                split, showLabels = false
            )

            binding.lblFeeAmount.text = fee.amount.orDash()
            binding.lblFeePaid.text = fee.student_paid.orDash()
            binding.lblFeePending.text = fee.pending_amount.orDash()
            binding.lblFeeDiscount.text = fee.discount_given.orDash()

            // Payment history
            val payments = fee.paid_details.orEmpty()
            binding.lytFeePayments.visibility = if (payments.isEmpty()) View.GONE else View.VISIBLE
            if (payments.isNotEmpty()) {
                binding.lblFeePaymentsTitle.text =
                    if (payments.size == 1) context.getString(R.string.one_view_fee_one_payment)
                    else context.getString(R.string.one_view_fee_n_payments, payments.size.toString())

                val isExpanded = expanded.contains(position)
                val shown = if (isExpanded) payments else payments.take(COLLAPSED_ROWS)
                binding.lytFeePaymentRows.removeAllViews()
                val inflater = LayoutInflater.from(context)
                shown.forEach { p ->
                    val row = ItemOneViewFeePaymentBinding.inflate(inflater, binding.lytFeePaymentRows, false)
                    row.lblPaymentPaid.text = context.getString(R.string.one_view_amount_paid, p.paid_amount.orDash())
                    row.lblPaymentDate.text = OneViewDateUtil.format(p.paid_date)
                    row.lblPaymentMeta.text = context.getString(
                        R.string.one_view_fee_payment_meta,
                        p.amount_given.orDash(), p.discount_amount.orDash(), p.pending_amount.orDash()
                    )
                    binding.lytFeePaymentRows.addView(row.root)
                }

                if (payments.size > COLLAPSED_ROWS) {
                    binding.lblFeePaymentsToggle.visibility = View.VISIBLE
                    binding.lblFeePaymentsToggle.text =
                        if (isExpanded) context.getString(R.string.one_view_fee_show_less)
                        else context.getString(R.string.one_view_fee_show_all, payments.size.toString())
                    binding.lblFeePaymentsToggle.setOnClickListener {
                        if (!expanded.remove(position)) expanded.add(position)
                        notifyItemChanged(position)
                    }
                } else {
                    binding.lblFeePaymentsToggle.visibility = View.GONE
                    binding.lblFeePaymentsToggle.setOnClickListener(null)
                }
            }
        }

        private fun bindStatus(fee: OneViewFeeItem) {
            val context = binding.root.context
            when {
                OneViewFeeFormat.isNotAssigned(fee.amount, fee.pending_amount) -> {
                    binding.lytFeeStatus.setBackgroundResource(R.drawable.bg_one_view_month_chip)
                    binding.imgFeeStatus.visibility = View.GONE
                    binding.lblFeeStatus.text = context.getString(R.string.one_view_fee_not_assigned)
                    binding.lblFeeStatus.setTextColor(ContextCompat.getColor(context, R.color.one_view_text_secondary))
                }
                OneViewFeeFormat.isPaid(fee.pending_status) ->
                    setPill(R.drawable.bg_one_view_status_approved, R.drawable.ic_one_view_status_approved,
                        R.color.one_view_approved_text, context.getString(R.string.one_view_paid))
                else ->
                    setPill(R.drawable.bg_one_view_status_rejected, R.drawable.ic_one_view_alert_circle,
                        R.color.one_view_rejected_text, context.getString(R.string.one_view_fee_unpaid))
            }
        }

        private fun setPill(bg: Int, icon: Int, colorRes: Int, label: String) {
            val color = ContextCompat.getColor(binding.root.context, colorRes)
            binding.lytFeeStatus.setBackgroundResource(bg)
            binding.imgFeeStatus.visibility = View.VISIBLE
            binding.imgFeeStatus.setImageResource(icon)
            ImageViewCompat.setImageTintList(binding.imgFeeStatus, ColorStateList.valueOf(color))
            binding.lblFeeStatus.text = label
            binding.lblFeeStatus.setTextColor(color)
        }

        private fun String?.orDash(): String = if (this.isNullOrBlank()) "—" else this.trim()
    }
}
