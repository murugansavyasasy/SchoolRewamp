package com.vs.schoolmessenger.School.LSRW.Utils

import com.vs.schoolmessenger.Utils.Constant

/**
 * File type the app's viewer understands, from the API's type and the file's own extension: the API sends
 * voice files as "WAV" on some tasks and PDFs as "IMAGE" on older ones. Anything else stays as sent.
 */
object LsrwFileType {

    private val AUDIO_EXT = setOf("WAV", "MP3", "M4A", "AAC", "OGG", "AMR")

    fun extension(url: String): String =
        url.substringBefore("?").substringAfterLast("/").substringAfterLast(".", "").uppercase()

    fun of(type: String?, url: String): String {
        val ext = extension(url)
        val sent = type.orEmpty().trim().uppercase()
        return when {
            ext in AUDIO_EXT || sent in AUDIO_EXT -> Constant.AUDIO
            sent == Constant.IMAGE && ext == Constant.PDF -> Constant.PDF
            else -> sent
        }
    }
}
