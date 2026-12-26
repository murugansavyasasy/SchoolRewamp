package com.vs.schoolmessenger.School.LessonPlan

import android.view.View
import android.view.animation.DecelerateInterpolator
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.databinding.LayoutLessonPlanEmptyBinding

private const val PAGE_MILLIS = 360L
private const val BACK_PAGE_MILLIS = 420L
private const val BACK_PAGE_DELAY = 80L

/** [isEveryClass] puts a second page behind the first one. [onTryAgain] is for when the server gave no answer. */
fun LayoutLessonPlanEmptyBinding.show(
    message: String, @StringRes help: Int? = null, isEveryClass: Boolean = false, onTryAgain: (() -> Unit)? = null
) {
    root.isVisible = true
    lblEmpty.text = message
    lblEmptyHelp.isVisible = help != null
    help?.let(lblEmptyHelp::setText)
    lblTryAgain.isVisible = onTryAgain != null
    lblTryAgain.setOnClickListener { onTryAgain?.invoke() }
    imgPageBack.isVisible = isEveryClass

    val resources = root.resources
    lytEmptyContent.slideIn(0f, resources.getDimension(R.dimen.eight), PAGE_MILLIS)
    if (isEveryClass) {
        imgPageBack.slideIn(
            -resources.getDimension(R.dimen.fourteen), resources.getDimension(R.dimen.ten),
            BACK_PAGE_MILLIS, BACK_PAGE_DELAY
        )
    }
}

private fun View.slideIn(fromX: Float, fromY: Float, millis: Long, delay: Long = 0) {
    alpha = 0f
    translationX = fromX
    translationY = fromY
    animate().alpha(1f).translationX(0f).translationY(0f)
        .setDuration(millis).setStartDelay(delay).setInterpolator(DecelerateInterpolator()).start()
}
