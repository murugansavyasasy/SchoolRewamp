package com.vs.schoolmessenger.School.Homework

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.HomeWorkReportModel.HomeWorkReportData
import com.vs.schoolmessenger.databinding.ItemHomeworkHistoryBinding

/** The homework of one section on one day. [onOptions] gets the button, to open the menu under it. */
class HomeWorkReportAdapter(
    private val onOpen: (HomeWorkReportData) -> Unit,
    private val onOptions: (HomeWorkReportData, View) -> Unit
) : RecyclerView.Adapter<HomeWorkReportAdapter.HomeworkHolder>() {

    private var homeworks = emptyList<HomeWorkReportData>()

    @SuppressLint("NotifyDataSetChanged") // always a whole new list: another day, class or search
    fun show(list: List<HomeWorkReportData>) {
        homeworks = list
        notifyDataSetChanged()
    }

    override fun getItemCount() = homeworks.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = HomeworkHolder(
        ItemHomeworkHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: HomeworkHolder, position: Int) = holder.bind(homeworks[position])

    inner class HomeworkHolder(private val row: ItemHomeworkHistoryBinding) : RecyclerView.ViewHolder(row.root) {

        fun bind(homework: HomeWorkReportData) {
            row.lblSubject.showText(homework.subject_name)
            row.lblTitle.showText(homework.title)
            row.lblDescription.showText(homework.description)
            row.lblSentBy.showText(homework.sent_by)
            row.lblCreatedOn.showText(homework.created_on)

            // Gson leaves a list that the API did not send as null
            val files = (homework.file_path as List<*>?).orEmpty().size
            row.lblAttachments.isVisible = files > 0
            row.lblAttachments.text = itemView.resources.getQuantityString(R.plurals.sc_hw_n_attachments, files, files)

            row.imgOptions.isVisible = homework.can_edit || homework.can_delete
            row.imgOptions.setOnClickListener { onOptions(homework, it) }
            row.cardHomework.setOnClickListener { onOpen(homework) }
        }

        private fun TextView.showText(value: String?) {
            text = value?.trim()
            isVisible = !text.isNullOrBlank()
        }
    }
}
