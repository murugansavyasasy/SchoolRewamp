package com.vs.schoolmessenger.Parent.Noticeboard

import android.content.Context
import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.LSRW.Utils.LsrwFileType
import com.vs.schoolmessenger.School.NoticeBoard.Model.NoticeStaffData
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.toLocalDate
import java.time.LocalDate

// Gson leaves a field that the API did not send as null, also where the model says it cannot be.

/** The day of "11-11-2026 12:25 PM". Null when the API sends no date, or one in another form. */
fun postedDay(createdOn: String?): LocalDate? =
    createdOn?.trim()?.substringBefore(' ').toLocalDate(Constant.ddMMyyyy)

val NoticeStaffData.postedTime: String
    get() = (created_on as String?)?.trim().orEmpty().substringAfter(' ', missingDelimiterValue = "")

/** "Today", "Yesterday" or "Nov 11", or the text of the API when it is not a date. */
fun NoticeStaffData.dayText(context: Context): String {
    val day = postedDay(created_on as String?) ?: return (created_on as String?).orEmpty()
    val today = LocalDate.now()
    return when (day) {
        today -> context.getString(R.string.today)
        today.minusDays(1) -> context.getString(R.string.yesterday)
        else -> day.format("MMM dd", ScPickerSheet.localeOf(context))
    }
}

/** The files that have an address, with the type the app can open. */
val NoticeStaffData.files: List<FileItem>
    get() = (file_path as List<FilePath>?).orEmpty().mapNotNull { file ->
        val url = (file.url as String?)?.takeUnless { it.isBlank() } ?: return@mapNotNull null
        FileItem(url, NoticeBoardUi.fileType(LsrwFileType.of(file.type as String?, url)))
    }

/** The colours of a file. Documents show their short [name]; a photo, video or sound shows its icon. */
class FileTag(@StringRes val name: Int?, @ColorRes val ink: Int, @ColorRes val fill: Int)

val FileType.tag: FileTag
    get() = when (this) {
        FileType.PDF -> FileTag(R.string.pdf, R.color.sc_danger, R.color.sc_pt_red_bg)
        FileType.DOC, FileType.DOCX -> FileTag(R.string.sc_nt_word, R.color.sc_pick_document, R.color.sc_pick_document_bg)
        FileType.PPT -> FileTag(R.string.ppt, R.color.sc_pick_video, R.color.sc_pick_video_bg)
        FileType.EXCEL -> FileTag(R.string.sc_nt_xls, R.color.sc_pick_camera, R.color.sc_pt_green_bg)
        FileType.TXT -> FileTag(R.string.txt, R.color.sc_ink, R.color.sc_nb_skel_back)
        FileType.VIDEO -> FileTag(null, R.color.sc_pick_gallery, R.color.sc_pick_gallery_bg)
        FileType.AUDIO -> FileTag(null, R.color.sc_pick_audio, R.color.sc_pick_audio_bg)
        FileType.IMAGE, FileType.OTHER -> FileTag(null, R.color.sc_ink_secondary, R.color.sc_nb_skel_back)
    }
