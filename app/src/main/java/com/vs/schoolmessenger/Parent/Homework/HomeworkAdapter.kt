package com.vs.schoolmessenger.Parent.Homework

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.Homework.HomeWorkModelClass.GetHomeworkDetails
import com.vs.schoolmessenger.Parent.Homework.HomeWorkModelClass.files
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.showHomework
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.databinding.ItemHomeworkHistoryBinding

/** The homework of the child on one day. */
class HomeworkAdapter(private val onOpen: (GetHomeworkDetails) -> Unit) :
    RecyclerView.Adapter<HomeworkAdapter.HomeworkHolder>() {

    private var homeworks = emptyList<GetHomeworkDetails>()
    private var highlighted: GetHomeworkDetails? = null

    @SuppressLint("NotifyDataSetChanged") // always a whole new list: another day or search
    fun show(list: List<GetHomeworkDetails>) {
        homeworks = list
        notifyDataSetChanged()
    }

    /** Gives [homework] another background, null takes it away. */
    fun highlight(homework: GetHomeworkDetails?) {
        val changed = listOfNotNull(highlighted, homework).map(homeworks::indexOf)
        highlighted = homework
        changed.filter { it >= 0 }.forEach(::notifyItemChanged)
    }

    override fun getItemCount() = homeworks.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = HomeworkHolder(
        ItemHomeworkHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: HomeworkHolder, position: Int) = holder.bind(homeworks[position])

    inner class HomeworkHolder(private val page: ItemHomeworkHistoryBinding) : RecyclerView.ViewHolder(page.root) {

        init {
            page.lytSubject.stackOnLargeText()
        }

        fun bind(homework: GetHomeworkDetails) {
            page.showHomework(homework, homework.files.size)
            page.lblNew.isVisible = homework.is_unread
            page.lblStatus.isVisible = homework.is_completed || !homework.is_unread
            val colour = if (homework === highlighted) R.color.sc_primary_soft else R.color.white
            page.cardHomework.setCardBackgroundColor(ContextCompat.getColor(itemView.context, colour))
            page.cardHomework.setOnClickListener { onOpen(homework) }
        }
    }
}

/** The page of [homework], with a ticked or an empty box. */
fun ItemHomeworkHistoryBinding.showHomework(homework: GetHomeworkDetails, files: Int) {
    showHomework(
        homework.subject_name, homework.title, homework.description, homework.sent_by, homework.created_on, files
    )
    if (!lblSubject.isVisible) lblSubject.isInvisible = true // its room keeps the status at the end
    lblStatus.isVisible = true
    lblStatus.isChecked = homework.is_completed
    lblStatus.setText(if (homework.is_completed) R.string.completed else R.string.pending)
}
