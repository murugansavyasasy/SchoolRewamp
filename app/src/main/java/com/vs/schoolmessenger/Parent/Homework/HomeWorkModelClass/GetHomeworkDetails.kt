package com.vs.schoolmessenger.Parent.Homework.HomeWorkModelClass

import android.os.Parcelable
import com.vs.schoolmessenger.School.InteractionWithStudent.fileOf
import com.vs.schoolmessenger.Utils.FileItem
import kotlinx.parcelize.Parcelize

@Parcelize
data class GetHomeworkDetails(
    val title: String,
    val id: String,
    val iframe: String,
    val file_size: String,
    val created_on: String,
    val date: String,
    val thumbnail: String,
    val detail_id: String,
    val sent_by: String,
    var is_unread: Boolean,
    var is_completed: Boolean,
    val description: String,
    val subject_name: String,
    val file_path: List<GetFilePathDetails>
) : Parcelable

val GetHomeworkDetails.files: List<FileItem>
    // Gson leaves a list that the API did not send as null
    get() = (file_path as List<GetFilePathDetails>?).orEmpty().mapNotNull { fileOf(it.url, it.type) }
