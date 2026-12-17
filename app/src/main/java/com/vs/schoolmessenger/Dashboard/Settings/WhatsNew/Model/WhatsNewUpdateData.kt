package com.vs.schoolmessenger.Dashboard.Settings.WhatsNew.Model

import com.vs.schoolmessenger.Parent.Attachment.Model.AttachmentFile

data class WhatsNewUpdateData(
    val id: Int,
    val name: String,
    val description: String,
    val app_redirect_link: String,
    val video_link: String,
    val downloadable_image: String,
    // files of the update ({url, type}), shown with AttachmentMediaAdapter like Message From Management
    val file_path: List<AttachmentFile>?
)
