package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils

import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Adds up money strings the API already formatted for the country and returns the total in the
 * same style — used for the Fee → Payments "Received" card (the receipts API sends no total).
 *
 * Works with any currency text and style, e.g. "₹1,00,000.00", "$1,250.50", "KD 1.500",
 * "1.234,56 €", "1 000,50 zł", "AED 2,000", Arabic-Indic digits ("٣٬٥٠٠٫٠٠").
 *  - Exact BigDecimal maths (no Float/Double), no rounding.
 *  - Output keeps the first amount's currency text, decimal places (largest seen), grouping
 *    separator and grouping style (Indian 1,00,000 / Western 100,000) and digit script.
 *  - Returns null (caller hides the total) instead of guessing when it cannot be sure:
 *    a blank or unreadable amount, different currencies, or conflicting number formats.
 */
object OneViewMoneySum {

    private const val DOT = '.'
    private const val COMMA = ','
    private const val AR_DECIMAL = '٫'      // ٫
    private const val AR_GROUP = '٬'        // ٬
    private const val NO_DECIMAL = '\u0000'      // amounts have no decimal part

    // Characters that can only be thousands separators.
    private val ALWAYS_GROUP = setOf(' ', ' ', ' ', '\'', '’', AR_GROUP)

    private class Piece(
        val prefix: String,     // currency text before the number (sign removed)
        val suffix: String,     // currency text after the number
        val negative: Boolean,
        val body: String        // digits + separators only
    )

    /** Result of reading a set of formatted amounts with one consistent format. */
    internal class Reading(
        val values: List<BigDecimal>,
        val scale: Int,
        val decimal: Char,
        val group: Char?,
        val indian: Boolean,
        val zero: Char,
        val prefix: String,
        val suffix: String
    )

    /** Total of [amounts] in the same format, or null when it cannot be worked out safely. */
    fun sum(amounts: List<String?>): String? {
        val r = read(amounts) ?: return null
        val total = r.values.fold(BigDecimal.ZERO, BigDecimal::add)
        return format(total, r.scale, r.decimal, r.group, r.indian, r.zero, r.prefix, r.suffix)
    }

    /**
     * Exact numeric values of [amounts] (same order), read with one consistent format —
     * e.g. total / paid / pending / discount of one fee. Null when it cannot be done safely.
     */
    fun values(amounts: List<String?>): List<BigDecimal>? = read(amounts)?.values

    /** part ÷ total × 100, exact to 2 decimals (half-up); 0 when total is 0 or less. */
    fun percent(part: BigDecimal, total: BigDecimal): BigDecimal =
        if (total.signum() <= 0) BigDecimal.ZERO
        else part.multiply(BigDecimal(100)).divide(total, 2, RoundingMode.HALF_UP)

    /**
     * Reads [amounts] with one consistent format and returns their exact values plus a writer
     * that formats new amounts in the same currency style (charts, "due" labels). Null when the
     * amounts cannot be read safely.
     */
    fun money(amounts: List<String?>): Money? = read(amounts)?.let { Money(it) }

    /** Exact values of a set of API amounts + their currency style. */
    class Money internal constructor(private val r: Reading) {
        val values: List<BigDecimal> get() = r.values

        /** Same decimals as the API amounts: 10500 → "₹10,500.00". */
        fun format(value: BigDecimal): String =
            OneViewMoneySum.format(value.setScale(r.scale, RoundingMode.HALF_UP), r.scale, r.decimal, r.group, r.indian, r.zero, r.prefix, r.suffix)

        /** Whole number (half-up), for chart labels: 10500.5 → "₹10,501". */
        fun formatWhole(value: BigDecimal): String =
            OneViewMoneySum.format(value.setScale(0, RoundingMode.HALF_UP), 0, r.decimal, r.group, r.indian, r.zero, r.prefix, r.suffix)

        /** Axis labels: below 1,000 whole ("₹500"), else thousands with 1 decimal ("₹5K", "₹10.5K"). */
        fun formatCompact(value: BigDecimal): String {
            if (value.abs() < BigDecimal(1000)) return formatWhole(value)
            val k = value.divide(BigDecimal(1000), 1, RoundingMode.HALF_UP).stripTrailingZeros()
            var text = (if (k.scale() < 0) k.setScale(0) else k).abs().toPlainString()
            val dec = if (r.decimal == NO_DECIMAL) DOT else r.decimal
            text = text.replace('.', dec)
            if (r.zero != '0') text = text.map { if (it in '0'..'9') r.zero + (it - '0') else it }.joinToString("")
            val sign = if (value.signum() < 0) "-" else ""
            return sign + r.prefix + text + "K" + r.suffix
        }
    }

    /** 3.33 → "3.33", 5.00 → "5" — for labels such as "Discount · 3.33%". */
    fun percentLabel(percent: BigDecimal): String =
        percent.stripTrailingZeros().let { if (it.scale() < 0) it.setScale(0) else it }.toPlainString()

    private fun read(amounts: List<String?>): Reading? {
        if (amounts.isEmpty()) return null
        val pieces = amounts.map { split(it) ?: return null }

        // Every amount must carry the same currency text.
        val prefix = pieces[0].prefix
        val suffix = pieces[0].suffix
        if (pieces.any { it.prefix.trim() != prefix.trim() || it.suffix.trim() != suffix.trim() }) return null

        val decimal = decimalSeparator(pieces.map { it.body }) ?: return null

        val values = ArrayList<BigDecimal>(pieces.size)
        var scale = 0
        var groupChar: Char? = null
        var indianSeen = false
        var westernSeen = false
        var ungroupedLong = false

        for (piece in pieces) {
            val body = piece.body
            val decIdx = if (decimal == NO_DECIMAL) -1 else body.lastIndexOf(decimal)
            val intPart = if (decIdx >= 0) body.substring(0, decIdx) else body
            val fracPart = if (decIdx >= 0) body.substring(decIdx + 1) else ""
            if (fracPart.any { !it.isDigit() }) return null

            // Grouping inside the whole-number part: one separator kind, valid group sizes.
            val seps = intPart.filter { !it.isDigit() }.toSet()
            if (seps.size > 1 || seps.any { it == decimal || it == AR_DECIMAL }) return null
            if (seps.size == 1) {
                val sep = seps.first()
                if (groupChar != null && groupChar != sep) return null
                groupChar = sep
                when (groupStyle(intPart.split(sep))) {
                    GroupStyle.INDIAN -> indianSeen = true
                    GroupStyle.WESTERN -> westernSeen = true
                    GroupStyle.EITHER -> Unit
                    GroupStyle.INVALID -> return null
                }
            } else if (intPart.length > 3) {
                ungroupedLong = true
            }
            if (indianSeen && westernSeen) return null

            val intDigits = ascii(intPart.filter { it.isDigit() }) ?: return null
            val fracDigits = ascii(fracPart) ?: return null
            val value = BigDecimal(if (fracDigits.isEmpty()) intDigits else "$intDigits.$fracDigits")
            values += if (piece.negative) value.negate() else value
            scale = maxOf(scale, fracDigits.length)
        }

        return Reading(
            values = values,
            scale = scale,
            decimal = decimal,
            group = groupChar ?: if (ungroupedLong) null else defaultGroup(decimal),
            indian = indianSeen || (!westernSeen && looksIndian(prefix + suffix)),
            zero = zeroOf(pieces[0].body),
            prefix = prefix,
            suffix = suffix
        )
    }

    // ---------------------------------------------------------------- parsing

    private fun split(raw: String?): Piece? {
        val s = raw?.trim().orEmpty()
        val first = s.indexOfFirst { it.isDigit() }
        if (first < 0) return null
        val last = s.indexOfLast { it.isDigit() }
        val body = s.substring(first, last + 1)
        if (body.any { !it.isDigit() && it != DOT && it != COMMA && it != AR_DECIMAL && it !in ALWAYS_GROUP }) {
            return null
        }
        val rawPrefix = s.substring(0, first)
        val suffix = s.substring(last + 1)
        val negative = rawPrefix.any { it == '-' || it == '−' } || suffix.trim().startsWith("-")
        val prefix = rawPrefix.filterNot { it == '-' || it == '−' }
        return Piece(prefix, suffix.filterNot { it == '-' || it == '−' }, negative, body)
    }

    /**
     * Decides the decimal separator from all amounts together:
     *  - '٫' is always decimal; two different marks ("1,234.56", "1.234,56") → the last one;
     *  - a single mark followed by other than 3 digits ("50.00", "12,5") → decimal;
     *  - a mark used more than once ("1,00,000", "1.000.000") → grouping.
     * Still unclear (only "x,xxx" / "x.xxx"): ',' is grouping, '.' is decimal ("KD 1.500").
     * Returns NO_DECIMAL when there is no decimal part, null when the amounts disagree.
     */
    private fun decimalSeparator(bodies: List<String>): Char? {
        var decided: Char? = null
        val grouping = mutableSetOf<Char>()
        var conflict = false

        fun vote(c: Char) {
            if (decided != null && decided != c) conflict = true
            decided = c
        }

        for (body in bodies) {
            if (AR_DECIMAL in body) vote(AR_DECIMAL)
            val marks = body.filter { it == DOT || it == COMMA }
            val kinds = marks.toSet()
            when {
                kinds.size == 2 -> {
                    val dec = marks.last()
                    vote(dec)
                    grouping += kinds.first { it != dec }
                }
                kinds.size == 1 && marks.length > 1 -> grouping += marks[0]
                kinds.size == 1 -> {
                    val c = marks[0]
                    val after = body.length - body.lastIndexOf(c) - 1
                    if (after != 3) vote(c)
                }
            }
        }
        if (conflict) return null
        decided?.let { return if (it in grouping) null else it }

        // Only ambiguous "x,xxx" / "x.xxx" amounts (or none at all).
        val ambiguousDot = bodies.any { b -> b.count { it == DOT } == 1 && COMMA !in b }
        return if (ambiguousDot && DOT !in grouping) DOT else NO_DECIMAL
    }

    private enum class GroupStyle { INDIAN, WESTERN, EITHER, INVALID }

    /** Groups of a grouped whole number, e.g. ["1","00","000"] → INDIAN, ["1","000","000"] → WESTERN. */
    private fun groupStyle(groups: List<String>): GroupStyle {
        if (groups.size < 2 || groups.last().length != 3) return GroupStyle.INVALID
        if (groups.first().isEmpty() || groups.first().length > 3) return GroupStyle.INVALID
        val middle = groups.subList(1, groups.size - 1)
        return when {
            middle.isEmpty() -> GroupStyle.EITHER
            middle.all { it.length == 2 } && groups.first().length <= 2 -> GroupStyle.INDIAN
            middle.all { it.length == 3 } -> GroupStyle.WESTERN
            else -> GroupStyle.INVALID
        }
    }

    /** Any script's digits → "0".."9"; null if a character is not a decimal digit. */
    private fun ascii(digits: String): String? {
        val sb = StringBuilder(digits.length)
        for (c in digits) {
            val d = Character.digit(c, 10)
            if (d < 0) return null
            sb.append('0' + d)
        }
        return sb.toString()
    }

    private fun zeroOf(body: String): Char {
        val c = body.first { it.isDigit() }
        return c - Character.digit(c, 10)
    }

    private fun defaultGroup(decimal: Char): Char = when (decimal) {
        COMMA -> DOT
        AR_DECIMAL -> AR_GROUP
        else -> COMMA
    }

    private fun looksIndian(currencyText: String): Boolean {
        val t = currencyText.trim().uppercase()
        return '₹' in t || t.startsWith("RS") || t.contains("INR")
    }

    // ---------------------------------------------------------------- formatting

    private fun format(
        total: BigDecimal, scale: Int, decimal: Char, group: Char?, indian: Boolean,
        zero: Char, prefix: String, suffix: String
    ): String {
        val plain = total.abs().setScale(scale).toPlainString()
        val intPart = plain.substringBefore('.')
        val fracPart = if (scale > 0) plain.substringAfter('.') else ""

        val grouped = if (group == null) intPart else groupDigits(intPart, group, indian)
        var number = if (fracPart.isEmpty()) grouped else grouped + decimal + fracPart
        if (zero != '0') number = number.map { if (it in '0'..'9') zero + (it - '0') else it }.joinToString("")

        val sign = if (total.signum() < 0) "-" else ""
        return sign + prefix + number + suffix
    }

    private fun groupDigits(digits: String, sep: Char, indian: Boolean): String {
        if (digits.length <= 3) return digits
        val parts = ArrayDeque<String>()
        parts.addFirst(digits.takeLast(3))
        var rest = digits.dropLast(3)
        val size = if (indian) 2 else 3
        while (rest.length > size) {
            parts.addFirst(rest.takeLast(size))
            rest = rest.dropLast(size)
        }
        if (rest.isNotEmpty()) parts.addFirst(rest)
        return parts.joinToString(sep.toString())
    }
}
