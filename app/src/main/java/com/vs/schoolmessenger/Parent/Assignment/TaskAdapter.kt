package com.vs.schoolmessenger.Parent.Assignment

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.ColorRes
import androidx.core.content.ContextCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.Assignment.Model.ParentAssignmentData
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.LSRW.openLinksOnly
import com.vs.schoolmessenger.Parent.LSRW.toFileItems
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Attachment.makeLinksTappable
import com.vs.schoolmessenger.School.Attachment.showPrints
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.Utils.toLocalDate
import com.vs.schoolmessenger.databinding.ItemNoticeFileTagBinding
import com.vs.schoolmessenger.databinding.ItemTaskBinding

/** The tasks of the child, each with its first files and the days it runs. */
class TaskAdapter(
    private val onOpen: (ParentAssignmentData) -> Unit,
    private val onSubmissions: (ParentAssignmentData) -> Unit,
    private val onSubmit: (ParentAssignmentData) -> Unit
) : RecyclerView.Adapter<TaskAdapter.TaskHolder>() {

    private var tasks = emptyList<ParentAssignmentData>()
    private var highlighted: ParentAssignmentData? = null

    @SuppressLint("NotifyDataSetChanged") // always a whole new list: loaded or searched
    fun show(list: List<ParentAssignmentData>) {
        tasks = list
        notifyDataSetChanged()
    }

    /** Gives [task] another background, null takes it away. */
    fun highlight(task: ParentAssignmentData?) {
        val changed = listOfNotNull(highlighted, task)
        highlighted = task
        changed.forEach(::refresh)
    }

    fun refresh(task: ParentAssignmentData) {
        val index = tasks.indexOfFirst { it === task }
        if (index >= 0) notifyItemChanged(index)
    }

    override fun getItemCount() = tasks.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        TaskHolder(ItemTaskBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: TaskHolder, position: Int) = holder.bind(tasks[position])

    inner class TaskHolder(private val row: ItemTaskBinding) : RecyclerView.ViewHolder(row.root) {

        private val context = row.root.context

        init {
            row.lytButtons.stackOnLargeText()
        }

        fun bind(task: ParentAssignmentData) {
            row.lblTitle.text = task.title?.trim()
            row.lblNew.isVisible = task.is_unread
            row.lblSubject.showOrHide(context.joinWithLine(listOf(task.subject, task.category)))
            row.lblDescription.showOrHide(task.description?.trim())
            row.lblDescription.makeLinksTappable()
            row.lblDescription.openLinksOnly()
            showFiles(task)
            showDays(task)

            val colour = if (task === highlighted) R.color.sc_primary_soft else R.color.white
            row.lytTask.setBackgroundColor(ContextCompat.getColor(context, colour))
            row.lytTask.setOnClickListener { onOpen(task) }
            row.btnSubmissions.isVisible = task.submitted_count > 0
            row.btnSubmissions.setOnClickListener { onSubmissions(task) }
            row.btnSubmit.setOnClickListener { onSubmit(task) }
        }

        /** Three files, then "+2" for the rest. The page of the task has them all. */
        private fun showFiles(task: ParentAssignmentData) {
            val files = task.file_path.toFileItems()
            row.lytFiles.isVisible = files.isNotEmpty()
            val size = context.resources.getDimensionPixelSize(R.dimen.seventy_six)
            row.lytFiles.showPrints(files.take(SHOWN_FILES), size, onOpen = { onOpen(task) })
            val more = files.size - SHOWN_FILES
            if (more > 0) {
                ItemNoticeFileTagBinding.inflate(LayoutInflater.from(context), row.lytFiles, true)
                    .lblTag.text = context.getString(R.string.sc_leave_more_days, more.toString())
            }
        }

        private fun showDays(task: ParentAssignmentData) {
            val assigned = context.taskDay(task.created_date)
            val deadline = context.taskDay(task.end_date)
            row.lytDays.isVisible = assigned != null || deadline != null
            row.lblAssigned.text = assigned
            row.lblDeadline.text = deadline
            row.lytDeadline.isInvisible = deadline == null
            row.dotDeadline.isVisible = deadline != null
            row.lineDays.background = lineTo(
                if (deadline == null) R.color.sc_pt_dial_minor else R.color.one_view_waiting_text
            )
        }

        /** A line from the colour of the school to the colour [end], which is on the left in Arabic. */
        private fun lineTo(@ColorRes end: Int): GradientDrawable {
            val isRtl = context.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
            return GradientDrawable(
                if (isRtl) GradientDrawable.Orientation.RIGHT_LEFT else GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(
                    ContextCompat.getColor(context, R.color.sc_primary_strong), ContextCompat.getColor(context, end)
                )
            )
        }
    }

    private companion object {
        const val SHOWN_FILES = 3
    }
}

/** "28-05-2025 12:59:26 PM" as "28 May 2025". A text in another form stays as it is; null when there is none. */
fun Context.taskDay(date: String?): String? {
    val sent = date?.trim()?.takeIf { it.isNotEmpty() } ?: return null
    return sent.substringBefore(' ').toLocalDate(Constant.ddMMyyyy)
        ?.format("dd MMM yyyy", ScPickerSheet.localeOf(this)) ?: sent
}
