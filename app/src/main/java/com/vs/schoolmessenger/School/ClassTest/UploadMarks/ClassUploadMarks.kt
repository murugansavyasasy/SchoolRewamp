package com.vs.schoolmessenger.School.ClassTest.UploadMarks

import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.getSystemService
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.ViewModelProvider
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.School.ClassTest.UploadMarks.Adapter.ClassUploadMarksAdapter
import com.vs.schoolmessenger.School.ClassTest.UploadMarks.Model.ClassEntryMarkResponse
import com.vs.schoolmessenger.School.ClassTest.UploadMarks.Model.UploadMarksClassEntryResponse
import com.vs.schoolmessenger.School.Event.EventPopups
import com.vs.schoolmessenger.School.Homework.HomeworkPopups
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.QuizExam.showNoMatch
import com.vs.schoolmessenger.School.QuizExam.showSign
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.close
import com.vs.schoolmessenger.Utils.keepContentAboveKeyboard
import com.vs.schoolmessenger.Utils.openWith
import com.vs.schoolmessenger.Utils.showParentHeader
import com.vs.schoolmessenger.databinding.ClassUploadReviewBinding

/** The marks of the students of one section: typed, saved, and published to the parents. */
class ClassUploadMarks : BaseActivity<ClassUploadReviewBinding>() {

    private enum class SortBy { NAME, ROLL_NO, ADMISSION_NO }

    override fun getViewBinding(): ClassUploadReviewBinding = ClassUploadReviewBinding.inflate(layoutInflater)

    private var appViewModel: App? = null
    private var sheet: ClassTestMarkSheet? = null
    private var markAdapter: ClassUploadMarksAdapter? = null
    private var typedMark: EditText? = null
    private var isKeyboardShown = false
    private var sortBy: SortBy? = null
    private var isDescending = false

    private val accessToken: String
        get() = SharedPreference.getStaffDetails(this)?.access_token.orEmpty()

    private val sortChips by lazy {
        mapOf(
            SortBy.NAME to binding.btnSortName, SortBy.ROLL_NO to binding.btnSortRoll,
            SortBy.ADMISSION_NO to binding.btnSortAdmission
        )
    }

    override fun setupViews() {
        super.setupViews()
        // the test, section and activities come from ExamMarksEnterActivity
        showParentHeader(
            binding.toolbarLayout, binding.statusBarBackground, intent.getStringExtra(TEST_NAME).orEmpty(), isParent = false
        )
        keepContentAboveKeyboard { isShown ->
            isKeyboardShown = isShown
            showButtons()
        }
        binding.lytSearch.openWith(binding.toolbarLayout.imgSearchToolBar)
        binding.lytSearch.edtSearch.doAfterTextChanged { showStudents() }
        sortChips.forEach { (sort, chip) -> chip.setOnClickListener { sort(sort) } }
        binding.btnAbsent.setOnClickListener { typeSign(ClassTestMarkSheet.ABSENT) }
        binding.btnNotApplicable.setOnClickListener { typeSign(ClassTestMarkSheet.NOT_APPLICABLE) }
        binding.btnStopTyping.setOnClickListener { closeKeyboard() }
        binding.lytBottomBar.stackOnLargeText()
        binding.btnSave.setOnClickListener { askToSend(isPublish = false) }
        binding.btnPublish.setOnClickListener { askToSend(isPublish = true) }

        appViewModel = ViewModelProvider(this)[App::class.java].also {
            it.init()
            it.isexamDetailsMark?.observe(this, ::onLoaded)
            it.isexamdetailsmarkpost?.observe(this, ::onSent)
        }
        loadMarks()
    }

    private fun loadMarks() {
        Constant.showLoading(this)
        appViewModel?.isexamDetailsMark(
            accessToken, intent.getStringExtra(Constant.CLASS_TEST_ID).orEmpty(),
            intent.getStringExtra(Constant.SECTION_ID).orEmpty(),
            intent.getStringExtra(Constant.CLASS_TEST_SUBJECT_ID).orEmpty(), this
        )
    }

    private fun onLoaded(answer: ClassEntryMarkResponse?) {
        Constant.hideLoading(this)
        val test = answer?.takeIf { it.status }?.data?.firstOrNull()
        val loaded = test?.let {
            ClassTestMarkSheet(
                it.classTestId.takeUnless { id -> id.isNullOrBlank() } ?: intent.getStringExtra(Constant.CLASS_TEST_ID).orEmpty(),
                it.sectionId.takeUnless { id -> id.isNullOrBlank() } ?: intent.getStringExtra(Constant.SECTION_ID).orEmpty(), it
            )
        }?.takeIf { it.students.isNotEmpty() }
        sheet = loaded
        markAdapter = loaded?.let { ClassUploadMarksAdapter(it, ::onFocus) }
        binding.rvMarks.adapter = markAdapter
        binding.lytMarks.isVisible = loaded != null
        binding.toolbarLayout.imgSearchToolBar.isVisible = loaded != null
        binding.lytEmpty.root.isVisible = false
        showButtons()
        if (loaded == null) showNothing(answer)
    }

    private fun showNothing(answer: ClassEntryMarkResponse?) {
        val message = when {
            answer == null -> getString(R.string.something_went_wrong_please_try_again_later)
            answer.status || answer.message.isNullOrBlank() -> getString(R.string.no_students_found)
            else -> answer.message
        }
        binding.lytEmpty.showSign(
            message, icon = R.drawable.ic_sc_student_duo, onTryAgain = ::loadMarks.takeIf { answer == null }
        )
    }

    // ------------------------------------------------------------- search and order

    private fun sort(by: SortBy) {
        // the first tap sorts upwards, the second downwards, the third back to the order of the school
        when {
            sortBy != by -> { sortBy = by; isDescending = false }
            !isDescending -> isDescending = true
            else -> sortBy = null
        }
        sortChips.forEach { (sort, chip) -> chip.showSort(isOn = sort == sortBy) }
        showStudents()
        binding.rvMarks.scrollToPosition(0)
    }

    private fun TextView.showSort(isOn: Boolean) {
        isSelected = isOn
        val arrow = if (isDescending) R.drawable.ic_sr_arrow_up else R.drawable.ic_sr_arrow_down
        val size = resources.getDimensionPixelSize(R.dimen.fourteen)
        val icon = if (isOn) ContextCompat.getDrawable(context, arrow)?.mutate() else null
        icon?.setBounds(0, 0, size, size)
        icon?.setTint(ContextCompat.getColor(context, R.color.sc_primary_strong))
        setCompoundDrawablesRelative(null, null, icon, null)
    }

    private fun showStudents() {
        val search = binding.lytSearch.edtSearch.text.toString().trim()
        val found = sheet?.students.orEmpty().filter { student ->
            listOf(student.name, student.rollNo, student.admissionNo).any { it.contains(search, ignoreCase = true) }
        }
        val sorted = when (sortBy) {
            SortBy.NAME -> found.sortedBy { it.name.lowercase() }
            SortBy.ROLL_NO -> found.sortedWith(compareBy(Constant.naturalComparator) { it.rollNo })
            SortBy.ADMISSION_NO -> found.sortedWith(compareBy(Constant.naturalComparator) { it.admissionNo })
            null -> found
        }
        markAdapter?.show(if (isDescending && sortBy != null) sorted.reversed() else sorted)
        binding.lytNoMatch.root.isVisible = false
        if (found.isEmpty()) binding.lytNoMatch.showNoMatch(getString(R.string.no_students_found))
    }

    // ------------------------------------------------------------- typing

    private fun onFocus(field: EditText?) {
        typedMark = field
        showButtons()
    }

    /** While a mark is typed the signs stand over the keyboard, otherwise the buttons to send. */
    private fun showButtons() {
        val isTyping = isKeyboardShown && typedMark != null
        binding.lytSigns.isVisible = isTyping
        binding.lblNote.isVisible = !isTyping
        binding.lytBottomBar.isVisible = !isTyping && sheet != null
    }

    private fun typeSign(sign: String) {
        val field = typedMark ?: return
        field.setText(sign)
        field.setSelection(field.text.length)
    }

    private fun closeKeyboard() {
        val field = typedMark ?: return
        getSystemService<InputMethodManager>()?.hideSoftInputFromWindow(field.windowToken, 0)
        field.clearFocus()
    }

    // ------------------------------------------------------------- save and publish

    private fun askToSend(isPublish: Boolean) {
        val sheet = sheet ?: return
        markAdapter?.showProblems(isPublish)
        val (problem, student) = sheet.firstProblem(isPublish) ?: return EventPopups.confirm(
            this, if (isPublish) R.string.are_you_want_to_publish_the_marks else R.string.are_you_want_to_save_the_marks,
            R.drawable.ic_sc_exam_duo
        ) { send(sheet, isPublish) }

        val message = when (problem) {
            MarkProblem.TOO_HIGH -> R.string.entered_marks_exceed_the_maximum_allowed_marks_for_one_or_more_subjects
            MarkProblem.NOT_A_MARK -> R.string.please_enter_valid_marks_for_all_students
            MarkProblem.MISSING -> R.string.please_fill_all_the_marks_for_all_students_before_publishing
        }
        EventPopups.failed(this, getString(message)) {
            if (binding.lytSearch.root.isVisible) binding.lytSearch.close() // the search may hide the student
            markAdapter?.positionOf(student)?.let(binding.rvMarks::scrollToPosition)
        }
    }

    private fun send(sheet: ClassTestMarkSheet, isPublish: Boolean) {
        Constant.showLoading(this)
        appViewModel?.isexamdetailsmarkpost(accessToken, sheet.toJson(isPublish), this)
    }

    private fun onSent(answer: UploadMarksClassEntryResponse?) {
        Constant.hideLoading(this)
        if (answer?.status == true) {
            HomeworkPopups.done(this, answer.message) { EventPopups.showSign(it, R.drawable.ic_sc_exam_duo) }
        } else {
            EventPopups.failed(this, answer?.message) {}
        }
    }

    companion object {
        const val TEST_NAME = "TEST_NAME"
    }
}
