package com.vs.schoolmessenger.School.ExamMarkUpload.ReviewAndEditMarks.Data

import java.math.BigDecimal

/**
 * Formats a mark for display/API without a useless trailing ".0":
 * 100.0 -> "100", 8.5 -> "8.5", 7.25 -> "7.25".
 */
fun Double.toMarkText(): String =
    BigDecimal(this.toString()).stripTrailingZeros().toPlainString()

/**
 * Normalises a decimal mark string coming from the API / extracted sheet
 * ("8.0" -> "8", "8.50" -> "8.5"). Non-numeric values (AB, NA, grades,
 * remarks) and plain integers are returned trimmed and otherwise unchanged.
 */
fun String?.normalizeMarkText(): String {
    val trimmed = this?.trim().orEmpty()
    if (!trimmed.contains('.')) return trimmed
    return trimmed.toBigDecimalOrNull()?.stripTrailingZeros()?.toPlainString() ?: trimmed
}
