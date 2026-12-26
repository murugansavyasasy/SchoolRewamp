package com.vs.schoolmessenger.School.Event

import android.content.Context
import android.widget.ImageView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.bumptech.glide.Glide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Event.Model.EventCategory
import com.vs.schoolmessenger.School.Event.Model.SchoolEventItem
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.Utils.ScPickerSheet
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

/** The icons of the design by the category id of the API, for a category that has no picture of its own. */
private val CATEGORY_ICONS = mapOf(
    1 to R.drawable.ic_sc_event_sports,
    2 to R.drawable.ic_sc_event_celebration,
    3 to R.drawable.ic_sc_event_flag,
    4 to R.drawable.ic_sc_event_pennant,
    5 to R.drawable.ic_sc_event_people,
    6 to R.drawable.ic_sc_event_arts,
    7 to R.drawable.ic_sc_event_awareness,
    8 to R.drawable.ic_sc_event_charity
)

/** The picture the API sends for the category, else its icon. A new category gets the calendar. */
fun ImageView.showCategory(category: EventCategory?) {
    val icon = CATEGORY_ICONS[category?.id] ?: R.drawable.ic_sc_event_other
    val picture = category?.url
    if (picture.isNullOrBlank()) {
        Glide.with(this).clear(this)
        setImageResource(icon)
    } else {
        Glide.with(this).load(picture).placeholder(icon).error(icon).into(this)
    }
}

/** An event only has the name of its category. */
fun List<EventCategory>.named(name: String?): EventCategory? =
    if (name.isNullOrBlank()) null else find { it.name.trim().equals(name.trim(), ignoreCase = true) }

class EventFileLook(@DrawableRes val icon: Int, @StringRes val label: Int, @ColorRes val tint: Int)

val FileType.eventLook: EventFileLook
    get() = when (this) {
        FileType.DOC, FileType.DOCX ->
            EventFileLook(R.drawable.ic_sc_file_word, R.string.sc_ev_word, R.color.sc_pick_document)
        FileType.AUDIO -> EventFileLook(R.drawable.ic_sc_file_music, R.string.audio_file, R.color.sc_ink)
        FileType.IMAGE -> EventFileLook(R.drawable.ic_sc_file_picture, R.string.sc_ev_picture, R.color.sc_ink_secondary)
        FileType.PDF -> EventFileLook(R.drawable.ic_sc_file_pdf, R.string.pdf, R.color.sc_danger)
        FileType.EXCEL -> EventFileLook(R.drawable.ic_sc_file_excel, R.string.sc_ev_excel, R.color.sc_pick_camera)
        FileType.PPT -> EventFileLook(R.drawable.ic_sc_file_powerpoint, R.string.sc_ev_powerpoint, R.color.sc_pick_video)
        FileType.VIDEO -> EventFileLook(R.drawable.ic_sc_file_video, R.string.video, R.color.sc_pick_gallery)
        FileType.TXT -> EventFileLook(R.drawable.ic_sc_file_text, R.string.sc_ev_text_file, R.color.sc_ink_secondary)
        FileType.OTHER -> EventFileLook(R.drawable.ic_sc_file_text, R.string.sc_ev_file, R.color.sc_ink_secondary)
    }

val SchoolEventItem.files: List<FileItem>
    get() = file_path.orEmpty().map { FileItem(path = it.url, type = NoticeBoardUi.fileType(it.type)) }

private val API_DATE = DateTimeFormatter.ofPattern("dd-MM-uuuu", Locale.ENGLISH)

/** Null when the API sends no date, or one in another form. */
val SchoolEventItem.day: LocalDate?
    get() = try {
        date?.let { LocalDate.parse(it.trim(), API_DATE) }
    } catch (_: DateTimeParseException) {
        null
    }

fun LocalDate.inWords(context: Context, pattern: String): String =
    format(DateTimeFormatter.ofPattern(pattern, ScPickerSheet.localeOf(context)))

/** Below 0 for a day that is over. */
fun LocalDate.daysFromToday(): Int = ChronoUnit.DAYS.between(LocalDate.now(), this).toInt()

/** "in | 10 | days" or "32 | days ago". The word order differs in each language, so [top] can be empty. */
class EventCountdown(val top: String, val number: String, val bottom: String) {
    override fun toString() = listOf(top, number, bottom).filter(String::isNotBlank).joinToString(" ")
}

fun LocalDate.countdown(context: Context): EventCountdown {
    val days = daysFromToday()
    if (days == 0) return EventCountdown("", "", context.getString(R.string.today))
    val top = if (days > 0) R.string.sc_ev_in_top else R.string.sc_ev_ago_top
    val bottom = if (days > 0) R.plurals.sc_ev_in_days else R.plurals.sc_ev_days_ago
    return EventCountdown(
        context.getString(top), abs(days).toString(), context.resources.getQuantityString(bottom, abs(days))
    )
}
