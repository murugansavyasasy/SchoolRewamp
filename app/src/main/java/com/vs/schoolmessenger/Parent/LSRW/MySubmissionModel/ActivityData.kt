package com.vs.schoolmessenger.Parent.LSRW.MySubmissionModel

import com.vs.schoolmessenger.Parent.LSRW.Model.FilePath

/** What the child sent for a skill. Gson leaves what the API does not send as null. */
data class ActivityData(
    val id: String?,
    val header_id: String?,
    val description: String?,
    val submitted_date: String?,
    val remark: String?,
    val iframe: String?,
    val file_size: String?,
    val thumbnail: String?,
    val file_path: List<FilePath>?
)
