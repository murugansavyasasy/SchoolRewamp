package com.vs.schoolmessenger.School.Attachment

import android.content.Context
import android.widget.TextView
import androidx.core.view.isVisible
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTable.orDash
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Attachment.DataClass.AttachmentDataReport
import com.vs.schoolmessenger.School.Attachment.DataClass.files
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.toLocalDate
import com.vs.schoolmessenger.databinding.ItemFilesHistoryBinding
import java.time.LocalDate

// The folded sheet of one sent file, the same in the history and on its own page.

fun ItemFilesHistoryBinding.showText(record: AttachmentDataReport) {
    lblTitle.showOrHide(record.title)
    lblDescription.showOrHide(record.description)
    lblPostedBy.text = record.sent_by.orDash()
}

private fun TextView.showOrHide(value: String?) {
    text = value?.trim()
    isVisible = !text.isNullOrBlank()
}

fun ItemFilesHistoryBinding.showFiles(record: AttachmentDataReport, size: Int, onOpen: () -> Unit) {
    val files = record.files
    lytPrints.isVisible = files.isNotEmpty()
    lytPrints.showPrints(files, size, onOpen = {
        onOpen()
        record.openFile(root.context, it)
    })
}

fun AttachmentDataReport.openFile(context: Context, index: Int) {
    Constant.isVideoPostedDate = date // read by the file viewer
    NoticeBoardUi.openFile(context, files, files[index])
}

/** The day it was sent; the API sends dd-MM-yyyy, with or without a time after it. */
val AttachmentDataReport.day: LocalDate?
    get() = (date as String?).orEmpty().substringBefore(' ').toLocalDate(Constant.ddMMyyyy)

/** "Today", "Yesterday" or "15 Dec 2026" */
fun AttachmentDataReport.postedDay(context: Context): String {
    val day = day ?: return (date as String?).orEmpty()
    return when (day) {
        LocalDate.now() -> context.getString(R.string.today)
        LocalDate.now().minusDays(1) -> context.getString(R.string.yesterday)
        else -> day.format("dd MMM yyyy", ScPickerSheet.localeOf(context))
    }
}
