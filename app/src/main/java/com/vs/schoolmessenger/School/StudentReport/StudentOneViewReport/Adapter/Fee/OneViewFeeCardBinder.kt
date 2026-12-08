package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Fee

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.text.HtmlCompat
import androidx.core.widget.ImageViewCompat
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewCarryOverFee
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewFeeItem
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Fee.OneViewFeePaidDetail
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewFeeFormat
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewMoneySum
import com.vs.schoolmessenger.databinding.ItemOneViewFeeCardBinding
import com.vs.schoolmessenger.databinding.ItemOneViewFeeCarryBinding
import com.vs.schoolmessenger.databinding.ItemOneViewFeeHistoryBinding
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Fills one Fee breakdown card (item_one_view_fee_card, design: summary B):
 *  - header: name, group, Paid / Unpaid / Not assigned pill
 *  - pending panel: "₹4,500.00 of ₹15,000.00" (or "Nothing pending"), paid · discount · pending
 *    bar with "Paid & discount · 70%" / "Pending · 30%", and the amount → paid → discount →
 *    pending steps
 *  - payment history (paid_details), collapsed by default, + carried over (carry_over_fee)
 * Amounts are always shown exactly as the API sends them. The bar and % use exact BigDecimal
 * maths (OneViewMoneySum, any currency format) and are hidden when the amounts can't be read.
 */
object OneViewFeeCardBinder {

    /** Payments shown before "Show all N payments". */
    private const val COLLAPSED_ROWS = 3

    /** Fills the card; returns an action that closes its payment history (used when swiping away). */
    fun bind(card: ItemOneViewFeeCardBinding, fee: OneViewFeeItem): () -> Unit {
        val context = card.root.context
        card.lblFeeName.text = decode(fee.fee_name)
        card.lblFeeGroup.text = decode(fee.fee_group_type_name)
        card.lblFeeGroup.visibility = if (fee.fee_group_type_name.isNullOrBlank()) View.GONE else View.VISIBLE

        val notAssigned = OneViewFeeFormat.isNotAssigned(fee.amount, fee.pending_amount)
        bindStatus(card, fee, notAssigned)

        // Exact values of amount / paid / discount / pending (null = can't be read safely)
        val v = OneViewMoneySum.money(listOf(fee.amount, fee.student_paid, fee.discount_given, fee.pending_amount))?.values
        val amount = v?.get(0)
        val paid = v?.get(1)
        val discount = v?.get(2)
        val pending = v?.get(3)

        // Pending headline: always "₹X of ₹Y" as sent (₹0.00 when fully paid, like the design)
        card.lytPendingAmount.visibility = View.VISIBLE
        card.lblNothingPending.visibility = View.GONE
        card.lblCardPending.text = fee.pending_amount.orDash()
        card.lblCardOf.text = context.getString(R.string.one_view_fee_of, fee.amount.orDash())

        // Bar + "Paid & discount · x%" / "Pending · y%"
        val showBar = !notAssigned && amount != null && amount.signum() > 0 &&
                listOf(paid, discount, pending).all { it != null && it.signum() >= 0 }
        card.lytCardBar.visibility = if (showBar) View.VISIBLE else View.GONE
        card.lytCardBarText.visibility = if (showBar) View.VISIBLE else View.GONE
        if (showBar) {
            card.lytCardBar.clipToOutline = true
            val segments = listOf(card.segCardPaid to paid!!, card.segCardDiscount to discount!!, card.segCardPending to pending!!)
            var first = true
            segments.forEach { (view, value) ->
                if (value.signum() <= 0) {
                    view.visibility = View.GONE
                } else {
                    view.visibility = View.VISIBLE
                    val params = view.layoutParams as LinearLayout.LayoutParams
                    params.weight = value.toFloat()
                    params.marginStart = if (first) 0 else dp(view, 2)
                    view.layoutParams = params
                    first = false
                }
            }
            // Share of the fee already settled (paid + discount), whole %, at most 100
            val cleared = paid.add(discount).multiply(BigDecimal(100))
                .divide(amount, 0, RoundingMode.HALF_UP).min(BigDecimal(100)).max(BigDecimal.ZERO)
            card.lblCardCleared.text = context.getString(R.string.one_view_fee_cleared, cleared.toPlainString())
            card.lblCardLeft.text = context.getString(
                R.string.one_view_fee_left, BigDecimal(100).subtract(cleared).toPlainString()
            )
        }

        // How the pending amount is worked out (amounts as sent)
        card.lblStepAmount.text = fee.amount.orDash()
        // Paid and discount are taken off the fee amount (design: "– ₹5,482.00")
        card.lblStepPaid.text = minus(fee.student_paid)
        card.lblStepDiscount.text = minus(fee.discount_given)
        card.lblStepPending.text = fee.pending_amount.orDash()

        return bindHistory(card, fee.paid_details.orEmpty(), fee.carry_over_fee.orEmpty())
    }

    private fun bindStatus(card: ItemOneViewFeeCardBinding, fee: OneViewFeeItem, notAssigned: Boolean) {
        val context = card.root.context
        when {
            notAssigned -> {
                card.lytFeeStatus.setBackgroundResource(R.drawable.bg_one_view_month_chip)
                card.imgFeeStatus.visibility = View.GONE
                card.lblFeeStatus.text = context.getString(R.string.one_view_fee_not_assigned)
                card.lblFeeStatus.setTextColor(ContextCompat.getColor(context, R.color.one_view_text_secondary))
            }
            OneViewFeeFormat.isPaid(fee.pending_status) -> setPill(
                card, R.drawable.bg_one_view_status_approved, R.drawable.ic_one_view_status_approved,
                R.color.one_view_approved_text, context.getString(R.string.one_view_paid)
            )
            else -> setPill(
                card, R.drawable.bg_one_view_status_rejected, R.drawable.ic_one_view_alert_circle,
                R.color.one_view_rejected_text, context.getString(R.string.one_view_fee_unpaid)
            )
        }
    }

    private fun setPill(card: ItemOneViewFeeCardBinding, bg: Int, icon: Int, colorRes: Int, label: String) {
        val color = ContextCompat.getColor(card.root.context, colorRes)
        card.lytFeeStatus.setBackgroundResource(bg)
        card.imgFeeStatus.visibility = View.VISIBLE
        card.imgFeeStatus.setImageResource(icon)
        ImageViewCompat.setImageTintList(card.imgFeeStatus, ColorStateList.valueOf(color))
        card.lblFeeStatus.text = label
        card.lblFeeStatus.setTextColor(color)
    }

    /**
     * Payment history, collapsed by default (design):
     *  - header: "34 payments · 1 carried over" / "No payments yet · 1 carried over" + round toggle
     *  - opened: first [COLLAPSED_ROWS] payments + "Show all N payments" / "Show fewer payments",
     *    then "Carried over from last year" (carry_over_fee) when there is any.
     */
    private fun bindHistory(
        card: ItemOneViewFeeCardBinding,
        payments: List<OneViewFeePaidDetail>,
        carry: List<OneViewCarryOverFee>
    ): () -> Unit {
        val context = card.root.context
        val paymentsText = when (payments.size) {
            0 -> context.getString(R.string.one_view_fee_no_payments)
            1 -> context.getString(R.string.one_view_fee_one_payment)
            else -> context.getString(R.string.one_view_fee_n_payments, payments.size.toString())
        }
        card.lblHistorySummary.text = if (carry.isEmpty()) paymentsText
        else paymentsText + " · " + context.getString(R.string.one_view_fee_n_carried, carry.size.toString())

        // Nothing to open → no toggle
        val canOpen = payments.isNotEmpty() || carry.isNotEmpty()
        card.btnHistoryToggle.visibility = if (canOpen) View.VISIBLE else View.GONE

        var open = false
        var showAll = false
        fun render() {
            card.lytHistoryBody.visibility = if (open) View.VISIBLE else View.GONE
            card.imgHistoryToggle.rotation = if (open) 180f else 0f
            if (!open) return
            bindPayments(card, if (showAll) payments else payments.take(COLLAPSED_ROWS))
            card.lblHistoryShowAll.visibility = if (payments.size > COLLAPSED_ROWS) View.VISIBLE else View.GONE
            card.lblHistoryShowAll.text = if (showAll) context.getString(R.string.one_view_fee_show_fewer)
            else context.getString(R.string.one_view_fee_show_all, payments.size.toString())
        }
        val toggle = View.OnClickListener { if (canOpen) { open = !open; render() } }
        card.lytHistoryHeader.setOnClickListener(toggle)
        card.btnHistoryToggle.setOnClickListener(toggle)
        card.lblHistoryShowAll.setOnClickListener { showAll = !showAll; render() }

        bindCarry(card, carry)
        render()

        // Close: payment history shut and back to the first payments
        return {
            if (open || showAll) {
                open = false
                showAll = false
                render()
            }
        }
    }

    private fun bindCarry(card: ItemOneViewFeeCardBinding, carry: List<OneViewCarryOverFee>) {
        val context = card.root.context
        card.lytCarrySection.visibility = if (carry.isEmpty()) View.GONE else View.VISIBLE
        card.lblCarryCount.text = if (carry.size == 1) context.getString(R.string.one_view_fee_one_fee)
        else context.getString(R.string.one_view_fee_n_fees, carry.size.toString())
        card.lytCarryRows.removeAllViews()
        val inflater = LayoutInflater.from(context)
        carry.forEach { c ->
            val row = ItemOneViewFeeCarryBinding.inflate(inflater, card.lytCarryRows, false)
            row.lblCarryName.text = decode(c.fee_name)
            val group = decode(c.fee_group_type_name)
            row.lblCarryGroup.text = group
            row.lblCarryGroup.visibility = if (group.isBlank()) View.GONE else View.VISIBLE
            // paid_amount as sent; "Not paid yet" when it is 0 / missing
            val paid = c.paid_amount?.trim().orEmpty()
            row.lblCarryPaid.text = context.getString(R.string.one_view_amount_paid, paid.ifEmpty { "—" })
            row.lblCarryNotPaid.visibility =
                if (paid.isEmpty() || OneViewFeeFormat.isZeroAmount(paid)) View.VISIBLE else View.GONE
            card.lytCarryRows.addView(row.root)
        }
    }

    private fun bindPayments(card: ItemOneViewFeeCardBinding, payments: List<OneViewFeePaidDetail>) {
        val context = card.root.context
        card.lytHistoryRows.removeAllViews()
        val inflater = LayoutInflater.from(context)
        payments.forEach { p ->
            val row = ItemOneViewFeeHistoryBinding.inflate(inflater, card.lytHistoryRows, false)
            val date = parseDate(p.paid_date)
            row.lblHistDay.text = date?.get(Calendar.DAY_OF_MONTH)?.toString() ?: "—"
            row.lblHistMonth.text = date?.let { SimpleDateFormat("MMM", Locale.getDefault()).format(it.time) }.orEmpty()
            row.lblHistYear.text = date?.get(Calendar.YEAR)?.toString().orEmpty()
            row.lblHistPaid.text = context.getString(R.string.one_view_amount_paid, p.paid_amount.orDash())
            row.lblHistMeta.text = context.getString(
                R.string.one_view_fee_payment_meta,
                p.amount_given.orDash(), p.discount_amount.orDash(), p.pending_amount.orDash()
            )
            card.lytHistoryRows.addView(row.root)
        }
    }

    /** "DD/MM/YYYY" (API) → Calendar, or null. */
    fun parseDate(raw: String?): Calendar? {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return null
        return try {
            val date = SimpleDateFormat("dd/MM/yyyy", Locale.ENGLISH).apply { isLenient = false }.parse(value)
                ?: return null
            Calendar.getInstance().apply { time = date }
        } catch (e: Exception) {
            null
        }
    }

    private fun dp(view: View, value: Int): Int = (value * view.resources.displayMetrics.density).toInt()

    private fun String?.orDash(): String = if (this.isNullOrBlank()) "—" else this.trim()

    /** "– ₹5,482.00" (the API amount with a minus in front, for the steps); "—" when missing. */
    private fun minus(raw: String?): String = if (raw.isNullOrBlank()) "—" else "– " + raw.trim()

    /** Names can arrive HTML-escaped, sometimes twice ("Term &amp;amp; Other") → "Term & Other". */
    fun decode(raw: String?): String {
        var out = raw?.trim().orEmpty()
        repeat(3) {
            if (!Regex("&(amp|lt|gt|quot|#39|#x27);").containsMatchIn(out)) return out
            out = HtmlCompat.fromHtml(out, HtmlCompat.FROM_HTML_MODE_LEGACY).toString().trim()
        }
        return out
    }
}
