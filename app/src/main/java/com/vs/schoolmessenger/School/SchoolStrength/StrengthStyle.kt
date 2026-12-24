package com.vs.schoolmessenger.School.SchoolStrength

import android.content.Context
import android.content.res.ColorStateList
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.ColorUtils
import androidx.core.view.isVisible
import androidx.core.widget.TextViewCompat
import com.vs.schoolmessenger.Dashboard.School.FontSpan
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.databinding.ItemStrengthCountsBinding

/**
 * Colours and texts shared by the summary and the standards. Students and boys have the school's own colour, so staffs
 * and girls get another colour in a school whose own colour is too close to theirs.
 */
class StrengthStyle(private val context: Context) {

    private val hue = FloatArray(3).also { ColorUtils.colorToHSL(colorOf(R.color.PrimaryColor), it) }.first()
    private val isGreenSchool = hue in 70f..180f
    private val isRedSchool = hue < 25f || hue > 300f
    private val boldFont = ResourcesCompat.getFont(context, R.font.app_font_bold)

    private val ink = colorOf(R.color.sc_ink)
    val student = colorOf(R.color.PrimaryColor)
    private val studentText = colorOf(R.color.sc_primary_strong)
    val staff = colorOf(if (isGreenSchool) R.color.sc_ink else R.color.sc_strength_staff)
    val staffText = colorOf(if (isGreenSchool) R.color.sc_ink else R.color.sc_strength_staff_text)
    val female = colorOf(if (isRedSchool) R.color.violet_color else R.color.sc_strength_female)
    private val femaleText = colorOf(if (isRedSchool) R.color.violet_color else R.color.sc_strength_female_text)
    val other = colorOf(R.color.sc_strength_other)
    private val otherText = colorOf(R.color.sc_ink_secondary)

    private fun colorOf(@ColorRes color: Int) = ContextCompat.getColor(context, color)

    /** "Boys 5" with the count in bold. */
    fun showCount(view: TextView, label: String, count: String?, iconColor: Int, countColor: Int = ink) {
        view.text = withBold("$label ", count.orZero(), countColor)
        tintIcon(view, iconColor)
    }

    fun withBold(label: String, value: String, valueColor: Int = ink): CharSequence =
        SpannableStringBuilder(label).apply {
            val start = length
            append(value)
            boldFont?.let { setSpan(FontSpan(it), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
            setSpan(ForegroundColorSpan(valueColor), start, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }

    /** "15 Total": the number in the size of the view, its label smaller by [labelScale]. */
    fun showNumber(view: TextView, number: String, label: String, labelScale: Float) {
        view.text = SpannableStringBuilder(number).apply {
            append("  ").append(label)
            setSpan(RelativeSizeSpan(labelScale), number.length, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
        }
    }

    fun tintIcon(view: TextView, color: Int) =
        TextViewCompat.setCompoundDrawableTintList(view, ColorStateList.valueOf(color))

    /** Boys, girls and not specified with their icons, and the same split as a bar. */
    fun showGenders(line: ItemStrengthCountsBinding, bar: StrengthBarView, boys: String?, girls: String?, others: String?) {
        showCount(line.lblBoys, context.getString(R.string.boys), boys, student, studentText)
        showCount(line.lblGirls, context.getString(R.string.girls), girls, female, femaleText)
        showCount(line.lblNotSpecified, context.getString(R.string.not_specified), others, other, otherText)
        line.lblBoys.setTextColor(studentText)
        line.lblGirls.setTextColor(femaleText)
        bar.setParts(
            StrengthBarView.Part(boys.toCount(), student),
            StrengthBarView.Part(girls.toCount(), female),
            StrengthBarView.Part(others.toCount(), other)
        )
    }

    /** "+ 8 from last year"; [message] is what the API sends when there is no last year. */
    fun showGrowth(view: TextView, now: Int, before: Int?, message: String?) {
        view.isVisible = before != null || !message.isNullOrBlank()
        val change = now - (before ?: now)
        val lastYear = context.getString(R.string.from_last_year)
        view.text = when {
            !message.isNullOrBlank() -> message
            change > 0 -> "+ $change $lastYear"
            change < 0 -> "- ${-change} $lastYear"
            else -> context.getString(R.string.no_changes_from_last_year)
        }
        val isCompared = message.isNullOrBlank()
        val (icon, color) = when {
            isCompared && change > 0 -> R.drawable.ic_sc_trend_up_bold to R.color.sc_success
            isCompared && change < 0 -> R.drawable.ic_sc_trend_down_bold to R.color.sc_danger
            else -> 0 to R.color.sc_ink_secondary
        }
        view.setTextColor(colorOf(color))
        view.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0)
        tintIcon(view, colorOf(color))
    }
}

/** Counts come as text; an empty or unreadable one counts as 0. */
fun String?.toCount(): Int = this?.trim()?.toIntOrNull()?.coerceAtLeast(0) ?: 0

fun String?.orZero(): String = if (isNullOrBlank()) "0" else this.trim()
