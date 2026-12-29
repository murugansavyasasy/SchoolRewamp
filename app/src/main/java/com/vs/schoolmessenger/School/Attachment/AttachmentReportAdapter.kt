package com.vs.schoolmessenger.School.Attachment

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ExamMarks.ExamTimeTable.orDash
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Attachment.DataClass.AttachmentDataReport
import com.vs.schoolmessenger.School.Attachment.DataClass.files
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.databinding.ItemFilesHistoryBinding

/**
 * The files of the history, or those a child received. [onOptions] gets the button, to open the menu under it.
 * With [onRead] an unread file has a "New" sign, until it is opened.
 */
class AttachmentReportAdapter(
    private val onOpen: (AttachmentDataReport) -> Unit,
    private val onOptions: ((AttachmentDataReport, View) -> Unit)? = null,
    private val onRead: ((AttachmentDataReport) -> Unit)? = null
) : RecyclerView.Adapter<AttachmentReportAdapter.FileHolder>() {

    private var records = emptyList<AttachmentDataReport>()
    private var highlighted: AttachmentDataReport? = null

    @SuppressLint("NotifyDataSetChanged") // always a whole new list: another school or search
    fun show(list: List<AttachmentDataReport>) {
        records = list
        notifyDataSetChanged()
    }

    /** Gives [record] another background, null takes it away. */
    fun highlight(record: AttachmentDataReport?) {
        val changed = listOfNotNull(highlighted, record).map(records::indexOf)
        highlighted = record
        changed.filter { it >= 0 }.forEach(::notifyItemChanged)
    }

    override fun getItemCount() = records.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = FileHolder(
        ItemFilesHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: FileHolder, position: Int) = holder.bind(records[position])

    inner class FileHolder(private val card: ItemFilesHistoryBinding) : RecyclerView.ViewHolder(card.root) {

        init {
            card.lytPosted.stackOnLargeText()
            if (itemView.context.isLargeText) { // no room beside the title
                card.lytTop.removeView(card.lblNew)
                card.lytTexts.addView(card.lblNew, 0)
            }
        }

        fun bind(record: AttachmentDataReport) {
            card.showText(record)
            card.lblPostedOn.text = record.postedDay(itemView.context).orDash()
            val size = if (record.files.size == 1) R.dimen.one_thirty_two else R.dimen.eighty_eight
            card.showFiles(record, itemView.resources.getDimensionPixelSize(size)) { read(record) }

            card.imgOptions.isVisible = onOptions != null && (record.can_edit || record.can_delete)
            card.imgOptions.setOnClickListener { onOptions?.invoke(record, it) }
            card.lblNew.isVisible = onRead != null && record.is_unread
            card.root.isActivated = record === highlighted
            card.root.setOnClickListener {
                read(record)
                onOpen(record)
            }
        }

        private fun read(record: AttachmentDataReport) {
            if (onRead == null || !record.is_unread) return
            record.is_unread = false
            card.lblNew.isVisible = false
            onRead.invoke(record)
        }
    }
}
