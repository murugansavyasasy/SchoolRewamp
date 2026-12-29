package com.vs.schoolmessenger.Parent.FeeDetails.PaymentProof.Adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import androidx.viewbinding.ViewBinding
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTable.orDash
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProof.FeeBreakDownCustom.FeeItem
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProof.FeeBreakDownCustom.FeeSection
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.databinding.ProofItemFeeChildBinding
import com.vs.schoolmessenger.databinding.ProofItemFeeGroupBinding
import com.vs.schoolmessenger.databinding.ProofItemFeeHeaderBinding

/** The fees of a payment proof. One section is open at a time, at first the top one. */
class FeeAdapter(private val sections: List<FeeSection>) : RecyclerView.Adapter<FeeAdapter.FeeHolder>() {

    private var opened: FeeSection? = sections.firstOrNull()
    private var rows = rows()

    /** Each section, with its fees below the one that is open. */
    private fun rows(): List<Any> = sections.flatMap { listOf(it) + if (it === opened) it.rows else emptyList() }

    private fun toggle(section: FeeSection) {
        opened = section.takeUnless { it === opened }
        rows = rows()
        notifyDataSetChanged()
    }

    override fun getItemCount(): Int = rows.size

    override fun getItemViewType(position: Int): Int = when (rows[position]) {
        is FeeSection -> SECTION
        is FeeItem.Group -> GROUP
        else -> FEE
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FeeHolder {
        val inflater = LayoutInflater.from(parent.context)
        return FeeHolder(
            when (viewType) {
                SECTION -> ProofItemFeeHeaderBinding.inflate(inflater, parent, false)
                    .also { it.lytTexts.stackOnLargeText() }

                GROUP -> ProofItemFeeGroupBinding.inflate(inflater, parent, false)
                    .also { it.lytGroup.stackOnLargeText() }

                else -> ProofItemFeeChildBinding.inflate(inflater, parent, false).also {
                    it.lytName.stackOnLargeText()
                    it.lytAmounts.stackOnLargeText()
                }
            }
        )
    }

    override fun onBindViewHolder(holder: FeeHolder, position: Int) {
        val row = rows[position]
        when (val binding = holder.binding) {
            is ProofItemFeeHeaderBinding -> bind(binding, row as FeeSection)
            is ProofItemFeeGroupBinding -> bind(binding, row as FeeItem.Group)
            is ProofItemFeeChildBinding -> bind(binding, row as FeeItem.Fee)
        }
    }

    private fun bind(binding: ProofItemFeeHeaderBinding, section: FeeSection) = with(binding) {
        lblSection.text = section.title
        lblSectionTotal.showOrHide(leftToRight(section.total))
        imgArrow.rotation = if (section === opened) HALF_TURN else 0f
        root.setOnClickListener { toggle(section) }
    }

    private fun bind(binding: ProofItemFeeGroupBinding, group: FeeItem.Group) = with(binding) {
        lblGroup.text = group.name
        lblGroupAmount.showOrHide(leftToRight(group.amount))
    }

    private fun bind(binding: ProofItemFeeChildBinding, fee: FeeItem.Fee) = with(binding) {
        lblFee.text = fee.name
        lblFeeAmount.showOrHide(leftToRight(fee.amount.takeIf { it != fee.pending })) // else it stands below
        lytAmounts.isVisible = listOf(fee.actual, fee.pending, fee.paid).any { !it.isNullOrBlank() }
        lblActual.text = leftToRight(fee.actual).orDash()
        lblPending.text = leftToRight(fee.pending).orDash()
        lblPaid.text = leftToRight(fee.paid).orDash()
    }

    class FeeHolder(val binding: ViewBinding) : RecyclerView.ViewHolder(binding.root)

    private companion object {
        const val SECTION = 0
        const val GROUP = 1
        const val FEE = 2
        const val HALF_TURN = 180f
    }
}
