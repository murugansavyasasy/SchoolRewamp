package com.vs.schoolmessenger.Parent.QuizExam

import android.view.View
import android.view.animation.PathInterpolator
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.QuizExam.Model.MySubmission.GetMySubmissionData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.LessonPlan.filledIn
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.databinding.LayoutQuizResultBinding

private const val FULL = 100
private const val GROW_MILLIS = 700L

/** 15 of "15/20" */
private fun countOf(count: String?): Int? = count?.substringBefore('/')?.trim()?.toIntOrNull()

/** [rightAnswers] is "15/20"; without a total there is no percentage. */
fun percentOf(rightAnswers: String?): Int? {
    val right = countOf(rightAnswers) ?: return null
    val total = rightAnswers?.substringAfter('/', "")?.trim()?.toIntOrNull() ?: return null
    return if (total > 0) right * FULL / total else null
}

/** The result of the child: the percentage, and the bar with the right, wrong and open answers. */
fun LayoutQuizResultBinding.show(submission: GetMySubmissionData, subject: String?, completedAt: String?) {
    val percent = percentOf(submission.right_answer)
    lblPercent.showOrHide(percent?.let { root.context.getString(R.string.one_view_percent, it.toString()) })
    linePercent.isVisible = percent != null && !root.context.isLargeText
    lblPraise.showOrHide(filledIn(submission.message))
    lblCompleted.showOrHide(completedAt)
    lblSubject.showOrHide(filledIn(subject))
    lytTop.stackOnLargeText()

    lytRight.isVisible = lblRight.showCount(lblRightName, submission.right_answer, R.color.sc_success)
    lytWrong.isVisible = lblWrong.showCount(lblWrongName, submission.wrong_answer, R.color.sc_danger)
    lytOpen.isVisible = lblOpen.showCount(lblOpenName, submission.un_answer, R.color.sc_amber_dark)
    lineWrong.isVisible = lytWrong.isVisible && !root.context.isLargeText
    lineOpen.isVisible = lytOpen.isVisible && !root.context.isLargeText
    lytCounts.stackOnLargeText()

    val shares = listOf(
        barRight.showShare(submission.right_answer), barWrong.showShare(submission.wrong_answer),
        barOpen.showShare(submission.un_answer)
    )
    lytBar.isVisible = shares.any { it }
    lytBar.grow()
}

/** Tells whether there is a count. */
private fun TextView.showCount(name: TextView, count: String?, @ColorRes color: Int): Boolean {
    text = leftToRight(filledIn(count))
    name.showStartIcon(R.drawable.sc_art_r4, color, R.dimen.nine)
    return text.isNotEmpty()
}

/** Tells whether this part of the bar has a width. */
private fun View.showShare(count: String?): Boolean {
    val share = countOf(count) ?: 0
    isVisible = share > 0
    updateLayoutParams<LinearLayout.LayoutParams> { weight = share.toFloat() }
    return isVisible
}

private fun View.grow() = doOnLayout {
    pivotX = if (layoutDirection == View.LAYOUT_DIRECTION_RTL) width.toFloat() else 0f
    scaleX = 0f
    animate().scaleX(1f).setDuration(GROW_MILLIS).setInterpolator(PathInterpolator(0.2f, 0.7f, 0.2f, 1f))
}
