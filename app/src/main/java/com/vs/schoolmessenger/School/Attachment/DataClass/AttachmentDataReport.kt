package com.vs.schoolmessenger.School.Attachment.DataClass

import android.os.Parcelable
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.Utils.FileItem
import kotlinx.parcelize.Parcelize

@Parcelize
data class AttachmentDataReport(
    val id: String,
    val header_id: String,
    val title: String,
    val description: String,
    val school_id: String,
    val recipient_type: String,
    val target_type: String,
    val date: String,
    val time: String,
    val iframe: String,
    val file_size: String,
    val sent_by: String,
    val thumbnail: String,
    var is_unread: Boolean,
    var is_archive: Boolean,
    val can_edit: Boolean,
    val can_delete: Boolean,
    val file_path: List<AttachmentFilePath>
) : Parcelable

val AttachmentDataReport.files: List<FileItem>
    // Gson leaves a list that the API did not send as null
    get() = (file_path as List<AttachmentFilePath>?).orEmpty().map { FileItem(it.url, NoticeBoardUi.fileType(it.type)) }
