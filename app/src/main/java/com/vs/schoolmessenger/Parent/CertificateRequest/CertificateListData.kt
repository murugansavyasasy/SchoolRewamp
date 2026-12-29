package com.vs.schoolmessenger.Parent.CertificateRequest

import android.content.Context
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.toLocalDate
import java.time.LocalDate

/** One request of the API; dates come as dd-MM-yyyy, [url] and [issued_on] are empty until it is issued. */
data class CertificateListData(
    val url: String?,
    val type: String?,
    val reason: String?,
    val urgency_level: String?,
    val requested_on: String?,
    val status: String?,
    val issued_on: String?,
    val message: String?
) {
    val requestedDay: LocalDate? get() = requested_on.toLocalDate(Constant.ddMMyyyy)
    val isIssued: Boolean get() = !url.isNullOrBlank() && !issued_on.isNullOrBlank()
}

/** "Today", or this date of the API in [pattern]; a text that is no date stays as it was sent. */
fun String?.asDay(context: Context, pattern: String): String {
    val day = toLocalDate(Constant.ddMMyyyy) ?: return orEmpty()
    return if (day == LocalDate.now()) context.getString(R.string.today)
    else day.format(pattern, ScPickerSheet.localeOf(context))
}
