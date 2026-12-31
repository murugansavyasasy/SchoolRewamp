package com.vs.schoolmessenger.School.ExamReview.Adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.NameAndIds
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.School.ExamReview.Activity.numbersOf
import com.vs.schoolmessenger.School.LeaveRequests.showInitials
import com.vs.schoolmessenger.databinding.ItemAnalysisStudentBinding

/** The students of a section, to pick one. */
class AnalysisStudentAdapter(
    private val onPicked: (NameAndIds) -> Unit
) : RecyclerView.Adapter<AnalysisStudentAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemAnalysisStudentBinding) : RecyclerView.ViewHolder(binding.root)

    private var students = emptyList<NameAndIds>()
    private var pickedId: Int? = null

    @SuppressLint("NotifyDataSetChanged") // the list is loaded as a whole
    fun show(students: List<NameAndIds>) {
        this.students = students
        pickedId = null
        notifyDataSetChanged()
    }

    override fun getItemCount() = students.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemAnalysisStudentBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.binding.run {
        val student = students[position]
        lblInitials.showInitials(student.name)
        lblName.text = student.name
        lblNumbers.showOrHide(root.context.numbersOf(student))
        root.isSelected = student.id == pickedId
        root.setOnClickListener { pick(student) }
    }

    private fun pick(student: NameAndIds) {
        val before = pickedId
        pickedId = student.id
        students.forEachIndexed { index, other ->
            if (other.id == before || other.id == pickedId) notifyItemChanged(index)
        }
        onPicked(student)
    }
}
