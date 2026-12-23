package com.vs.schoolmessenger.School.NoticeBoard

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.School.NoticeBoard.Model.NoticeStaffData
import com.vs.schoolmessenger.databinding.ItemNoticeHistoryBinding

/**
 * Notice board history row (Module 5 design), used by SchoolNoticeBoardAdapter when schoolHistory = true.
 * Day, time, title, description and files all come from NoticeStaffData (notice-board report API):
 * created_on is "dd-MM-yyyy hh:mm a".
 */
class NoticeHistoryHolder(private val b: ItemNoticeHistoryBinding) : RecyclerView.ViewHolder(b.root) {

    /** Read by NoticeStickyDay, which shows the date once per day and keeps it in view. */
    var dayKey = ""
        private set
    val dateColumn get() = b.lnrNoticeDay
    val dateTop get() = b.lnrDayRow.top + b.lnrNoticeDay.top

    fun bind(
        item: NoticeStaffData,
        previous: NoticeStaffData?,
        listener: NoticeBoardClickListener
    ) {
        dayKey = item.created_on.orEmpty().substringBefore(' ')
        val day = NoticeBoardUi.parseCreatedOn(item.created_on)
        b.lblNoticeDay.text = day?.let { NoticeBoardUi.dayNumber(it) }.orEmpty()
        b.lblNoticeDay.contentDescription = day?.let { NoticeBoardUi.monthDay(it) }
        b.lblNoticeMonth.text = day?.let { NoticeBoardUi.monthName(it) }.orEmpty()

        val sameDay = previous != null && previous.created_on.orEmpty().substringBefore(' ') == dayKey
        b.vwDayLine.visibility = if (previous != null && !sameDay) View.VISIBLE else View.GONE
        b.vwNoticeLine.visibility = if (sameDay) View.VISIBLE else View.GONE

        b.lblNoticeTitle.text = item.title
        b.lblNoticeTime.text = item.created_on.orEmpty().substringAfter(' ', "").trim()
        b.lblNoticeDesc.text = item.description
        b.lblNoticeDesc.visibility = if (item.description.isNullOrBlank()) View.GONE else View.VISIBLE

        b.imgNoticeOptions.visibility = if (item.can_edit || item.can_delete) View.VISIBLE else View.GONE
        b.imgNoticeOptions.setOnClickListener { listener.onClickListener(item, it, bindingAdapterPosition) }

        // Up to two files, then "+N" for the rest
        val files = item.file_path.orEmpty()
        b.lnrNoticeFiles.visibility = if (files.isEmpty()) View.GONE else View.VISIBLE
        listOf(
            Triple(b.frmFile1, b.imgFile1, b.imgFileIcon1),
            Triple(b.frmFile2, b.imgFile2, b.imgFileIcon2)
        ).forEachIndexed { i, (frame, thumb, icon) ->
            val file = files.getOrNull(i)
            frame.visibility = if (file == null) View.GONE else View.VISIBLE
            if (file != null) NoticeBoardUi.bindFileTile(thumb, icon, NoticeBoardUi.fileType(file.type), file.url)
        }
        val more = files.size - 2
        b.lblFileMore.visibility = if (more > 0) View.VISIBLE else View.GONE
        b.lblFileMore.text = if (more > 0) "+$more" else ""

        b.cardNotice.setOnClickListener { NoticeDetail.open(b.root.context, item) }
    }
}
