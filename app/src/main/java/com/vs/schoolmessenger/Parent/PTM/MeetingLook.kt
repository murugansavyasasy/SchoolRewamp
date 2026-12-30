package com.vs.schoolmessenger.Parent.PTM

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.text.style.AbsoluteSizeSpan
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import androidx.core.text.BidiFormatter
import androidx.core.text.TextDirectionHeuristicsCompat
import androidx.core.text.bold
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.text.inSpans
import androidx.core.view.isVisible
import com.vs.schoolmessenger.Parent.PTM.DataClass.SubjectData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.Utils.showAsScSheet
import com.vs.schoolmessenger.databinding.ItemSubjectChoiceBinding
import com.vs.schoolmessenger.databinding.SheetSubjectsBinding

/** How the parent meets the teacher. */
enum class MeetingMode(@DrawableRes val icon: Int) {
    IN_PERSON(R.drawable.ic_sc_pt_users),
    PHONE_CALL(R.drawable.ic_sc_phone),
    VIRTUAL(R.drawable.ic_sc_video_camera_duo);

    companion object {
        fun of(mode: String?): MeetingMode = when (mode?.trim()?.lowercase()) {
            "in person", "in-person", "person" -> IN_PERSON
            "virtual", "online", "video call", "zoom" -> VIRTUAL
            else -> PHONE_CALL
        }
    }
}

fun TextView.showMode(mode: String?) {
    text = mode
    showStartIcon(MeetingMode.of(mode).icon, R.color.sc_ink_secondary)
}

/** "with SUJI | ENGLISH", the subjects darker. */
fun Context.staffAndSubjects(staff: String?, subjects: List<String>?): CharSequence = joinWithLine(
    listOf(
        staff?.takeIf { it.isNotBlank() }?.let { getString(R.string.sc_ptm_with, it) },
        subjects?.filter { it.isNotBlank() }?.takeIf { it.isNotEmpty() }?.let { inInk(it.joinToString(", ")) }
    ).map { BidiFormatter.getInstance().unicodeWrap(it) } // in Arabic the teacher stays before the subjects
)

/** A text that stands out from the paler words around it. */
fun Context.inInk(text: String): CharSequence = buildSpannedString {
    bold { color(ContextCompat.getColor(this@inInk, R.color.sc_ink)) { append(text) } }
}

/** "10:00 AM" with a small AM. Also in Arabic the hour comes first. */
fun Context.largeTime(time: String): CharSequence {
    val hour = time.trim().substringBeforeLast(' ')
    val half = time.trim().removePrefix(hour)
    val text = buildSpannedString {
        append(hour)
        inSpans(AbsoluteSizeSpan(resources.getDimensionPixelSize(R.dimen.thirteen_sp))) {
            color(ContextCompat.getColor(this@largeTime, R.color.sc_ink_secondary)) { append(half) }
        }
    }
    return BidiFormatter.getInstance().unicodeWrap(text, TextDirectionHeuristicsCompat.LTR)
}

/** The subjects of the child to pick one from. */
fun Activity.pickSubject(subjects: List<SubjectData>, chosen: SubjectData, onPick: (SubjectData) -> Unit) {
    val dialog = Dialog(this, R.style.ScPickerSheet)
    val sheet = SheetSubjectsBinding.inflate(layoutInflater)
    sheet.imgSheetClose.setOnClickListener { dialog.dismiss() }
    subjects.forEach { subject ->
        val row = ItemSubjectChoiceBinding.inflate(layoutInflater, sheet.lytSubjects, true)
        row.tvSubject.text = subject.name
        row.imgChosen.isVisible = subject == chosen
        row.root.isSelected = subject == chosen
        row.root.setOnClickListener {
            dialog.dismiss()
            onPick(subject)
        }
    }
    dialog.showAsScSheet(this, sheet.root)
}
