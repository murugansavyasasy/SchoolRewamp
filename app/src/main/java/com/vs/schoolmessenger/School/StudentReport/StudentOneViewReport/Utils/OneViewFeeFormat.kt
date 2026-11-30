package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils

/**
 * Display rules for the Fee screen. Money values are never converted or calculated here —
 * they are shown exactly as the API formats them for the country (₹, $, KD, ...).
 */
object OneViewFeeFormat {

    /** pending_status "1" = Paid; anything else = Unpaid. */
    fun isPaid(pendingStatus: String?): Boolean = pendingStatus?.trim() == "1"

    /**
     * True when a formatted amount is zero ("₹0.00", "$0", "KD 0.000"). Only checks that every
     * digit is 0 — no parsing — so it works with any currency symbol or separator.
     */
    fun isZeroAmount(raw: String?): Boolean {
        val digits = raw.orEmpty().filter { it.isDigit() }
        return digits.isNotEmpty() && digits.all { it == '0' }
    }

    /** API rule: "Not assigned" when amount is 0 (or missing) or pending_amount is empty. */
    fun isNotAssigned(amount: String?, pendingAmount: String?): Boolean =
        amount.isNullOrBlank() || isZeroAmount(amount) || pendingAmount.isNullOrBlank()

    /** "razorpay" → "Razorpay" (design); blank → null so the caller can show a default. */
    fun providerLabel(provider: String?): String? =
        provider?.trim()?.takeIf { it.isNotEmpty() }?.replaceFirstChar { it.uppercase() }
}
