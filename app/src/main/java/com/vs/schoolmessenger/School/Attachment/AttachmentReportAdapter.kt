package com.vs.schoolmessenger.School.Attachment

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Attachment.DataClass.AttachmentDataReport
import com.vs.schoolmessenger.School.Attachment.DataClass.files
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.databinding.ItemFilesHistoryBinding

/** The sent files of the history. [onOptions] gets the button, to open the menu under it. */
class AttachmentReportAdapter(
    private val onOpen: (AttachmentDataReport) -> Unit,
    private val onOptions: (AttachmentDataReport, View) -> Unit
) : RecyclerView.Adapter<AttachmentReportAdapter.FileHolder>() {

    private var records = emptyList<AttachmentDataReport>()

    @SuppressLint("NotifyDataSetChanged") // always a whole new list: another school or search
    fun show(list: List<AttachmentDataReport>) {
        records = list
        notifyDataSetChanged()
    }

    override fun getItemCount() = records.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = FileHolder(
        ItemFilesHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: FileHolder, position: Int) = holder.bind(records[position])

    inner class FileHolder(private val card: ItemFilesHistoryBinding) : RecyclerView.ViewHolder(card.root) {

        init {
            card.lytPosted.stackOnLargeText()
        }

        fun bind(record: AttachmentDataReport) {
            card.showText(record)
            card.lblPostedOn.text = record.postedDay(itemView.context)
            val size = if (record.files.size == 1) R.dimen.one_thirty_two else R.dimen.eighty_eight
            card.showFiles(record, itemView.resources.getDimensionPixelSize(size))

            card.imgOptions.isVisible = record.can_edit || record.can_delete
            card.imgOptions.setOnClickListener { onOptions(record, it) }
            card.root.setOnClickListener { onOpen(record) }
        }
    }
}
