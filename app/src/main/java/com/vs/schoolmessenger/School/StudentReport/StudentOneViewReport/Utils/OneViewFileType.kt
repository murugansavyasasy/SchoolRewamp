package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils

import com.vs.schoolmessenger.CommonScreens.FileType
import com.vs.schoolmessenger.Utils.Constant

/**
 * File type handed to the common FilesViewActivity for Certificates (certificate_format_type)
 * and Receipts (invoice_document_type). The viewer matches the app's names exactly
 * ("PDF", "IMAGE", ...), so the API value is tidied up first:
 *  - not sent / blank          → PDF (default for both screens)
 *  - "pdf", "application/pdf"  → PDF
 *  - "image", "jpg", "png", "image/jpeg" ... → IMAGE
 *  - any other FileType name ("DOC", "video" ...) → that name in capitals
 *  - anything unknown          → PDF
 */
object OneViewFileType {

    private val IMAGE_TYPES = setOf("JPG", "JPEG", "PNG", "WEBP", "GIF", "BMP", "HEIC")

    fun resolve(raw: String?): String {
        val value = raw?.trim()?.uppercase().orEmpty()
        if (value.isEmpty()) return Constant.PDF
        val subtype = value.substringAfterLast('/')          // "IMAGE/JPEG" → "JPEG"
        return when {
            value.contains("PDF") -> Constant.PDF
            value.startsWith("IMAGE") || subtype in IMAGE_TYPES -> Constant.IMAGE
            FileType.entries.any { it.name == value } -> value
            else -> Constant.PDF
        }
    }
}
