package com.vs.schoolmessenger.Parent.Communication

import android.content.Context
import com.google.gson.annotations.SerializedName
import com.vs.schoolmessenger.Repository.APIKeyNames
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.toLocalDate
import java.time.LocalDate

data class VoiceData(
    @SerializedName(APIKeyNames.type) val type: String?,
    @SerializedName(APIKeyNames.id) val id: String?,
    @SerializedName(APIKeyNames.header_id) val header_id: String?,

    @SerializedName(APIKeyNames.content) val content: String?,
    @SerializedName(APIKeyNames.title) var title: String?,
    @SerializedName(APIKeyNames.date) val date: String?,
    @SerializedName(APIKeyNames.time) var time: String?,
    @SerializedName(APIKeyNames.duration) var duration: String?,
    @SerializedName(APIKeyNames.subject) var subject: String?,
    @SerializedName(APIKeyNames.is_unread) var is_unread: Boolean? = null,
    @SerializedName(APIKeyNames.is_emergency) var is_emergency: Boolean? = null,
    @SerializedName(APIKeyNames.is_archive) var is_archive: Boolean? = null,
    @SerializedName(APIKeyNames.sent_by) var sent_by: String? = null
)

/** A voice message has the address of its file as content, a text message its text. */
val VoiceData.isVoice: Boolean
    get() = type == Constant.VOICE

/** Null when the API sends no date, or one in another form. */
val VoiceData.day: LocalDate?
    get() = date.toLocalDate(Constant.ddMMyyyy)

/** "01 Dec 2026", or the text of the API when it is not a date. */
fun VoiceData.dayText(context: Context): String =
    day?.format("dd MMM yyyy", ScPickerSheet.localeOf(context)) ?: date.orEmpty()

/** The length the API sends, which shows until the file is loaded. */
val VoiceData.seconds: Int
    get() = duration?.trim()?.toDoubleOrNull()?.toInt() ?: 0
