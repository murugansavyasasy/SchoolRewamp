package com.vs.schoolmessenger.School.LSRW.Utils

import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import androidx.core.graphics.ColorUtils
import androidx.core.text.BidiFormatter
import android.content.Context
import android.content.res.ColorStateList
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.LSRW.LsrwTaskDetail
import com.vs.schoolmessenger.School.LSRW.Model.LsrwTask
import com.vs.schoolmessenger.Utils.Constant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Look of one LSRW skill (activity_type from the API): text/icon colour, chip background, icon. */
data class LsrwSkillStyle(@ColorRes val fg: Int, @ColorRes val bg: Int, @DrawableRes val icon: Int?)

/**
 * Binds the shared LSRW task row (layout lsrw_task_row) from an LsrwTask of skills-report
 * (active / completed lists). Everything shown comes from the API item; nothing is invented:
 * a value that can't be read is hidden instead.
 */
object LsrwTaskRow {

    /** Most progress segments drawn; larger classes fill proportionally (the text keeps the exact count). */
    private const val MAX_SEGMENTS = 7

    fun skillStyle(activityType: String?): LsrwSkillStyle = when (activityType) {
        Constant.Listening -> LsrwSkillStyle(R.color.sc_lw_listening, R.color.sc_lw_listening_bg, R.drawable.ic_sc_lw_listening)
        Constant.Speaking -> LsrwSkillStyle(R.color.sc_lw_speaking, R.color.sc_lw_speaking_bg, R.drawable.ic_sc_lw_speaking)
        Constant.Reading -> LsrwSkillStyle(R.color.sc_lw_reading, R.color.sc_lw_reading_bg, R.drawable.ic_sc_lw_reading)
        Constant.Writing -> LsrwSkillStyle(R.color.sc_lw_writing, R.color.sc_lw_writing_bg, R.drawable.ic_sc_lw_writing)
        else -> LsrwSkillStyle(R.color.sc_primary_strong, R.color.sc_lw_brand_bg, null)
    }

    /** The raised letter key (same idea as the New task skill tiles): skill colour on a darker 4dp edge. */
    fun skillKey(context: Context, color: Int): Drawable {
        val res = context.resources
        fun face(fill: Int) = GradientDrawable().apply {
            cornerRadius = res.getDimension(R.dimen.fifteen)
            setColor(fill)
        }
        val edge = ColorUtils.blendARGB(color, Color.BLACK, 0.28f)
        return LayerDrawable(arrayOf(face(edge), face(color))).apply {
            val lift = res.getDimensionPixelSize(R.dimen.four)
            setLayerInset(0, 0, lift, 0, 0)
            setLayerInset(1, 0, 0, 0, lift)
        }
    }

    /** "Submitted 13 Nov 2026 10.31 AM"; the date is kept in one piece inside Arabic text. */
    fun submittedOn(context: Context, submittedDate: String): String = context.getString(
        R.string.sc_tp_submitted_on,
        BidiFormatter.getInstance().unicodeWrap(Constant.convertDateAndTimeFormat(submittedDate))
    )

    /** created_on is "dd-MM-yyyy hh:mm a" (e.g. "13-11-2026 10:31 AM"); only the date part is needed. */
    fun parseDate(value: String?): LocalDate? {
        val datePart = value?.trim()?.split(" ")?.firstOrNull().orEmpty()
        return try {
            LocalDate.parse(datePart, DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH))
        } catch (e: Exception) {
            null
        }
    }

    /** "done/total" values of the API (submitted_average "1/7", Avg. Performance "3/77"). */
    fun parseRatio(value: String?): Pair<Int, Int>? {
        val parts = value?.split("/") ?: return null
        if (parts.size != 2) return null
        val done = parts[0].trim().toIntOrNull() ?: return null
        val total = parts[1].trim().toIntOrNull() ?: return null
        return if (done in 0..total) done to total else null
    }

    fun bind(
        row: View,
        item: LsrwTask,
        onClick: (LsrwTask) -> Unit,
        onLongClick: ((LsrwTask, View) -> Unit)?
    ) {
        val context = row.context
        val style = skillStyle(item.activity_type)

        // Lead: date box from created_on, else the skill icon box
        val date = parseDate(item.created_on)
        val dateBox = row.findViewById<View>(R.id.lnrDateBox)
        val skillBox = row.findViewById<View>(R.id.frmSkillBox)
        if (date != null) {
            dateBox.visibility = View.VISIBLE
            skillBox.visibility = View.GONE
            row.findViewById<TextView>(R.id.lblDay).text = date.dayOfMonth.toString()
            row.findViewById<TextView>(R.id.lblMonth).text =
                date.format(DateTimeFormatter.ofPattern("MMM", Locale.getDefault()))
            row.findViewById<TextView>(R.id.lblYear).text = date.year.toString()
        } else {
            dateBox.visibility = View.GONE
            skillBox.visibility = if (style.icon != null) View.VISIBLE else View.INVISIBLE
            skillBox.backgroundTintList = ContextCompat.getColorStateList(context, style.bg)
            style.icon?.let { row.findViewById<ImageView>(R.id.imgSkillBox).setImageResource(it) }
        }

        row.findViewById<TextView>(R.id.lblSubject).text = item.subject

        // Skill chip
        val chip = row.findViewById<View>(R.id.lnrSkillChip)
        chip.visibility = if (item.activity_type.isNullOrBlank()) View.GONE else View.VISIBLE
        chip.backgroundTintList = ContextCompat.getColorStateList(context, style.bg)
        val chipIcon = row.findViewById<ImageView>(R.id.imgSkillChip)
        chipIcon.visibility = if (style.icon != null) View.VISIBLE else View.GONE
        style.icon?.let { chipIcon.setImageResource(it) }
        row.findViewById<TextView>(R.id.lblSkillChip).apply {
            text = item.activity_type
            setTextColor(ContextCompat.getColor(context, style.fg))
        }

        row.findViewById<TextView>(R.id.lblTaskTitle).apply {
            text = item.title
            visibility = if (item.title.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        row.findViewById<TextView>(R.id.lblTaskDescription).apply {
            text = item.description
            visibility = if (item.description.isNullOrBlank()) View.GONE else View.VISIBLE
        }

        // Progress: submitted_average "done/total"
        val progress = row.findViewById<View>(R.id.lnrProgress)
        val ratio = parseRatio(item.submitted_average)
        if (item.submitted_average.isNullOrBlank()) {
            progress.visibility = View.GONE
        } else {
            progress.visibility = View.VISIBLE
            row.findViewById<TextView>(R.id.lblSubmitted).text =
                context.getString(R.string.sc_lw_submitted_count, item.submitted_average)
            fillSegments(row.findViewById(R.id.lnrSegments), ratio)
        }

        row.setOnClickListener { onClick(item) }
        if (onLongClick != null && (item.can_edit || item.can_delete)) {
            row.setOnLongClickListener { onLongClick(item, it); true }
        } else {
            row.setOnLongClickListener(null)
            row.isLongClickable = false
        }
    }

    private fun fillSegments(container: LinearLayout, ratio: Pair<Int, Int>?) {
        container.removeAllViews()
        if (ratio == null || ratio.second == 0) {
            container.visibility = View.GONE
            return
        }
        container.visibility = View.VISIBLE
        val (done, total) = ratio
        val count = minOf(total, MAX_SEGMENTS)
        val filled = if (total <= MAX_SEGMENTS) done else Math.round(done * MAX_SEGMENTS.toFloat() / total)
        val res = container.resources
        val w = res.getDimensionPixelSize(R.dimen.thirteen)
        val gap = res.getDimensionPixelSize(R.dimen.three)
        val on = ColorStateList.valueOf(ContextCompat.getColor(container.context, R.color.sc_primary_strong))
        val off = ColorStateList.valueOf(ContextCompat.getColor(container.context, R.color.sc_lw_track))
        for (i in 0 until count) {
            container.addView(View(container.context).apply {
                setBackgroundResource(R.drawable.sc_lw_r3)
                backgroundTintList = if (i < filled) on else off
            }, LinearLayout.LayoutParams(w, LinearLayout.LayoutParams.MATCH_PARENT).apply {
                if (i > 0) marginStart = gap
            })
        }
    }

    /** Opens the task detail (LsrwTaskDetail) with the fields of the skills-report item. */
    fun openTask(context: Context, item: LsrwTask) = LsrwTaskDetail.open(
        context, item.id, item.title, item.description, item.subject,
        item.activity_type, item.created_on, item.submission_date, item.file_path
    )
}
