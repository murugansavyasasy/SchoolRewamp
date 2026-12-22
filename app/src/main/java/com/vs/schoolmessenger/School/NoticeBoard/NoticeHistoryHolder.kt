package com.vs.schoolmessenger.School.NoticeBoard

import android.view.View
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.School.NoticeBoard.Model.NoticeStaffData
import com.vs.schoolmessenger.databinding.ItemNoticeHistoryBinding

/**
 * Notice board history card (Module 5 design), used by SchoolNoticeBoardAdapter when schoolHistory = true.
 * Day heading, time, title, description and files all come from NoticeStaffData (notice-board report API):
 * created_on is "dd-MM-yyyy hh:mm a".
 */
class NoticeHistoryHolder(private val b: ItemNoticeHistoryBinding) : RecyclerView.ViewHolder(b.root) {

    fun bind(
        item: NoticeStaffData,
        previous: NoticeStaffData?,
        listener: NoticeBoardClickListener,
        isParentNoticeBoard: Boolean
    ) {
        val dayKey = item.created_on.orEmpty().substringBefore(' ')
        val day = NoticeBoardUi.parseCreatedOn(item.created_on)
        val firstOfDay = previous == null || previous.created_on.orEmpty().substringBefore(' ') != dayKey
        b.lblNoticeDay.visibility = if (firstOfDay && day != null) View.VISIBLE else View.GONE
        b.lblNoticeDay.text = day?.let { NoticeBoardUi.monthDay(it) }.orEmpty()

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

        b.cardNotice.setOnClickListener {
            SchoolNoticeBoardAdapter.openNoticePreview(b.root.context, item, isParentNoticeBoard)
        }
    }
}
