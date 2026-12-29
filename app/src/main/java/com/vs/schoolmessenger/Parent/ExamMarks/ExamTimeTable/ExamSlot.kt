package com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTable

import android.content.Context
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ClassTestMark.plain
import com.vs.schoolmessenger.Parent.ClassTestMark.sessionName
import com.vs.schoolmessenger.Parent.ClassTestMark.toMark
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTableRewampModel.ExamScheduleDetails
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTableRewampModel.ExamTimetableActivity
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTableRewampModel.ExamTimetableRubric
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTableRewampModel.ExamTimetableSubject
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.toLocalDate

/** One thing to sit for: an activity of a subject, or a rubric of that activity. */
class ExamSlot(
    val name: String?, val subject: String?, val maxMark: String?, val passMark: String?,
    private val schedule: ExamScheduleDetails?
) {
    private val date = schedule?.date.toLocalDate("yyyy-MM-dd")

    /** "04", or the text of the API when it is not a date. */
    fun day(context: Context): String = date?.format("dd", ScPickerSheet.localeOf(context)) ?: schedule?.date.orDash()

    fun monthAndYear(context: Context): String? = date?.format("MMM yyyy", ScPickerSheet.localeOf(context))

    fun weekday(context: Context): String? = date?.format("EEEE", ScPickerSheet.localeOf(context))

    fun session(context: Context): String = context.sessionName(schedule?.session).orDash()

    val time: String?
        get() = leftToRight(
            listOf(schedule?.startTime, schedule?.endTime).filterNot { it.isNullOrBlank() }.joinToString(" - ")
        )

    /** Name and value of every fact, in the order of the sheet. */
    fun facts(context: Context): List<Pair<String, String>> = listOf(
        R.string.time to time,
        R.string.session to session(context),
        R.string.Venue to schedule?.venue,
        R.string.syllabus to schedule?.syllabus,
        R.string.total_marks to maxMark.asMark(),
        R.string.pass_marks to passMark.asMark()
    ).map { (label, value) -> Pair(context.getString(label), value.orDash()) }
}

fun ExamTimetableActivity.toSlot(subject: String?) = ExamSlot(activityName, subject, max_mark, pass_mark, schedulingDetails)

fun ExamTimetableRubric.toSlot(subject: String?) = ExamSlot(rubricName, subject, max_mark, pass_mark, schedulingDetails)

/** "100.00" is shown as "100"; a text that is not a number stays as it is. */
fun String?.asMark(): String? = toMark()?.plain() ?: this

fun String?.orDash(): String = takeUnless { it.isNullOrBlank() } ?: "-"

/**
 * The names of the activities when they can be the columns of one table: no more than [most], none with rubrics
 * and none twice in a subject. Otherwise empty, and each subject lists its own activities.
 */
fun List<ExamTimetableSubject>.tableColumns(most: Int): List<String> {
    val activities = map { it.activities.orEmpty() }
    val fits = activities.all { ofSubject ->
        ofSubject.all { it.rubrics.isNullOrEmpty() && !it.activityName.isNullOrBlank() } &&
            ofSubject.distinctBy { it.activityName }.size == ofSubject.size
    }
    return activities.flatten().mapNotNull { it.activityName }.distinct()
        .takeIf { fits && it.size <= most }.orEmpty()
}
