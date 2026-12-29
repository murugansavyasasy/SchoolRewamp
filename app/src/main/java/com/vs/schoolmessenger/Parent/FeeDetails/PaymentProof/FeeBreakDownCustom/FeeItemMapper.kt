package com.vs.schoolmessenger.Parent.FeeDetails.PaymentProof.FeeBreakDownCustom

import android.content.Context
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProofModel.PaymentProofDataModel.PaymentProofFeeDetails
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProofModel.PaymentProofFeeDetailsModel.CarryOverModel.CarryOverFee
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProofModel.PaymentProofFeeDetailsModel.HostelModel.HostelFee
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProofModel.PaymentProofFeeDetailsModel.OthersModel.GenericFee
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProofModel.PaymentProofFeeDetailsModel.Quantity
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProofModel.PaymentProofFeeDetailsModel.TermModel.Term
import com.vs.schoolmessenger.Parent.FeeDetails.PaymentProofModel.PaymentProofFeeDetailsModel.TransportModel.TransportFee
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewMoneySum

/** The fees of a payment proof as sections. A kind of fee that is not in it gets no section. */
class FeeItemMapper(private val context: Context) {

    fun sections(fees: PaymentProofFeeDetails): List<FeeSection> = listOfNotNull(
        fees.term.orNull()?.let(::terms),
        fees.others.orNull()?.let(::others),
        *fees.carryover.orEmpty().map(::carryover).toTypedArray(),
        fees.transport.orNull()?.let(::transport),
        fees.hostel.orNull()?.let(::hostel),
        fees.quantity.orNull()?.let(::quantity)
    )

    private fun terms(terms: List<Term>): FeeSection {
        val rows = terms.flatMap { term ->
            term.fees_details.orEmpty().map { fee ->
                FeeItem.Fee(
                    name = join(term.term_name, fee.fee_name), amount = fee.amount_to_be_paid,
                    actual = fee.fee_amount, pending = fee.amount_to_be_paid, paid = fee.actual_paid
                )
            }
        }
        return FeeSection(context.getString(R.string.term_fees), sum(rows.map { it.amount }), rows)
    }

    private fun others(fees: List<GenericFee>): FeeSection {
        val rows = fees.groupBy { it.fee_id }.values.flatMap { entries ->
            val group = FeeItem.Group(entries.first().fee_name.orEmpty(), sum(entries.map { it.amount_to_be_paid }))
            listOf(group) + entries.flatMap { it.month_details.orEmpty() }.map { month ->
                FeeItem.Fee(
                    name = month.month_name.orEmpty(), amount = month.amount_to_be_paid,
                    actual = month.amount_per_month, pending = month.pending, paid = month.paid
                )
            }
        }
        return FeeSection(context.getString(R.string.other_fees), sum(fees.map { it.amount_to_be_paid }), rows)
    }

    /** Each year that is carried over is a section of its own, with the total the API sends for it. */
    private fun carryover(year: CarryOverFee): FeeSection {
        val rows = year.carry_over_fee.orEmpty().groupBy { it.fee_id }.values.flatMap { entries ->
            val group = FeeItem.Group(entries.first().fee_name.orEmpty(), sum(entries.map { it.pending_amount }))
            listOf(group) + entries.map {
                FeeItem.Fee(
                    name = it.fee_group_type_name.orEmpty(), amount = it.pending_amount,
                    actual = it.fee_amount, pending = it.pending_amount, paid = it.paid_amount
                )
            }
        }
        val name = leftToRight(year.fee_group_type_name?.trim()) // "2024-2025"
        val title = context.getString(R.string.carryover) + if (name == null) "" else " ($name)"
        return FeeSection(title, year.amount_to_be_paid, rows)
    }

    private fun transport(routes: List<TransportFee>): FeeSection {
        val rows = routes.flatMap { route ->
            listOf(FeeItem.Group(join(route.route_name, route.route_fee_type_name), route.pending_amount)) +
                route.bus_month_details.orEmpty().map {
                    FeeItem.Fee(
                        name = it.month_name.orEmpty(), amount = it.pending_amount,
                        actual = it.fee_amount, pending = it.pending_amount, paid = it.paid_amount
                    )
                }
        }
        return FeeSection(context.getString(R.string.transport), sum(routes.map { it.pending_amount }), rows)
    }

    private fun hostel(hostels: List<HostelFee>): FeeSection {
        val rows = hostels.flatMap { hostel ->
            listOf(FeeItem.Group(hostel.nameAndBed(), hostel.pending_amount)) +
                hostel.month_details.orEmpty().map {
                    FeeItem.Fee(
                        name = it.month_name.orEmpty(), amount = it.pending_amount,
                        actual = it.actual_amount, pending = it.pending_amount, paid = it.paid_amount
                    )
                }
        }
        return FeeSection(context.getString(R.string.hostel), sum(hostels.map { it.pending_amount }), rows)
    }

    /** The API has no paid amount for these. */
    private fun quantity(fees: List<Quantity>): FeeSection {
        val rows = fees.map {
            FeeItem.Fee(
                name = it.fee_name.orEmpty(), amount = it.amount_to_be_paid,
                actual = it.uom_price, pending = it.amount_to_be_paid, paid = null
            )
        }
        return FeeSection(context.getString(R.string.quantity_fees), sum(fees.map { it.amount_to_be_paid }), rows)
    }

    /** "Boys hostel (Room 12, Bed 3)" */
    private fun HostelFee.nameAndBed(): String {
        val place = listOf(R.string.room to room_no, R.string.Bed to bed_no)
            .filterNot { (_, number) -> number.isNullOrBlank() }
            .joinToString { (name, number) -> "${context.getString(name)} $number" }
        return hostel_name.orEmpty() + if (place.isEmpty()) "" else " ($place)"
    }

    private fun join(vararg names: String?): String =
        names.filterNot { it.isNullOrBlank() }.joinToString(" - ") { it.orEmpty().trim() }

    /** Null when the amounts cannot be added up safely; the total is then not shown. */
    private fun sum(amounts: List<String?>): String? = OneViewMoneySum.sum(amounts.filterNot { it.isNullOrBlank() })

    private fun <T> List<T>?.orNull(): List<T>? = this?.takeIf { it.isNotEmpty() }
}
