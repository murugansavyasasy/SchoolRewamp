package com.vs.schoolmessenger.School.QuizExam.Adapter.SubmitReport

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Assignment.Utils.TpPalette
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.LessonPlan.filledIn
import com.vs.schoolmessenger.School.QuizExam.Model.QuizSubmissionList.GetQuizSubmissionListData
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.databinding.QuizSubmitReportItemBinding

/** [onOpen] is only called for a student who has submitted the quiz. */
class QuizSubmitReportAdapter(
    private val onOpen: (GetQuizSubmissionListData) -> Unit
) : RecyclerView.Adapter<QuizSubmitReportAdapter.StudentHolder>() {

    private var students = emptyList<IndexedValue<GetQuizSubmissionListData>>()

    /** The index is the place in the whole list, so that a student keeps the colour while searching. */
    @SuppressLint("NotifyDataSetChanged") // another list after each search
    fun show(students: List<IndexedValue<GetQuizSubmissionListData>>) {
        this.students = students
        notifyDataSetChanged()
    }

    override fun getItemCount() = students.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = StudentHolder(
        QuizSubmitReportItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: StudentHolder, position: Int) = holder.bind(students[position])

    inner class StudentHolder(private val view: QuizSubmitReportItemBinding) : RecyclerView.ViewHolder(view.root) {

        init {
            view.lytStudent.stackOnLargeText()
        }

        fun bind(item: IndexedValue<GetQuizSubmissionListData>) {
            val (index, student) = item
            val context = view.root.context
            val (textColor, circleColor) = TpPalette.avatarAt(context, index)
            view.lblInitials.text = Constant.getNameInitials(student.student_name.orEmpty())
            view.lblInitials.setTextColor(textColor)
            view.lblInitials.backgroundTintList = ColorStateList.valueOf(circleColor)

            view.lblName.text = student.student_name
            val className = listOfNotNull(filledIn(student.standard), filledIn(student.section)).joinToString("-")
            view.lblClass.text = "${context.getString(R.string.Class_)}: $className"
            view.lblClass.isVisible = className.isNotEmpty()

            val submittedOn = filledIn(student.submitted_on).takeIf { student.is_submit }
            view.lblSubmittedOn.text = submittedOn?.let(Constant::convertDateFormatType)
            view.lblSubmittedOn.isVisible = submittedOn != null
            showStatus(student.is_submit)

            view.root.setOnClickListener { onOpen(student) }
            view.root.isClickable = student.is_submit
        }

        private fun showStatus(isSubmitted: Boolean) = with(view.lblStatus) {
            val color = if (isSubmitted) R.color.sc_success else R.color.sc_tp_pending
            setText(if (isSubmitted) R.string.submitted else R.string.pending)
            setTextColor(ContextCompat.getColor(context, color))
            setBackgroundResource(if (isSubmitted) R.drawable.sc_tp_pill_done else R.drawable.sc_tp_pill_pending)
            showStartIcon(
                if (isSubmitted) R.drawable.ic_sc_check_bold else R.drawable.ic_sc_tp_hourglass, color, R.dimen.fourteen
            )
        }
    }
}
