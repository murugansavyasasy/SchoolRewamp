package com.vs.schoolmessenger.Parent.FeeDetails.PaymentProof.FeeBreakDownCustom

/** One kind of fee in a payment proof, with the rows below it in the order they are shown. */
class FeeSection(val title: String, val total: String?, val rows: List<FeeItem>)

/** A row below a [FeeSection]. The amounts are null when the API has none for this kind of fee. */
sealed class FeeItem {

    class Group(val name: String, val amount: String?) : FeeItem()

    class Fee(
        val name: String, val amount: String?, val actual: String?, val pending: String?, val paid: String?
    ) : FeeItem()
}
