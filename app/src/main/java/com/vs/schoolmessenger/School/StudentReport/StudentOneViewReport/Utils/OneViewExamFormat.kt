package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils

import java.math.BigDecimal

/** Shared value rules for the Exam screens (from the exam-analytics API notes). */
object OneViewExamFormat {

    enum class Trend { UP, STEADY, DOWN }

    /** summary: improving / steady / declining; subject: up / steady / down. */
    fun trendOf(raw: String?): Trend = when (raw?.trim()?.lowercase()) {
        "improving", "up" -> Trend.UP
        "declining", "down" -> Trend.DOWN
        else -> Trend.STEADY
    }

    /** "PASS" / "P" = passed, "FAIL" / "F" = failed, anything else = no result. */
    fun isPass(result: String?): Boolean =
        result?.trim()?.uppercase().let { it == "PASS" || it == "P" }

    fun isFail(result: String?): Boolean =
        result?.trim()?.uppercase().let { it == "FAIL" || it == "F" }

    /** "7" → "+7", "-3" → "−3", "0" → "0" (design uses a real minus sign). */
    fun signed(raw: String?): String {
        val value = raw?.trim()?.toBigDecimalOrNull() ?: return raw?.trim().orEmpty()
        val plain = value.abs().stripTrailingZeros().toPlainString()
        return when {
            value.signum() > 0 -> "+$plain"
            value.signum() < 0 -> "−$plain"
            else -> "0"
        }
    }

    fun isNegative(raw: String?): Boolean =
        (raw?.trim()?.toBigDecimalOrNull() ?: BigDecimal.ZERO).signum() < 0

    /** "" / null → null (no mark), otherwise the number. */
    fun valueOrNull(raw: String?): Float? = raw?.trim()?.takeIf { it.isNotEmpty() }?.toFloatOrNull()
}
