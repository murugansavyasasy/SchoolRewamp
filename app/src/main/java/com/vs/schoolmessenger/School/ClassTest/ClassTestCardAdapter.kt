package com.vs.schoolmessenger.School.ClassTest

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ClassTestMark.sessionName
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.ClassTest.Class.Models.ClassTestItem
import com.vs.schoolmessenger.School.ClassTest.Class.Models.TestEntry
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.databinding.ItemClassTestActivityBinding
import com.vs.schoolmessenger.databinding.ItemClassTestCardBinding

/** A card for each subject with its activities, to read. Those that may be removed have a bin. */
class ClassTestCardAdapter(
    private val onRemove: (ClassTestItem, TestEntry) -> Unit
) : RecyclerView.Adapter<ClassTestCardAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemClassTestCardBinding) : RecyclerView.ViewHolder(binding.root)

    private var items = emptyList<ClassTestItem>()

    @SuppressLint("NotifyDataSetChanged") // the list is loaded as a whole
    fun show(items: List<ClassTestItem>) {
        this.items = items
        notifyDataSetChanged()
    }

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemClassTestCardBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.binding.run {
        val item = items[position]
        val context = root.context
        val count = item.tests.size
        lblSubject.text = item.subjectName
        lblSection.text = context.joinWithLine(
            listOf(item.sectionLabel, context.resources.getQuantityString(R.plurals.sc_ct_activities, count, count))
        )
        lblNone.isVisible = item.tests.isEmpty()
        lytActivities.removeAllViews()
        item.tests.forEachIndexed { index, test ->
            val row = ItemClassTestActivityBinding.inflate(LayoutInflater.from(context), lytActivities, true)
            row.show(index + 1, test)
            row.btnRemove.setOnClickListener { onRemove(item, test) }
        }
    }

    private fun ItemClassTestActivityBinding.show(number: Int, test: TestEntry) {
        val context = root.context
        fun named(name: Int, value: String?) =
            value?.takeIf { it.isNotBlank() }?.let { "${context.getString(name)}: $it" }

        lblName.text = context.getString(R.string.sc_ct_numbered, number, test.examName.ifBlank { context.getString(R.string.activity) })
        lblWhen.text = context.joinWithLine(
            listOf(leftToRight(test.testDate) ?: context.getString(R.string.no_date), context.sessionName(test.session))
        )
        lblMarks.showOrHide(
            context.joinWithLine(
                listOf(named(R.string.sc_ct_max_marks, test.maxMarks), named(R.string.sc_ct_min_marks, test.minMarks))
            )
        )
        lblSyllabus.showOrHide(named(R.string.syllabus, test.syllabus))
        btnRemove.isVisible = test.canDelete
    }
}
