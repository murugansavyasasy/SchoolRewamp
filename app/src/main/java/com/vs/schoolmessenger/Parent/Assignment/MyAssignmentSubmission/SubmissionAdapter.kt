package com.vs.schoolmessenger.Parent.Assignment.MyAssignmentSubmission

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.Assignment.MySubmissionModel.SubmittedAssignment
import com.vs.schoolmessenger.Parent.Assignment.taskDay
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.LSRW.toFileItems
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Attachment.makeLinksTappable
import com.vs.schoolmessenger.School.Attachment.showPrints
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.databinding.ItemTaskSubmissionBinding

/** What the child sent for one task, which has the name [title] and the [subject]. */
class SubmissionAdapter(
    private val title: String?,
    private val subject: String?,
    private val onOpenFile: (SubmittedAssignment, List<FileItem>, Int) -> Unit,
    private val onEdit: (SubmittedAssignment) -> Unit,
    private val onDelete: (SubmittedAssignment) -> Unit
) : RecyclerView.Adapter<SubmissionAdapter.SubmissionHolder>() {

    private var submissions = emptyList<SubmittedAssignment>()

    @SuppressLint("NotifyDataSetChanged") // always a whole new list
    fun show(list: List<SubmittedAssignment>) {
        submissions = list
        notifyDataSetChanged()
    }

    override fun getItemCount() = submissions.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = SubmissionHolder(
        ItemTaskSubmissionBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: SubmissionHolder, position: Int) = holder.bind(submissions[position])

    inner class SubmissionHolder(private val row: ItemTaskSubmissionBinding) : RecyclerView.ViewHolder(row.root) {

        fun bind(submission: SubmittedAssignment) {
            val context = row.root.context
            row.lblTitle.showOrHide(title?.trim())
            row.lblSubject.showOrHide(subject?.trim())
            row.lblDescription.showOrHide(submission.description?.trim())
            row.lblDescription.makeLinksTappable()

            val files = submission.file_path.toFileItems()
            row.lytFiles.isVisible = files.isNotEmpty()
            val size = context.resources.getDimensionPixelSize(R.dimen.hundred_eight)
            row.lytFiles.showPrints(files, size, onOpen = { onOpenFile(submission, files, it) })

            row.lblSubmitted.text = context.taskDay(submission.submitted_on)
                ?.let { "${context.getString(R.string.submitted1)}: $it" }
            row.btnEdit.setOnClickListener { onEdit(submission) }
            row.btnDelete.setOnClickListener { onDelete(submission) }
        }
    }
}
