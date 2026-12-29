package com.vs.schoolmessenger.Parent.LSRW

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.text.Spanned
import android.text.style.ClickableSpan
import android.view.MotionEvent
import android.widget.TextView
import androidx.annotation.StringRes
import com.vs.schoolmessenger.Parent.LSRW.Model.FilePath
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.LSRW.Utils.LsrwFileType
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.toLocalDate
import java.time.LocalDate

/** The four skills of LSRW. [apiName] is the activity_type of the API. */
enum class Skill(private val apiName: String, val letter: String, @StringRes val label: Int) {
    LISTENING(Constant.Listening, "L", R.string.listening),
    SPEAKING(Constant.Speaking, "S", R.string.speaking),
    READING(Constant.Reading, "R", R.string.reading),
    WRITING(Constant.Writing, "W", R.string.writing);

    companion object {
        fun of(activityType: String?): Skill? = entries.find { it.apiName.equals(activityType?.trim(), ignoreCase = true) }
    }
}

/** The files of the API that have an address, with the type the app can open. */
fun List<FilePath>?.toFileItems(): List<FileItem> = orEmpty().mapNotNull { file ->
    val url = file.url?.takeUnless { it.isBlank() } ?: return@mapNotNull null
    FileItem(url, NoticeBoardUi.fileType(LsrwFileType.of(file.type, url)))
}

/** Opens one of the [files] in the viewer; [postedOn] is the date the viewer writes over it. */
fun Activity.openSkillFile(files: List<FileItem>, index: Int, postedOn: String?) {
    Constant.isVideoPostedDate = postedOn.orEmpty()
    NoticeBoardUi.openFile(this, files, files[index])
}

/** "13-08-2026" as Today, Yesterday or "13 Aug 2026". A text in another form stays as it is. */
fun Context.skillDay(createdOn: String?): String? {
    val day = createdOn?.trim()?.substringBefore(' ').toLocalDate(Constant.ddMMyyyy) ?: return createdOn
    val today = LocalDate.now()
    return when (day) {
        today -> getString(R.string.today)
        today.minusDays(1) -> getString(R.string.yesterday)
        else -> day.format("dd MMM yyyy", ScPickerSheet.localeOf(this))
    }
}

/** A tapped link opens; a tap next to it goes to the row behind the text, which a movement method would swallow. */
@SuppressLint("ClickableViewAccessibility") // only links are handled here, and TalkBack offers those itself
fun TextView.openLinksOnly() {
    movementMethod = null
    isClickable = false
    isLongClickable = false
    setOnTouchListener { _, event ->
        val link = linkAt(event)
        if (event.action == MotionEvent.ACTION_UP) link?.onClick(this)
        link != null
    }
}

private fun TextView.linkAt(event: MotionEvent): ClickableSpan? {
    val spanned = text as? Spanned ?: return null
    val x = event.x - totalPaddingLeft + scrollX
    val line = layout?.getLineForVertical(event.y.toInt() - totalPaddingTop + scrollY) ?: return null
    if (x < layout.getLineLeft(line) || x > layout.getLineRight(line)) return null
    val offset = layout.getOffsetForHorizontal(line, x)
    return spanned.getSpans(offset, offset, ClickableSpan::class.java).firstOrNull()
}
