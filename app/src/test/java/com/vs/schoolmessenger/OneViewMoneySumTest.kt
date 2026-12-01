package com.vs.schoolmessenger

import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewMoneySum
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OneViewMoneySumTest {

    private fun sum(vararg a: String?) = OneViewMoneySum.sum(a.toList())

    @Test fun rupeeIndianGrouping() {
        assertEquals("₹7,500.00", sum("₹2,500.00", "₹5,000.00"))
        assertEquals("₹1,05,000.00", sum("₹50,500.00", "₹54,500.00"))
        assertEquals("₹10,00,000.00", sum("₹1,00,000.00", "₹9,00,000.00"))
    }

    @Test fun dollarsWestern() {
        assertEquals("$1,000,000.50", sum("$999,999.25", "$1.25"))
        assertEquals("$1,000.00", sum("$999.99", "$0.01"))   // exact, no float error
    }

    @Test fun threeDecimalCurrency() {
        assertEquals("KD 3.750", sum("KD 1.500", "KD 2.250"))
        assertEquals("KD 1,001.000", sum("KD 1,000.500", "KD 0.500"))
    }

    @Test fun europeanAndSpaces() {
        assertEquals("1.235,56 €", sum("1.234,56 €", "1,00 €"))
        assertEquals("2 000,50 zł", sum("1 000,25 zł", "1 000,25 zł"))
    }

    @Test fun noDecimals() {
        assertEquals("AED 3,000", sum("AED 2,000", "AED 1,000"))
        assertEquals("₹1,500", sum("₹500", "₹1,000"))
    }

    @Test fun mixedDecimalPlaces() {
        assertEquals("₹1,500.50", sum("₹500", "₹1,000.50"))
    }

    @Test fun arabicDigits() {
        assertEquals("٣٬٥٠٠٫٠٠ د.إ", sum("٢٬٠٠٠٫٠٠ د.إ", "١٬٥٠٠٫٠٠ د.إ"))
    }

    @Test fun refusesWhenUnsure() {
        assertNull(sum("₹500.00", "$500.00"))          // different currencies
        assertNull(sum("₹500.00", null))               // missing amount
        assertNull(sum("₹500.00", "—"))                // unreadable amount
        assertNull(sum())                              // nothing to add
        assertNull(sum("12,5", "1,234.50"))            // conflicting formats
    }

    @Test fun singleAmount() {
        assertEquals("₹10,000.00", sum("₹10,000.00"))
    }

    // ---- fee bar split (amount ÷ total) and Discounts header total

    private fun split(t: String, p: String, pe: String, d: String) =
        com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewFeeBar.split(t, p, pe, d)

    @Test fun feeSplitDesignExample() {
        val s = split("₹15,000.00", "₹10,000.00", "₹4,500.00", "₹500.00")!!
        assertEquals("66.67", s.paid.toPlainString())
        assertEquals("30.00", s.pending.toPlainString())
        assertEquals("3.33", s.discount.toPlainString())
        assertEquals("3.33", OneViewMoneySum.percentLabel(s.discount))
    }

    @Test fun feeSplitNothingPaid() {
        val s = split("₹50,500.00", "₹0.00", "₹50,500.00", "₹0.00")!!
        assertEquals("0.00", s.paid.toPlainString())
        assertEquals("100.00", s.pending.toPlainString())
        assertEquals("0.00", s.discount.toPlainString())
    }

    @Test fun feeSplitThreeDecimals() {
        val s = split("KD 2.000", "KD 1.500", "KD 0.500", "KD 0.000")!!
        assertEquals("75.00", s.paid.toPlainString())
        assertEquals("25.00", s.pending.toPlainString())
    }

    @Test fun feeSplitRefusesWhenUnsure() {
        assertNull(split("₹0.00", "₹0.00", "₹0.00", "₹0.00"))        // total 0
        assertNull(split("₹1,000.00", "—", "₹1,000.00", "₹0.00"))    // unreadable part
        assertNull(split("₹1,000.00", "$500.00", "₹500.00", "₹0.00")) // mixed currency
    }

    @Test fun discountsHeaderTotal() {
        assertEquals("₹1,500.00", sum("₹500.00", "₹1,000.00"))
        assertEquals("₹54,537.00", sum("₹50.00", "₹7,500.00", "₹46,987.00"))
    }

    @Test fun percentLabel() {
        assertEquals("5", OneViewMoneySum.percentLabel(java.math.BigDecimal("5.00")))
        assertEquals("12.5", OneViewMoneySum.percentLabel(java.math.BigDecimal("12.50")))
        assertEquals("0", OneViewMoneySum.percentLabel(java.math.BigDecimal("0.00")))
    }

    // ---- chart labels in the API's currency style (Fee details summary)

    @Test fun moneyFormatsLikeTheApi() {
        val m = OneViewMoneySum.money(listOf("₹42,000.00", "₹30,000.00", "₹10,500.00", "₹1,500.00"))!!
        assertEquals("₹40,500", m.formatWhole(java.math.BigDecimal("40500")))      // Payable ₹40,500
        assertEquals("₹10,500", m.formatWhole(java.math.BigDecimal("10500.00")))   // ₹10,500 due
        assertEquals("₹1,05,000.00", m.format(java.math.BigDecimal("105000")))
        assertEquals("₹0", m.formatCompact(java.math.BigDecimal.ZERO))
        assertEquals("₹14K", m.formatCompact(java.math.BigDecimal("14000")))
        assertEquals("₹28K", m.formatCompact(java.math.BigDecimal("28000")))
        assertEquals("₹42K", m.formatCompact(java.math.BigDecimal("42000")))
        assertEquals("₹10.5K", m.formatCompact(java.math.BigDecimal("10500")))
        assertEquals("₹500", m.formatCompact(java.math.BigDecimal("500")))
    }

    @Test fun moneyFormatsOtherCurrencies() {
        val kd = OneViewMoneySum.money(listOf("KD 1.500", "KD 2.250"))!!
        assertEquals("KD 3.750", kd.format(java.math.BigDecimal("3.75")))
        assertEquals("KD 4", kd.formatWhole(java.math.BigDecimal("3.75")))
        val eur = OneViewMoneySum.money(listOf("1.234,56 €"))!!
        assertEquals("1,2K €", eur.formatCompact(java.math.BigDecimal("1234.56")))
    }
}
