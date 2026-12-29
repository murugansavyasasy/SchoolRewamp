package com.vs.schoolmessenger.Parent.InteractionWithStaff.Adapter

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.InteractionWithStaff.Model.Staff
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Assignment.Utils.TpPalette
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.InteractionWithStudent.ThreadBubble
import com.vs.schoolmessenger.School.InteractionWithStudent.showAsBubble
import com.vs.schoolmessenger.School.InteractionWithStudent.showInitials
import com.vs.schoolmessenger.School.InteractionWithStudent.timeAgo
import com.vs.schoolmessenger.databinding.InteractionWithStaffReportBinding

/** The teachers of the child, each in the colour of the subject. */
class InteractionWithStaffAdapter(private val onOpen: (Staff) -> Unit) :
    RecyclerView.Adapter<InteractionWithStaffAdapter.StaffHolder>() {

    private var staffs = emptyList<Staff>()

    @SuppressLint("NotifyDataSetChanged")
    fun show(staffs: List<Staff>) {
        this.staffs = staffs
        notifyDataSetChanged()
    }

    override fun getItemCount() = staffs.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = StaffHolder(
        InteractionWithStaffReportBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: StaffHolder, position: Int) = holder.bind(staffs[position])

    inner class StaffHolder(private val row: InteractionWithStaffReportBinding) : RecyclerView.ViewHolder(row.root) {

        init {
            row.lytTitle.stackOnLargeText()
            row.lblLastMessage.showAsBubble(ThreadBubble.QUESTION, corner = R.dimen.fourteen, point = R.dimen.three)
        }

        fun bind(staff: Staff) {
            val context = row.root.context
            val colours = TpPalette.subject(context, staff.subject_name)
            row.lblInitials.showInitials(staff.name, colours)
            row.lblStaff.text = staff.name
            row.lblSubject.text = staff.subject_name
            row.lblSubject.setTextColor(colours.first)
            row.lblTime.isVisible = !staff.last_msg_time.isNullOrBlank()
            row.lblTime.text = timeAgo(context, staff.last_msg_time)
            row.lblTime.setTextColor(
                ContextCompat.getColor(context, if (staff.hasUnread) R.color.sc_primary_strong else R.color.sc_ink_secondary)
            )
            row.lblUnread.isVisible = staff.hasUnread
            row.lblUnread.text = staff.unread_count
            row.lblUnread.contentDescription = "${staff.unread_count} ${context.getString(R.string.unread)}"
            row.lblLastMessage.text =
                staff.last_msg?.trim()?.ifEmpty { null } ?: context.getString(R.string.no_messages_yet)
            row.root.setOnClickListener { onOpen(staff) }
        }
    }
}
