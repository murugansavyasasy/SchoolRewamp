package com.vs.schoolmessenger.School.ClassTest.Class

import android.annotation.SuppressLint
import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.EditText
import android.widget.Toast
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.Adapter.ClassTestAdapter
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.ClassTest.Class.Models.ClassTestItem
import com.vs.schoolmessenger.School.ClassTest.Class.Models.TestEntry
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.Utils.ScDatePickerDialog
import com.vs.schoolmessenger.databinding.ItemClassTestSubjectBinding
import com.vs.schoolmessenger.databinding.ItemTestFormBinding
import java.util.Calendar
import java.util.Locale

/** A card for each subject of each section, with a form for each of its activities. */
class ClassAdapter(val items: List<ClassTestItem>) : RecyclerView.Adapter<ClassAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemClassTestSubjectBinding) : RecyclerView.ViewHolder(binding.root)

    private var showErrors = false

    /** Opens the subjects that are not finished and marks what is missing. */
    @SuppressLint("NotifyDataSetChanged") // any card can be wrong
    fun showErrors(wrong: List<ClassTestItem>) {
        showErrors = true
        wrong.forEach { it.isExpanded = true }
        notifyDataSetChanged()
    }

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemClassTestSubjectBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int, payloads: List<Any>) {
        if (COPY in payloads) holder.binding.showCopy(position) else super.onBindViewHolder(holder, position, payloads)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.binding.run {
        val item = items[position]
        lblSubject.text = item.subjectName
        lblSection.text = item.sectionLabel
        imgComplete.isVisible = item.isComplete
        imgCaret.rotation = if (item.isExpanded) ClassTestAdapter.OPEN_ROTATION else 0f
        lytBody.isVisible = item.isExpanded
        lytHead.setOnClickListener {
            item.isExpanded = !item.isExpanded
            notifyItemChanged(position)
        }
        lytActivities.removeAllViews()
        if (item.isExpanded) {
            if (item.tests.isEmpty()) item.tests.add(TestEntry())
            item.tests.forEach { addForm(position, it) }
        }
        showCopy(position)
        btnAddActivity.setOnClickListener { addActivity(position) }
    }

    private fun ItemClassTestSubjectBinding.addActivity(position: Int) {
        val item = items[position]
        if (item.tests.lastOrNull()?.examName?.isBlank() == true) {
            Toast.makeText(
                root.context, R.string.please_fill_activity_name_before_adding_another_activity, Toast.LENGTH_SHORT
            ).show()
            return
        }
        val added = TestEntry()
        item.tests.add(added)
        addForm(position, added)
        onEdited(position)
    }

    // ------------------------------------------------------------- one activity

    private fun ItemClassTestSubjectBinding.addForm(position: Int, test: TestEntry) {
        val context = root.context
        val item = items[position]
        val form = ItemTestFormBinding.inflate(LayoutInflater.from(context), lytActivities, true)
        form.lblNumber.text = "${context.getString(R.string.activity)} ${item.tests.indexOfFirst { it === test } + 1}"
        form.btnRemove.showStartIcon(R.drawable.ic_sc_trash, R.color.sc_danger, R.dimen.sixteen)
        form.lblDateLabel.text = context.optional(R.string.date)
        form.lblSyllabusLabel.text = context.optional(R.string.syllabus)
        form.lytMarks.stackOnLargeText()

        fun edited() {
            form.showErrors(item, test)
            onEdited(position)
        }
        form.edtName.edit(test.examName) { test.examName = it; edited() }
        form.edtMax.edit(test.maxMarks) { test.maxMarks = it; edited() }
        form.edtMin.edit(test.minMarks) { test.minMarks = it; edited() }
        form.edtSyllabus.edit(test.syllabus) { test.syllabus = it; edited() }
        form.lblDate.text = test.testDate
        form.lblDate.setOnClickListener {
            pickDate(context, test.testDate) { date ->
                test.testDate = date
                form.lblDate.text = date
                edited()
            }
        }
        form.showSession(test)
        form.btnForenoon.setOnClickListener { test.session = TestEntry.FORENOON; form.showSession(test); edited() }
        form.btnAfternoon.setOnClickListener { test.session = TestEntry.AFTERNOON; form.showSession(test); edited() }
        form.btnRemove.setOnClickListener {
            item.tests.removeAll { it === test }
            notifyItemChanged(position)
            onEdited(position)
        }
        form.showErrors(item, test)
    }

    private fun EditText.edit(value: String, onEdit: (String) -> Unit) {
        setText(value)
        doAfterTextChanged { onEdit(it?.toString().orEmpty()) }
    }

    private fun Context.optional(name: Int) = "${getString(name)} ${getString(R.string.sc_ob_optional)}"

    private fun ItemTestFormBinding.showSession(test: TestEntry) {
        btnForenoon.isSelected = test.session == TestEntry.FORENOON
        btnAfternoon.isSelected = test.session == TestEntry.AFTERNOON
    }

    /** A wrong range is told while typing, a missing value only after Continue. */
    private fun ItemTestFormBinding.showErrors(item: ClassTestItem, test: TestEntry) {
        val asksAll = showErrors && item.isFilled
        edtName.isActivated = asksAll && test.examName.isBlank()
        edtMax.isActivated = asksAll && test.maxMarks.isBlank()
        edtMin.isActivated = test.isRangeWrong || asksAll && test.minMarks.isBlank()
        lblError.isVisible = test.isRangeWrong || asksAll && !test.isComplete
        lblError.setText(
            if (test.isRangeWrong) R.string.min_marks_must_be_less_than_max_marks
            else R.string.please_fill_activity_name_and_marks_for_every_test
        )
    }

    private fun pickDate(context: Context, current: String, onPicked: (String) -> Unit) {
        val day = Calendar.getInstance()
        val today = day.timeInMillis
        val parts = current.split("/").mapNotNull { it.toIntOrNull() }
        if (parts.size == DATE_PARTS) day.set(parts[2], parts[1] - 1, parts[0])
        ScDatePickerDialog(
            context, { _, year, month, date -> onPicked(DATE.format(Locale.ENGLISH, date, month + 1, year)) },
            day.get(Calendar.YEAR), day.get(Calendar.MONTH), day.get(Calendar.DAY_OF_MONTH)
        ).apply { datePicker.minDate = today }.show()
    }

    /** The tick of this card, and the offer to copy in the later sections with the same subject. */
    private fun onEdited(position: Int) {
        notifyItemChanged(position, COPY)
        for (index in position + 1 until items.size) {
            if (items[index].subjectId == items[position].subjectId) notifyItemChanged(index, COPY)
        }
    }

    // ------------------------------------------------------------- copy from another section

    private fun ItemClassTestSubjectBinding.showCopy(position: Int) {
        val item = items[position]
        imgComplete.isVisible = item.isComplete
        val source = items.take(position).firstOrNull { other ->
            other.subjectId == item.subjectId && other.tests.any { it.examName.isNotBlank() }
        }
        val isChanged = item.copied != null
        lytCopy.isVisible = source != null && item.isExpanded && source.tests != item.copied
        if (source == null) return
        val question = root.context.getString(
            if (isChanged) R.string.Source_data_changed_re_copy_from else R.string.Copy_data_from
        )
        lblCopyFrom.text = "$question ${source.subjectName}, ${source.sectionLabel}?"
        btnCopy.setOnClickListener {
            item.tests.clear()
            source.tests.mapTo(item.tests) { it.copy() }
            item.copied = source.tests.map { it.copy() }
            notifyItemChanged(position)
            onEdited(position)
        }
    }

    private companion object {
        const val COPY = "copy"
        const val DATE = "%02d/%02d/%04d"
        const val DATE_PARTS = 3
    }
}
