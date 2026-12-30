package com.vs.schoolmessenger.Utils

import android.content.Context
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.text.inSpans
import com.vs.schoolmessenger.Dashboard.School.FontSpan
import com.vs.schoolmessenger.R

/** "Posted By-PRIYA N" with the [separator] "-", and the name darker and heavier. */
fun Context.postedBy(name: String, separator: String): CharSequence {
    val ink = ContextCompat.getColor(this, R.color.sc_ink)
    val font = ResourcesCompat.getFont(this, R.font.app_font_semibold)
    return buildSpannedString {
        append(getString(R.string.posted_by)).append(separator)
        color(ink) { if (font == null) append(name) else inSpans(FontSpan(font)) { append(name) } }
    }
}
