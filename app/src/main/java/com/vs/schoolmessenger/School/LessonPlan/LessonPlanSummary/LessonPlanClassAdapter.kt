package com.vs.schoolmessenger.School.LessonPlan.LessonPlanSummary

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanSummaryModel.AllClassData
import com.vs.schoolmessenger.School.LessonPlan.LessonPlanSummaryModel.className
import com.vs.schoolmessenger.School.LessonPlan.showProgress
import com.vs.schoolmessenger.databinding.ItemEventHeadingBinding
import com.vs.schoolmessenger.databinding.ItemLessonPlanClassBinding

/** The subjects, under the name of their class. */
class LessonPlanClassAdapter(
    private val onOpen: (AllClassData) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private sealed interface Row
    private class Heading(val className: String) : Row
    private class Subject(val item: AllClassData) : Row

    private var rows = emptyList<Row>()

    @SuppressLint("NotifyDataSetChanged") // the search changes the whole list
    fun show(subjects: List<AllClassData>) {
        rows = subjects.groupBy { it.className }.flatMap { (name, items) -> listOf(Heading(name)) + items.map(::Subject) }
        notifyDataSetChanged()
    }

    override fun getItemCount() = rows.size

    override fun getItemViewType(position: Int) =
        if (rows[position] is Heading) R.layout.item_event_heading else R.layout.item_lesson_plan_class

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == R.layout.item_event_heading) {
            HeadingHolder(ItemEventHeadingBinding.inflate(inflater, parent, false).root)
        } else {
            SubjectHolder(ItemLessonPlanClassBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = rows[position]) {
            is Heading -> (holder as HeadingHolder).title.text = row.className
            is Subject -> (holder as SubjectHolder).show(row.item)
        }
    }

    private class HeadingHolder(val title: TextView) : RecyclerView.ViewHolder(title)

    private inner class SubjectHolder(
        private val view: ItemLessonPlanClassBinding
    ) : RecyclerView.ViewHolder(view.root) {

        fun show(subject: AllClassData) {
            view.lblSubject.text = subject.subject_name
            view.lblStaff.text = subject.staff_name
            view.lblStaff.isVisible = !subject.staff_name.isNullOrBlank()
            view.lytProgress.showProgress(subject)
            view.root.setOnClickListener { onOpen(subject) }
        }
    }
}
