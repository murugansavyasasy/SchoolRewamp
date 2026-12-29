package com.vs.schoolmessenger.School.InteractionWithStudent

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DimenRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.google.android.flexbox.FlexboxLayout
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Assignment.Utils.TpPalette
import com.vs.schoolmessenger.School.Attachment.showPrints
import com.vs.schoolmessenger.School.InteractionWithStudent.Model.QuestionData
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/** A bubble points with its small corner to the one who wrote it. */
enum class ThreadBubble(@ColorRes val fill: Int, val pointsToStart: Boolean, val isDashed: Boolean = false) {
    QUESTION(R.color.communication_player_bg, pointsToStart = true),
    PUBLIC(R.color.sc_primary_soft_pressed, pointsToStart = false),
    PRIVATE(R.color.white, pointsToStart = false, isDashed = true)
}

fun View.showAsBubble(
    bubble: ThreadBubble, @DimenRes corner: Int = R.dimen.eighteen, @DimenRes point: Int = R.dimen.six
) {
    val round = resources.getDimension(corner)
    val small = resources.getDimension(point)
    val isRtl = resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
    val pointsLeft = bubble.pointsToStart != isRtl
    val left = if (pointsLeft) small else round
    val right = if (pointsLeft) round else small
    background = GradientDrawable().apply {
        cornerRadii = floatArrayOf(left, left, right, right, round, round, round, round)
        setColor(ContextCompat.getColor(context, bubble.fill))
        if (bubble.isDashed) {
            val dash = resources.getDimension(R.dimen.four)
            val line = resources.getDimensionPixelSize(R.dimen.one_point_five)
            setStroke(line, ContextCompat.getColor(context, R.color.sc_ob_light_blue), dash, dash)
        }
    }
}

/** The same [id] always gets the same colours. */
fun TextView.showInitials(name: String?, id: String?) =
    showInitials(name, TpPalette.avatarAt(context, id.hashCode()))

/** [colours]: of the letters and of the circle behind them. */
fun TextView.showInitials(name: String?, colours: Pair<Int, Int>) {
    val (textColor, circleColor) = colours
    text = Constant.getNameInitials(name.orEmpty())
    setTextColor(textColor)
    backgroundTintList = ColorStateList.valueOf(circleColor)
}

/** A date of the interaction APIs, for example "10-07-2026 06:29 PM". */
fun interactionTime(value: String?): Date? = try {
    value?.let { SimpleDateFormat(Constant.dd_MM_yyyy_hh_mm_a, Locale.ENGLISH).parse(it) }
} catch (_: ParseException) {
    null
}

/** "17 hr ago", the date when it is a week or more ago. A value that is not a date stays as it is sent. */
fun timeAgo(context: Context, value: String?): String {
    val time = interactionTime(value) ?: return value.orEmpty()
    val passed = System.currentTimeMillis() - time.time
    val minutes = TimeUnit.MILLISECONDS.toMinutes(passed).toInt()
    val hours = TimeUnit.MILLISECONDS.toHours(passed).toInt()
    val days = TimeUnit.MILLISECONDS.toDays(passed).toInt()
    return when {
        minutes < 1 -> context.getString(R.string.just_now)
        hours < 1 -> context.getString(R.string.sc_iw_min_ago, minutes)
        days < 1 -> context.getString(R.string.sc_iw_hr_ago, hours)
        days < DAYS_IN_WEEK -> context.resources.getQuantityString(R.plurals.sc_iw_days_ago, days, days)
        else -> SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).format(time)
    }
}

private const val DAYS_IN_WEEK = 7

/** "LKG (flower)" */
fun className(name: String?, section: String?): String =
    if (section.isNullOrBlank()) name.orEmpty() else "${name.orEmpty()} ($section)"

/** The API sends "Not answered yet" as the answer of an open question. */
val String?.isAnswer: Boolean
    get() = !isNullOrBlank() && this != Constant.Not_answered_yet

val QuestionData.isAnswered: Boolean
    get() = answer.isAnswer

val QuestionData.questionFiles: List<FileItem>
    get() = ques_file_path.orEmpty().mapNotNull { fileOf(it.url, it.type) }

/** The files of an answer have no fixed form in the API model, so only a url with a type is used. */
val QuestionData.answerFiles: List<FileItem>
    get() = ans_file_path.orEmpty().mapNotNull { file ->
        (file as? Map<*, *>)?.let { fileOf(it["url"] as? String, it["type"] as? String) }
    }

fun fileOf(url: String?, type: String?): FileItem? =
    url?.takeIf { it.isNotBlank() }?.let { FileItem(it, NoticeBoardUi.fileType(type)) }

fun FlexboxLayout.showFiles(files: List<FileItem>) {
    isVisible = files.isNotEmpty()
    showPrints(
        files, resources.getDimensionPixelSize(R.dimen.ninety_six),
        onOpen = { NoticeBoardUi.openFile(context, files, files[it]) }
    )
}

fun TextView.showText(value: String?) {
    text = value?.trim()
    isVisible = !value.isNullOrBlank()
}

/** Who can read a reply. [type] of the API: 1 is public, 2 is private. */
fun TextView.showReplyType(type: String?) {
    val isPrivate = type == Constant.two
    isVisible = isPrivate || type == Constant.one
    setText(if (isPrivate) R.string.private_reply else R.string.public_reply)
    showStartIcon(
        if (isPrivate) R.drawable.ic_sc_lock_simple_bold else R.drawable.ic_sc_globe_hemisphere_bold,
        size = R.dimen.fourteen
    )
}
