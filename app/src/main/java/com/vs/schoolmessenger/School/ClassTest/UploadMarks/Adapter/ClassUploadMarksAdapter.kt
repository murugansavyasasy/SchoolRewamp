package com.vs.schoolmessenger.School.ClassTest.UploadMarks.Adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.RecyclerView
import com.google.android.flexbox.FlexboxLayout
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ClassTestMark.plain
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.ClassTest.UploadMarks.ClassTestMarkSheet
import com.vs.schoolmessenger.School.ClassTest.UploadMarks.MarkProblem
import com.vs.schoolmessenger.School.ClassTest.UploadMarks.MarkStudent
import com.vs.schoolmessenger.School.Homework.columnsOf
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.LeaveRequests.showInitials
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.databinding.ItemMarkFieldBinding
import com.vs.schoolmessenger.databinding.ItemStudentMarksBinding

/** A card for each student with a field for each activity of [sheet]. What is typed goes into the sheet. */
class ClassUploadMarksAdapter(
    private val sheet: ClassTestMarkSheet, private val onFocus: (EditText?) -> Unit
) : RecyclerView.Adapter<ClassUploadMarksAdapter.ViewHolder>() {

    private var students = sheet.students
    private var isPublish = false

    @SuppressLint("NotifyDataSetChanged") // a search or another order changes the whole list
    fun show(students: List<MarkStudent>) {
        this.students = students
        notifyDataSetChanged()
    }

    /** Before publishing, an empty mark is marked as missing too. */
    @SuppressLint("NotifyDataSetChanged") // any student can have a problem
    fun showProblems(isPublish: Boolean) {
        this.isPublish = isPublish
        notifyDataSetChanged()
    }

    fun positionOf(student: MarkStudent) = students.indexOf(student)

    override fun getItemCount() = students.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemStudentMarksBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.show(students[position])

    inner class ViewHolder(private val binding: ItemStudentMarksBinding) : RecyclerView.ViewHolder(binding.root) {

        private var student: MarkStudent? = null
        private val fields = sheet.activities.indices.map(::addField)

        fun show(student: MarkStudent) {
            this.student = null // the texts below are not typed
            binding.lblInitials.showInitials(student.name)
            binding.lblName.text = student.name
            binding.lblNumbers.showOrHide(numbersOf(student))
            fields.forEachIndexed { index, field ->
                field.edtMark.setText(student.marks[index])
                field.showProblem(student, index)
            }
            this.student = student
        }

        private fun numbersOf(student: MarkStudent): CharSequence = binding.root.context.run {
            joinWithLine(
                listOf(
                    student.rollNo.takeIf { it.isNotBlank() }?.let { getString(R.string.sc_atr_roll_no, it) },
                    student.admissionNo.takeIf { it.isNotBlank() }?.let { getString(R.string.sc_atr_admn_no, it) }
                )
            )
        }

        private fun addField(index: Int): ItemMarkFieldBinding {
            val context = binding.root.context
            val activity = sheet.activities[index]
            val field = ItemMarkFieldBinding.inflate(LayoutInflater.from(context), binding.lytMarks, true)
            (field.root.layoutParams as FlexboxLayout.LayoutParams).flexBasisPercent = 1f / context.columnsOf(FIELD_DP, MOST_FIELDS)
            field.lytRow.stackOnLargeText()
            field.lblActivity.showOrHide(activity.name)
            field.lblSubject.text = activity.subjectName
            field.lblMax.showOrHide(activity.max?.let { "/ ${it.plain()}" })
            field.lblMax.setOnClickListener { field.edtMark.startTyping() } // it looks like a part of the field
            field.edtMark.id = View.generateViewId() // so that the label belongs to this field only
            field.lblActivity.labelFor = field.edtMark.id
            field.edtMark.setOnFocusChangeListener { _, hasFocus -> onFocus(field.edtMark.takeIf { hasFocus }) }
            field.edtMark.doAfterTextChanged { text ->
                val student = student ?: return@doAfterTextChanged
                student.marks[index] = text?.toString().orEmpty().trim()
                field.showProblem(student, index)
            }
            return field
        }
    }

    private fun EditText.startTyping() {
        requestFocus()
        context.getSystemService(InputMethodManager::class.java)?.showSoftInput(this, 0)
    }

    private fun ItemMarkFieldBinding.showProblem(student: MarkStudent, index: Int) {
        val context = root.context
        val problem = sheet.problemOf(student, index, isPublish)
        lytField.isActivated = problem != null
        val message = when (problem) {
            MarkProblem.TOO_HIGH -> context.getString(
                R.string.sc_ct_max_is, leftToRight(sheet.activities[index].max.plain())
            )
            MarkProblem.NOT_A_MARK -> context.getString(R.string.sc_ct_not_a_mark)
            MarkProblem.MISSING, null -> null // the red field says enough
        }
        lblError.showOrHide(message)
    }

    private companion object {
        const val FIELD_DP = 300
        const val MOST_FIELDS = 3
    }
}
