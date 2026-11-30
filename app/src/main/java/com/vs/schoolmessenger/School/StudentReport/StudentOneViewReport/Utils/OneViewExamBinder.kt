package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils

import android.content.res.ColorStateList
import android.view.View
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.databinding.ItemOneViewTrendPillBinding
import com.vs.schoolmessenger.databinding.ViewOneViewResultPillBinding

/** Pills shared by the Exam overview, Subjects tab and Exam detail screens. */
object OneViewExamBinder {

    /** PASS / P → green "Pass" with tick, FAIL / F → red "Fail" with cross, else hidden. */
    fun bindResultPill(pill: ViewOneViewResultPillBinding, result: String?) {
        val context = pill.root.context
        when {
            OneViewExamFormat.isPass(result) -> {
                pill.root.visibility = View.VISIBLE
                pill.root.setBackgroundResource(R.drawable.bg_one_view_status_approved)
                pill.imgResultPill.setImageResource(R.drawable.ic_one_view_status_approved)
                tint(pill, R.color.one_view_approved_text)
                pill.lblResultPill.text = context.getString(R.string.one_view_exam_pass)
            }
            OneViewExamFormat.isFail(result) -> {
                pill.root.visibility = View.VISIBLE
                pill.root.setBackgroundResource(R.drawable.bg_one_view_status_rejected)
                pill.imgResultPill.setImageResource(R.drawable.ic_one_view_status_rejected)
                tint(pill, R.color.one_view_rejected_text)
                pill.lblResultPill.text = context.getString(R.string.one_view_exam_fail)
            }
            else -> pill.root.visibility = View.GONE
        }
    }

    private fun tint(pill: ViewOneViewResultPillBinding, colorRes: Int) {
        val color = ContextCompat.getColor(pill.root.context, colorRes)
        ImageViewCompat.setImageTintList(pill.imgResultPill, ColorStateList.valueOf(color))
        pill.lblResultPill.setTextColor(color)
    }

    /** Up = green ↑, down = red ↓, steady = grey →. */
    fun bindTrendPill(pill: ItemOneViewTrendPillBinding, trend: OneViewExamFormat.Trend, text: String) {
        val (bg, icon, colorRes) = when (trend) {
            OneViewExamFormat.Trend.UP -> Triple(
                R.drawable.bg_one_view_status_approved, R.drawable.ic_one_view_trend_up, R.color.one_view_approved_text
            )
            OneViewExamFormat.Trend.DOWN -> Triple(
                R.drawable.bg_one_view_status_rejected, R.drawable.ic_one_view_trend_down, R.color.one_view_rejected_text
            )
            OneViewExamFormat.Trend.STEADY -> Triple(
                R.drawable.bg_one_view_month_chip, R.drawable.ic_one_view_trend_steady, R.color.one_view_text_secondary
            )
        }
        val color = ContextCompat.getColor(pill.root.context, colorRes)
        pill.root.setBackgroundResource(bg)
        pill.imgTrendPill.setImageResource(icon)
        ImageViewCompat.setImageTintList(pill.imgTrendPill, ColorStateList.valueOf(color))
        pill.lblTrendPill.setTextColor(color)
        pill.lblTrendPill.text = text
    }
}
