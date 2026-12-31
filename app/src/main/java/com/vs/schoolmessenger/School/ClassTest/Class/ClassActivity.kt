package com.vs.schoolmessenger.School.ClassTest.Class.ClassActivity

import android.content.Intent
import android.widget.Toast
import androidx.activity.addCallback
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.ClassTest.Class.ClassAdapter
import com.vs.schoolmessenger.School.ClassTest.Class.Models.ClassTestItem
import com.vs.schoolmessenger.School.ClassTest.ClassTestStep
import com.vs.schoolmessenger.School.ClassTest.ClassTestStepActivity
import com.vs.schoolmessenger.School.ClassTest.Review.ReviewActivity
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.databinding.LayoutClassTestNameBinding

/** Step 4: the name of the test and the activities of each subject. */
class ClassActivity : ClassTestStepActivity() {

    override val step = ClassTestStep.DETAILS
    override val helpText get() = getString(R.string.please_fill_in_at_least_one_subject_s_test_details)

    private lateinit var nameField: LayoutClassTestNameBinding
    private var items = emptyList<ClassTestItem>()
    private val testAdapter by lazy { ClassAdapter(items) }

    private val testName: String
        get() = nameField.edtTestName.text.toString().trim()

    override fun setupViews() {
        super.setupViews()
        keepContentAboveKeyboard()
        binding.lblNote.isVisible = true
        nameField = LayoutClassTestNameBinding.inflate(layoutInflater, binding.lytTop, true)
        nameField.edtTestName.setText(Constant.isSavedExamNameState)
        nameField.edtTestName.doAfterTextChanged { if (!it.isNullOrBlank()) showNameError(false) }

        items = loadItems()
        items.firstOrNull()?.isExpanded = true
        binding.rvStep.adapter = testAdapter
        if (items.isEmpty()) showNothing(getString(R.string.no_subjects_selected))
        onBackPressedDispatcher.addCallback(this) { leave() }
    }

    /** The subjects chosen in SubjectActivity, with what was typed for the same choice before. */
    private fun loadItems(): List<ClassTestItem> {
        val subjects = Constant.isSelectedSubjectss.orEmpty()
        val saved = Constant.isSavedClassTestState.orEmpty()
        val isSameChoice = saved.size == subjects.size &&
            saved.map { it.subjectId to it.sectionId }.toSet() == subjects.map { it.subjectId to it.sectionId }.toSet()
        if (isSameChoice) return saved.map { it.copyOfFilled().apply { isExpanded = false } }
        return subjects.map {
            ClassTestItem(it.subjectId, it.subjectName, it.sectionId, getString(R.string.section, it.sectionName))
        }
    }

    override fun onPause() {
        super.onPause()
        Constant.isSavedExamNameState = testName
        Constant.isSavedClassTestState = items.map { it.copyOfFilled() }.toMutableList()
    }

    @Suppress("NotifyDataSetChanged") // the review shares the activities and may have removed some
    override fun onResume() {
        super.onResume()
        testAdapter.notifyDataSetChanged()
    }

    private fun leave() {
        if (testName.isEmpty() && items.none { it.isFilled }) {
            finish()
            return
        }
        EventPopups.confirm(
            this, R.string.you_have_unsaved_test_details_if_you_exit_now_this_information_will_be_lost,
            R.drawable.ic_sc_warning_bold, ::finish
        )
    }

    private fun showNameError(isMissing: Boolean) {
        nameField.edtTestName.isActivated = isMissing
        nameField.lblNameError.isVisible = isMissing
    }

    override fun onContinue() {
        if (testName.isEmpty()) {
            showNameError(true)
            nameField.edtTestName.requestFocus()
            binding.scrollStep.smoothScrollTo(0, binding.lytTop.top)
            return
        }
        val filled = items.filter { it.isFilled }
        val incomplete = filled.filterNot { it.isComplete }
        val wrongRange = filled.filter { item -> item.tests.any { it.isRangeWrong } }
        when {
            filled.isEmpty() -> say(R.string.please_fill_in_at_least_one_subject_s_test_details)
            incomplete.isNotEmpty() ->
                showWrong(incomplete, R.string.please_fill_activity_name_and_marks_for_every_test)
            wrongRange.isNotEmpty() ->
                showWrong(wrongRange, R.string.min_marks_must_be_less_than_max_marks_for_every_activity)
            else -> {
                Constant.isExamName = testName
                Constant.isClassTestItems = filled
                startActivity(Intent(this, ReviewActivity::class.java))
            }
        }
    }

    private fun showWrong(wrong: List<ClassTestItem>, @StringRes message: Int) {
        testAdapter.showErrors(wrong)
        say(message)
        binding.rvStep.post {
            val card = binding.rvStep.layoutManager?.findViewByPosition(items.indexOf(wrong.first())) ?: return@post
            binding.scrollStep.smoothScrollTo(0, binding.rvStep.top + card.top)
        }
    }

    private fun say(@StringRes message: Int) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
