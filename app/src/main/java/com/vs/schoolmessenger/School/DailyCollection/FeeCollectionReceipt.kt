package com.vs.schoolmessenger.School.DailyCollection

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.DailyCollection.DailyCollectionModel.DailyCollectionData
import com.vs.schoolmessenger.School.DailyCollection.DailyCollectionModel.DailyCollectionItem
import com.vs.schoolmessenger.School.Library.LibUtils
import com.vs.schoolmessenger.databinding.DailyCollectionBinding
import com.vs.schoolmessenger.databinding.ItemFeeCollectionGroupBinding
import com.vs.schoolmessenger.databinding.ItemFeeFooterBinding

/** Prints the collected amounts on the receipt, each exactly as the API sends it. */
class FeeCollectionReceipt(private val binding: DailyCollectionBinding) {

    private val inflater = LayoutInflater.from(binding.root.context)

    fun show(total: String, groups: List<DailyCollectionItem>, dates: String) {
        val currency = LibUtils.currencySymbol(total)
        binding.lblCurrency.isVisible = currency.isNotEmpty()
        binding.lblCurrency.text = currency
        binding.lblTotalLabel.isVisible = total.isNotBlank()
        binding.lblTotal.isVisible = total.isNotBlank()
        binding.lblTotal.text = total
        binding.lblReceiptDates.text = dates
        binding.lnrGroups.removeAllViews()
        groups.forEach { addGroup(it) }
        binding.lnrReceipt.print()
    }

    private fun addGroup(group: DailyCollectionItem) {
        val row = ItemFeeCollectionGroupBinding.inflate(inflater, binding.lnrGroups, true)
        row.lblGroupName.text = nameOf(group.category)
        row.lblGroupTotal.text = group.total.orEmpty()
        linesOf(group).forEach { addLine(row.lnrGroupRows, it) }
    }

    /** A single line with the same name as its group ("Transport" in "Transport") would only repeat the line above. */
    private fun linesOf(group: DailyCollectionItem): List<DailyCollectionData> {
        val lines = group.fee_data.orEmpty()
        val only = lines.singleOrNull()
        return if (only != null && only.type_name == group.category && only.amount == group.total) emptyList() else lines
    }

    private fun addLine(lines: ViewGroup, data: DailyCollectionData) {
        val line = ItemFeeFooterBinding.inflate(inflater, lines, true)
        line.lblFeeName.text = nameOf(data.type_name)
        line.lblFeeAmount.text = data.amount.orEmpty()
    }

    private fun nameOf(name: String?): String =
        if (name.isNullOrBlank()) binding.root.context.getString(R.string.Unknown) else name.trim()
}
