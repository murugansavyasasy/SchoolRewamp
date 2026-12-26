package com.vs.schoolmessenger.School.LessonPlan

import android.content.Context
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.text.BidiFormatter
import androidx.core.text.TextDirectionHeuristicsCompat
import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanSummaryModel.AllClassData
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanViewSummaryModel.LessonPlanViewSummaryDetail
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanViewSummaryModel.LessonPlanViewSummaryItem
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.databinding.LayoutLessonPlanProgressBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale
import kotlin.math.roundToInt

/** [id] is lesson_plan_status of the API. */
enum class LessonPlanStatus(
    val id: Int, @StringRes val label: Int, @DrawableRes val icon: Int, @ColorRes val color: Int
) {
    YET_TO_START(1, R.string.yet_to_start, R.drawable.ic_sc_tp_hourglass, R.color.sc_ob_amber),
    IN_PROGRESS(2, R.string.in_progress_text, R.drawable.ic_sc_arrow_clockwise_bold, R.color.sc_primary_strong),
    COMPLETED(3, R.string.completed, R.drawable.ic_sc_check_bold, R.color.sc_success)
}

val LessonPlanViewSummaryItem.status: LessonPlanStatus?
    get() = LessonPlanStatus.entries.find { it.id == lesson_plan_status }

/** The API sends "--" for a field that is not filled in. */
fun filledIn(value: String?): String? = value?.trim()?.takeIf { it.isNotEmpty() && it != "--" }

/** What the lesson plan is about: its topic, else its activity, else the first field that is filled in. */
val LessonPlanViewSummaryItem.headline: LessonPlanViewSummaryDetail?
    get() {
        val filled = details.orEmpty().filter { filledIn(it.value) != null }
        return listOf(Constant.Topic, Constant.Activity)
            .firstNotNullOfOrNull { name -> filled.find { it.name?.trim().equals(name, ignoreCase = true) } }
            ?: filled.firstOrNull()
    }

private val API_DATE = DateTimeFormatter.ofPattern("dd-MM-uuuu", Locale.ENGLISH)

fun apiDate(value: String?): LocalDate? = try {
    value?.let { LocalDate.parse(it.trim(), API_DATE) }
} catch (_: DateTimeParseException) {
    null
}

fun LocalDate.asApiDate(): String = format(API_DATE)

/** A date of the API in words ("02 Jun 2025"), any other value as it is sent, empty if not filled in. */
fun valueInWords(context: Context, value: String?): String =
    apiDate(value)?.format(DateTimeFormatter.ofPattern("dd MMM yyyy", ScPickerSheet.localeOf(context)))
        ?: filledIn(value).orEmpty()

/** [itemsCompleted] is "1 / 4". A subject without lesson plans has no track. */
fun LayoutLessonPlanProgressBinding.showProgress(completed: Int, total: Int, itemsCompleted: String, percent: Int) {
    val context = root.context
    val hasPlans = total > 0
    viewTrack.isVisible = hasPlans
    viewTrack.show(completed, total)
    // Keeps "1 / 4" in this order in Arabic too
    val count = BidiFormatter.getInstance().unicodeWrap(itemsCompleted, TextDirectionHeuristicsCompat.LTR)
    lblCompleted.text = if (hasPlans) context.getString(R.string.Items_Completed) + " " + count
    else context.getString(R.string.no_lesson_plans_found)
    lblPercent.isVisible = hasPlans
    lblPercent.text = context.getString(R.string.one_view_percent, percent.toString())
}

/** As the API counts it. */
fun LayoutLessonPlanProgressBinding.showProgress(subject: AllClassData) = showProgress(
    completed = subject.completed_items?.toIntOrNull() ?: 0,
    total = subject.total_items?.toIntOrNull() ?: 0,
    itemsCompleted = subject.items_completed.orEmpty(),
    percent = subject.percentage_value.roundToInt()
)
