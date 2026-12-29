package com.vs.schoolmessenger.Parent.ClassTestMark

import android.content.Context
import android.text.style.AbsoluteSizeSpan
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.text.BidiFormatter
import androidx.core.text.TextDirectionHeuristicsCompat
import androidx.core.text.bold
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.text.inSpans
import androidx.core.view.isVisible
import com.vs.schoolmessenger.Parent.ClassTestMark.DataClass.MarkActivityData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.ExamReview.ApiResponseModel.MarkExamAnaysis
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.databinding.ItemMarkActivityBinding
import com.vs.schoolmessenger.databinding.LayoutMarksTotalBinding
import java.math.BigDecimal

/** One mark of the child, the same for the marks page and the class set analysis. */
class TestMark(
    val name: String?, val activity: String?, val session: String?, val date: String?, val syllabus: String?,
    val remarks: String?, attendance: String?, mark: String?, maxMark: String?, val minMark: String?
) {
    val isAbsent = attendance?.trim()?.uppercase() in ABSENT
    val scored = if (isAbsent) null else mark.toMark()
    val max = maxMark.toMark()
    private val min = minMark.toMark()

    val isFail = scored != null && min != null && scored < min
    val isPass = scored != null && !isFail

    @get:ColorRes
    val color = if (isFail) R.color.sc_danger else R.color.sc_success
    val share = shareOf(scored, max)
    val minShare = if (max == null || min == null) null else shareOf(min, max)

    private companion object {
        val ABSENT = setOf("A", "AB") // the API documents "A", "AB" is the sign on the page
    }
}

fun MarkActivityData.toTestMark() = TestMark(
    name = activityName, activity = null, session = session, date = examDate, syllabus = syllabus, remarks = remarks,
    attendance = attendance, mark = mark, maxMark = maxMark, minMark = minMark
)

fun MarkExamAnaysis.toTestMark() = TestMark(
    name = exam_name, activity = activity_name, session = session, date = exam_date, syllabus = syllabus,
    remarks = remarks, attendance = attendance, mark = obtained_mark, maxMark = max_mark, minMark = min_mark
)

fun String?.toMark(): BigDecimal? = this?.trim()?.toBigDecimalOrNull()

/** "100.00" is shown as "100". */
fun BigDecimal?.plain(): String = when {
    this == null -> "-"
    signum() == 0 -> "0"
    else -> stripTrailingZeros().toPlainString()
}

fun shareOf(scored: BigDecimal?, max: BigDecimal?): Float =
    if (scored == null || max == null || max.signum() <= 0) 0f else scored.toFloat() / max.toFloat()

/** Text of a session code of the API. */
fun Context.sessionName(session: String?): String? = when (session) {
    "FN" -> getString(R.string.sc_ct_forenoon)
    "AN" -> getString(R.string.sc_ct_afternoon)
    else -> session
}

/** "143 / 200" */
fun Context.scoredOf(scored: String?, max: String?): String =
    leftToRight(getString(R.string.sc_ct_of, scored.orEmpty(), max.orEmpty())).orEmpty()

/** Marks and dates read from left to right, also in Arabic. */
fun leftToRight(text: String?): String? = text?.takeUnless { it.isBlank() }?.let {
    BidiFormatter.getInstance().unicodeWrap(it, TextDirectionHeuristicsCompat.LTR)
}

/** Without a text the view takes no room. */
fun TextView.showOrHide(text: CharSequence?) {
    this.text = text
    isVisible = !text.isNullOrBlank()
}

/** The large numbers on top of a page, with their bar. */
fun LayoutMarksTotalBinding.show(scored: String?, total: String?, percentage: String?, parts: List<MarkBarView.Part>) {
    lblScored.text = scored
    lblTotal.text = total
    lblPercentage.text = percentage
    if (root.context.isLargeText) lytPercentage.gravity = Gravity.START // the numbers then go below each other
    barTotal.show(parts)
}

fun ItemMarkActivityBinding.show(number: Int, mark: TestMark) {
    val context = root.context
    tvSerialNo.text = number.toString()
    tvActivityName.text = mark.name
    tvMark.text = mark.asText(context)
    lytNameAndMark.stackOnLargeText()
    // the number stands next to the first line: the mark, or the name when they go below each other
    if (lytNameAndMark.orientation == LinearLayout.VERTICAL) lytNameAndMark.baselineAlignedChildIndex = 0
    barMark.isVisible = mark.max != null
    barMark.show(listOf(MarkBarView.Part(mark.share, mark.color)), mark.minShare)
    tvWhen.showOrHide(
        context.joinWithLine(listOf(mark.activity, context.sessionName(mark.session), leftToRight(mark.date)))
    )
    lytMinMark.isVisible = !mark.minMark.isNullOrBlank()
    tvMinMark.text = context.getString(R.string.sc_ct_min_mark, mark.minMark)
    tvSyllabus.showOrHide(mark.syllabus)
    tvRemarks.showOrHide(
        mark.remarks?.takeIf { it.isNotBlank() }?.let { context.getString(R.string.sc_ct_remarks, it) }
    )
}

/** "88 / 100", with the marks of the child larger. Also in Arabic the marks come first. */
fun Context.largeMark(scored: String?, max: String?, @ColorRes color: Int = R.color.sc_ink): CharSequence {
    val mark = buildSpannedString {
        inSpans(AbsoluteSizeSpan(resources.getDimensionPixelSize(R.dimen.twenty_sp))) {
            bold { color(ContextCompat.getColor(this@largeMark, color)) { append(scored.orEmpty()) } }
        }
        if (!max.isNullOrBlank()) append(" / ").append(max)
    }
    return BidiFormatter.getInstance().unicodeWrap(mark, TextDirectionHeuristicsCompat.LTR)
}

/** "88 / 100  P", or "AB / 100" */
private fun TestMark.asText(context: Context): CharSequence = buildSpannedString {
    val scoredText = if (isAbsent) context.getString(R.string.sc_ct_absent) else scored.plain()
    val scoredColor = if (isAbsent) R.color.sc_ink_secondary else R.color.sc_ink
    append(context.largeMark(scoredText, max?.plain(), scoredColor))
    if (isPass || isFail) {
        val sign = if (isFail) R.string.sc_ct_fail else R.string.sc_ct_pass
        append("   ")
        bold { color(ContextCompat.getColor(context, color)) { append(context.getString(sign)) } }
    }
}
