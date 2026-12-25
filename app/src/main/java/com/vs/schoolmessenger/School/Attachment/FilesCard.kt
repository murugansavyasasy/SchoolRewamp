package com.vs.schoolmessenger.School.Attachment

import android.content.Context
import android.widget.TextView
import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Attachment.DataClass.AttachmentDataReport
import com.vs.schoolmessenger.School.Attachment.DataClass.files
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.databinding.ItemFilesHistoryBinding
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.Locale

// The folded sheet of one sent file, the same in the history and on its own page.

private val API_DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH)

fun ItemFilesHistoryBinding.showText(record: AttachmentDataReport) {
    lblTitle.showOrHide(record.title)
    lblDescription.showOrHide(record.description)
    lblPostedBy.text = record.sent_by
}

private fun TextView.showOrHide(value: String?) {
    text = value?.trim()
    isVisible = !text.isNullOrBlank()
}

fun ItemFilesHistoryBinding.showFiles(record: AttachmentDataReport, size: Int, height: Int = size) {
    val files = record.files
    lytPrints.isVisible = files.isNotEmpty()
    lytPrints.showPrints(files, size, height, onOpen = {
        Constant.isVideoPostedDate = record.date // read by the file viewer
        NoticeBoardUi.openFile(root.context, files, files[it])
    })
}

/** "Today", "Yesterday" or "15 Dec 2026"; the API sends dd-MM-yyyy, with or without a time after it. */
fun AttachmentDataReport.postedDay(context: Context): String {
    val sent = (date as String?).orEmpty()
    val day = try {
        LocalDate.parse(sent.substringBefore(' '), API_DATE)
    } catch (_: DateTimeParseException) {
        return sent
    }
    return when (day) {
        LocalDate.now() -> context.getString(R.string.today)
        LocalDate.now().minusDays(1) -> context.getString(R.string.yesterday)
        else -> day.format(DateTimeFormatter.ofPattern("dd MMM yyyy", ScPickerSheet.localeOf(context)))
    }
}
