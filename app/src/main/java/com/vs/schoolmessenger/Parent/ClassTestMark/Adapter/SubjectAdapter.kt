package com.vs.schoolmessenger.Parent.ClassTestMark.Adapter

import android.view.Gravity
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.DataClass.TestActivityData
import com.vs.schoolmessenger.Parent.ClassTestMark.DataClass.TestSubjectData
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ClassTestMark.plain
import com.vs.schoolmessenger.Parent.ClassTestMark.sessionName
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.ClassTestMark.toMark
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.databinding.ItemActivityBinding
import com.vs.schoolmessenger.databinding.ItemSubjectHeaderBinding

/** The subjects of an opened test. Their activities show at once and can be closed. */
class SubjectAdapter(private val subjects: List<TestSubjectData>) : RecyclerView.Adapter<SubjectAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemSubjectHeaderBinding) : RecyclerView.ViewHolder(binding.root)

    private val closedIds = mutableSetOf<String?>()

    override fun getItemCount() = subjects.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemSubjectHeaderBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.binding.run {
        val subject = subjects[position]
        val activities = subject.activities.orEmpty()
        val isOpen = subject.subjectId !in closedIds
        tvSubjectName.text = subject.subjectName
        tvActivityCount.text =
            root.resources.getQuantityString(R.plurals.sc_ct_activities, activities.size, activities.size)
        ivSubjectExpand.rotation = if (isOpen) ClassTestAdapter.OPEN_ROTATION else 0f
        activitiesContainer.removeAllViews()
        if (isOpen) activities.forEach { addActivity(it) }
        lytSubject.setOnClickListener {
            if (!closedIds.remove(subject.subjectId)) closedIds.add(subject.subjectId)
            notifyItemChanged(holder.bindingAdapterPosition)
        }
    }

    private fun ItemSubjectHeaderBinding.addActivity(activity: TestActivityData) {
        val context = root.context
        ItemActivityBinding.inflate(LayoutInflater.from(context), activitiesContainer, true).run {
            if (context.isLargeText) {
                lytActivity.stackOnLargeText()
                lytActivityMarks.stackOnLargeText()
                lytMaxMark.gravity = Gravity.START
                lytMinMark.gravity = Gravity.START
            }
            tvActivityName.text = activity.activityName
            tvWhen.showOrHide(
                context.joinWithLine(listOf(context.sessionName(activity.session), leftToRight(activity.examDate)))
            )
            tvSyllabus.showOrHide(activity.syllabus)
            tvMaxMark.text = activity.maxMark.toMark().plain()
            tvMinMark.text = activity.minMark.toMark().plain()
        }
    }
}
