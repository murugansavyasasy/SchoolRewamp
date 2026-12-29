package com.vs.schoolmessenger.Parent.ClassTestMark.Adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.DataClass.ClassTestData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.databinding.ItemClassTestBinding

class ClassTestAdapter(
    private val onViewMarks: (ClassTestData) -> Unit
) : RecyclerView.Adapter<ClassTestAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemClassTestBinding) : RecyclerView.ViewHolder(binding.root)

    private var tests = emptyList<ClassTestData>()
    private val openIds = mutableSetOf<String?>()

    @SuppressLint("NotifyDataSetChanged") // a search changes the whole list
    fun show(tests: List<ClassTestData>) {
        this.tests = tests
        notifyDataSetChanged()
    }

    override fun getItemCount() = tests.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemClassTestBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        binding.lytSubjectNames.stackOnLargeText()
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.binding.run {
        val test = tests[position]
        val subjects = test.subjects.orEmpty()
        val count = subjects.sumOf { it.activities.orEmpty().size }
        val resources = root.resources
        tvExamName.text = test.examName
        tvExamInfo.text = resources.getString(
            R.string.sc_ct_subjects_and_tests,
            resources.getQuantityString(R.plurals.sc_ct_subjects, subjects.size, subjects.size),
            resources.getQuantityString(R.plurals.sc_ct_tests, count, count)
        )
        tvSubjects.text = root.context.joinWithLine(subjects.map { it.subjectName })

        val isOpen = test.classTestId in openIds
        ivExpand.rotation = if (isOpen) OPEN_ROTATION else 0f
        rvSubjects.isVisible = isOpen
        rvSubjects.adapter = if (isOpen) SubjectAdapter(subjects) else null

        lytTest.setOnClickListener {
            if (!openIds.remove(test.classTestId)) openIds.add(test.classTestId)
            notifyItemChanged(holder.bindingAdapterPosition)
        }
        btnViewMarks.setOnClickListener { onViewMarks(test) }
    }

    companion object {
        const val OPEN_ROTATION = 180f
    }
}
