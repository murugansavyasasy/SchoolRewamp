package com.vs.schoolmessenger.School.FeePendingReport

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.FeePendingReport.FeePendingReportModel.FeePendingData
import com.vs.schoolmessenger.School.FeePendingReport.FeePendingReportModel.FeePendingItem
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewMoneySum
import com.vs.schoolmessenger.databinding.ItemFeeFooterBinding
import com.vs.schoolmessenger.databinding.ItemFeeHeaderBinding
import java.math.BigDecimal

/** One row per fee category (a jar) or class (a drawer), with its fees or sections below the total. */
class FeePendingReportAdapter(
    private val groups: List<FeePendingItem>,
    private val isClassWise: Boolean
) : RecyclerView.Adapter<FeePendingReportAdapter.GroupViewHolder>() {

    private val shares = sharesOf(groups)

    class GroupViewHolder(val binding: ItemFeeHeaderBinding) : RecyclerView.ViewHolder(binding.root)

    /** Percent of all groups together; null when the amounts can't be read safely, so no wrong share is shown. */
    private fun sharesOf(groups: List<FeePendingItem>): List<BigDecimal>? {
        val amounts = OneViewMoneySum.values(groups.map { it.total }) ?: return null
        if (amounts.any { it.signum() < 0 }) return null
        val total = amounts.fold(BigDecimal.ZERO, BigDecimal::add)
        return amounts.map { OneViewMoneySum.percent(it, total) }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GroupViewHolder {
        val binding = ItemFeeHeaderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        // With a very large font the amounts need the full width
        if (parent.resources.configuration.fontScale > LARGE_FONT) binding.root.orientation = LinearLayout.VERTICAL
        return GroupViewHolder(binding)
    }

    override fun getItemCount() = groups.size

    override fun onBindViewHolder(holder: GroupViewHolder, position: Int) {
        val group = groups[position]
        val binding = holder.binding
        binding.lblGroupName.text = nameOf(binding.root.context, group.category)
        binding.lblGroupTotal.text = group.total.orEmpty()
        binding.viewShare.show(isClassWise, position, shares?.get(position)?.toFloat())
        binding.lnrGroupRows.removeAllViews()
        rowsOf(group).forEach { addRow(binding.lnrGroupRows, it) }
    }

    /** A single fee with the same name as its category ("Transport" in "Transport") would only repeat the line above. */
    private fun rowsOf(group: FeePendingItem): List<FeePendingData> {
        val rows = group.pending_data.orEmpty()
        val only = rows.singleOrNull()
        return if (only != null && only.type_name == group.category && only.amount == group.total) emptyList() else rows
    }

    private fun addRow(rows: ViewGroup, data: FeePendingData) {
        val row = ItemFeeFooterBinding.inflate(LayoutInflater.from(rows.context), rows, true)
        val name = nameOf(rows.context, data.type_name)
        row.lblFeeName.text = if (isClassWise) rows.context.getString(R.string.section, name) else name
        row.lblFeeAmount.text = data.amount.orEmpty()
    }

    private fun nameOf(context: Context, name: String?): String =
        if (name.isNullOrBlank()) context.getString(R.string.Unknown) else name.trim()

    private companion object {
        const val LARGE_FONT = 1.5f
    }
}
