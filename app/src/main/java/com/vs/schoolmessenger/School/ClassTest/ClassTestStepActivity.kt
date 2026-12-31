package com.vs.schoolmessenger.School.ClassTest

import android.content.Intent
import android.view.View
import android.view.ViewGroup
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.GridLayoutManager
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.ClassTest.Report.ExamReportActivity
import com.vs.schoolmessenger.School.ExamReview.Activity.ExamStandardActivity
import com.vs.schoolmessenger.School.Homework.columnsOf
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.ClassTestStepBinding

/** The steps to create a class test, in their order. */
enum class ClassTestStep(@StringRes val title: Int) {
    STANDARD(R.string.select_standard),
    SECTIONS(R.string.select_sections),
    SUBJECTS(R.string.select_subject),
    DETAILS(R.string.configure_each_test),
    REVIEW(R.string.review)
}

/** What the five steps share: the header, the progress, the links to the other pages and the two buttons. */
abstract class ClassTestStepActivity : BaseActivity<ClassTestStepBinding>() {

    protected abstract val step: ClassTestStep
    protected abstract val helpText: CharSequence

    protected val accessToken: String
        get() = SharedPreference.getStaffDetails(this)?.access_token.orEmpty()

    override fun getViewBinding(): ClassTestStepBinding = ClassTestStepBinding.inflate(layoutInflater)

    override fun setupViews() {
        super.setupViews()
        showParentHeader(
            binding.toolbarLayout, binding.statusBarBackground, getString(R.string.create_class_test), isParent = false
        )
        showStep()
        binding.lblHelp.text = helpText
        binding.btnCreatedTests.setOnClickListener { openCreatedTests() }
        binding.btnAnalysis.setOnClickListener { startActivity(Intent(this, ExamStandardActivity::class.java)) }
        binding.rvStep.itemAnimator = null
        binding.lytBottomBar.stackOnLargeText()
        if (isLargeText) scrollEverything()
        binding.btnBack.setOnClickListener { onBackPressed() }
        binding.btnContinue.setOnClickListener { onContinue() }
    }

    protected abstract fun onContinue()

    protected fun openCreatedTests() = startActivity(Intent(this, ExamReportActivity::class.java))

    private fun showStep() {
        val steps = ClassTestStep.entries.size
        binding.lblStep.setText(step.title)
        binding.lblStepNumber.text = getString(R.string.sc_tour_step, step.ordinal + 1, steps)
        binding.lytStepBars.children.forEachIndexed { index, bar ->
            val color = if (index <= step.ordinal) R.color.sc_primary_strong else R.color.sc_tile_stroke
            bar.backgroundTintList = ContextCompat.getColorStateList(this, color)
        }
    }

    /** A large text leaves no room between a fixed heading and fixed buttons, so they scroll with the page. */
    private fun scrollEverything() = binding.run {
        fun move(part: View, index: Int) {
            main.removeView(part)
            part.setPaddingRelative(0, part.paddingTop, 0, part.paddingBottom) // the page has its own space at the sides
            lytStepContent.addView(part, index)
        }
        move(lytStepHead, 0)
        move(lblCount, lytStepContent.childCount)
        move(lytBottomBar, lytStepContent.childCount)
    }

    protected fun showContent() {
        binding.lytEmpty.root.isVisible = false
        binding.rvStep.isVisible = true
        binding.btnContinue.isEnabled = true
    }

    /** Nothing to choose. [onTryAgain] is for when the server gave no answer. */
    protected fun showNothing(
        message: String?, @DrawableRes icon: Int = R.drawable.ic_sc_exam_duo, onTryAgain: (() -> Unit)? = null
    ) {
        binding.rvStep.isVisible = false
        binding.lblCount.isVisible = false
        binding.btnContinue.isEnabled = false
        binding.lytEmpty.showSign(
            message.takeUnless { it.isNullOrBlank() } ?: getString(R.string.something_went_wrong_please_try_again_later),
            icon = icon, onTryAgain = onTryAgain
        )
    }

    /** Tiles side by side, as many as the screen and the text size leave room for. */
    protected fun showAsTiles() {
        // the tiles have their own space around them; their outer edge is on the edge of the page
        val space = resources.getDimensionPixelSize(R.dimen.minus_five)
        binding.rvStep.updateLayoutParams<ViewGroup.MarginLayoutParams> { setMargins(space, 0, space, 0) }
        binding.rvStep.layoutManager = GridLayoutManager(this, columnsOf(TILE_DP, MOST_TILES))
    }

    private companion object {
        const val TILE_DP = 140
        const val MOST_TILES = 4
    }
}
