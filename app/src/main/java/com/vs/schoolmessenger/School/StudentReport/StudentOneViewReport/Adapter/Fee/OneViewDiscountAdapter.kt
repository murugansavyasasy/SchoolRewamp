package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Fee

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewDiscountItem
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewDateUtil
import com.vs.schoolmessenger.databinding.ItemOneViewDiscountBinding

/** Discount rows: type, "fee · group · date", amount exactly as the API sends it (no sign added). */
class OneViewDiscountAdapter(
    private val discounts: List<OneViewDiscountItem>
) : RecyclerView.Adapter<OneViewDiscountAdapter.DiscountViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DiscountViewHolder {
        val binding = ItemOneViewDiscountBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return DiscountViewHolder(binding)
    }

    override fun onBindViewHolder(holder: DiscountViewHolder, position: Int) {
        holder.bind(discounts[position], showDivider = position > 0)
    }

    override fun getItemCount(): Int = discounts.size

    class DiscountViewHolder(private val binding: ItemOneViewDiscountBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: OneViewDiscountItem, showDivider: Boolean) {
            binding.viewDivider.visibility = if (showDivider) View.VISIBLE else View.GONE
            binding.lblDiscountType.text = item.discount_type.orEmpty()
            val meta = listOf(
                item.fee_name, item.fee_group_type_name, OneViewDateUtil.format(item.created_date)
            ).filterNot { it.isNullOrBlank() }.joinToString(" · ")
            binding.lblDiscountMeta.text = meta
            binding.lblDiscountMeta.visibility = if (meta.isBlank()) View.GONE else View.VISIBLE
            val amount = item.discount_amount?.trim().orEmpty()
            binding.lblDiscountAmount.text = amount.ifEmpty { "—" }
        }
    }
}
