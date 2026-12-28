package com.vs.schoolmessenger.School.InteractionWithStudent

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.InteractionWithStudent.Model.StudentChatData
import com.vs.schoolmessenger.databinding.InteractionAboutBinding
import com.vs.schoolmessenger.databinding.InteractionStudentItemBinding

/** The classes whose students can ask this staff member. */
class InteractionWithStudentAdapter(private val onOpen: (StudentChatData) -> Unit) :
    RecyclerView.Adapter<InteractionWithStudentAdapter.ClassHolder>() {

    private var classes = emptyList<StudentChatData>()

    @SuppressLint("NotifyDataSetChanged")
    fun show(classes: List<StudentChatData>) {
        this.classes = classes
        notifyDataSetChanged()
    }

    override fun getItemCount() = classes.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ClassHolder(
        InteractionStudentItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: ClassHolder, position: Int) = holder.bind(classes[position])

    inner class ClassHolder(private val row: InteractionStudentItemBinding) : RecyclerView.ViewHolder(row.root) {

        init {
            row.lytTitle.stackOnLargeText()
            row.lblLastMessage.showAsBubble(ThreadBubble.QUESTION, corner = R.dimen.fourteen, point = R.dimen.four)
        }

        fun bind(item: StudentChatData) {
            val context = row.root.context
            val hasUnread = item.unread_count > 0
            row.lblInitials.showInitials(item.subject_name, item.section_id + item.subject_id)
            row.lblSubject.text = item.subject_name
            row.lblTime.isVisible = !item.last_msg_time.isNullOrBlank()
            row.lblTime.text = timeAgo(context, item.last_msg_time)
            row.lblTime.setTextColor(
                ContextCompat.getColor(context, if (hasUnread) R.color.sc_primary_strong else R.color.sc_ink_secondary)
            )
            row.lblClass.text = "${context.getString(R.string.Class_1)} - ${className(item.name, item.section_name)}"
            row.lblUnread.isVisible = hasUnread
            row.lblUnread.text = item.unread_count.toString()
            row.lblUnread.contentDescription = "${item.unread_count} ${context.getString(R.string.unread)}"
            row.lblLastMessage.text =
                item.last_msg?.trim()?.ifEmpty { null } ?: context.getString(R.string.no_messages_yet)
            row.root.setOnClickListener { onOpen(item) }
        }
    }
}

/** Under the classes: what a public and a private reply are. */
class InteractionAboutAdapter : RecyclerView.Adapter<InteractionAboutAdapter.AboutHolder>() {

    var isShown = true
        set(value) {
            if (field == value) return
            field = value
            if (value) notifyItemInserted(0) else notifyItemRemoved(0)
        }

    override fun getItemCount() = if (isShown) 1 else 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AboutHolder {
        val about = InteractionAboutBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        about.lytQuestion.showAsBubble(ThreadBubble.QUESTION, point = R.dimen.five)
        about.lytPublic.showAsBubble(ThreadBubble.PUBLIC, corner = R.dimen.sixteen, point = R.dimen.five)
        about.lytPrivate.showAsBubble(ThreadBubble.PRIVATE, corner = R.dimen.sixteen, point = R.dimen.five)
        about.linePrivate.isDashed = true
        return AboutHolder(about)
    }

    override fun onBindViewHolder(holder: AboutHolder, position: Int) = Unit // the same for every class

    class AboutHolder(about: InteractionAboutBinding) : RecyclerView.ViewHolder(about.root)
}
