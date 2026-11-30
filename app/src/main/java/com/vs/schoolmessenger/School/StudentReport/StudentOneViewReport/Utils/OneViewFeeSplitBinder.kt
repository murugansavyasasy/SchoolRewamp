package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils

import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.databinding.LayoutOneViewFeeSplitBinding

/**
 * Fills the shared fee card (layout_one_view_fee_split) used by Transport and Hostel.
 *
 * Amounts are shown exactly as received. The bar split and "Discount · x%" come from
 * [OneViewFeeBar] (exact amount ÷ total, any currency format). A zero discount shows just
 * "Discount" and no green segment (Hostel design).
 */
object OneViewFeeSplitBinder {

    fun bind(
        card: LayoutOneViewFeeSplitBinding,
        title: String,
        total: String?,
        paid: String?,
        pending: String?,
        discount: String?
    ) {
        val context = card.root.context
        val dash = context.getString(R.string.one_view_empty_value)
        fun String?.orDash() = if (this.isNullOrBlank()) dash else this.trim()

        card.lblFeeTitle.text = title
        card.lblTotalFee.text = total.orDash()
        card.lblPaidAmount.text = paid.orDash()
        card.lblPendingAmount.text = pending.orDash()
        card.lblDiscountAmount.text = discount.orDash()

        val split = OneViewFeeBar.split(total, paid, pending, discount)
        card.lblDiscountLabel.text = if (split != null && split.discount.signum() > 0) {
            context.getString(R.string.one_view_discount_percent, OneViewMoneySum.percentLabel(split.discount))
        } else {
            context.getString(R.string.one_view_discount)
        }
        OneViewFeeBar.bind(card.lytFeeBar, card.segPaid, card.segPending, card.segDiscount, split, showLabels = true)
    }
}
