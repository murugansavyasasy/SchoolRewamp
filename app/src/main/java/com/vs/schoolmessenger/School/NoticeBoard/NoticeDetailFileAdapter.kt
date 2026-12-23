package com.vs.schoolmessenger.School.NoticeBoard

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.Noticeboard.FilePath
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.databinding.ItemNoticeDetailFileBinding

/** Attachments on the notice detail (file_path from the API). One photo / video alone fills the page width. */
class NoticeDetailFileAdapter(
    private val files: List<FilePath>,
    private val onOpen: (Int) -> Unit
) : RecyclerView.Adapter<NoticeDetailFileAdapter.Holder>() {

    val singleMedia = files.size == 1 && isMedia(NoticeBoardUi.fileType(files[0].type))

    class Holder(val b: ItemNoticeDetailFileBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Holder {
        val b = ItemNoticeDetailFileBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        if (singleMedia) {
            b.root.updateLayoutParams { height = parent.resources.getDimensionPixelSize(R.dimen.two_hundred_four) }
        }
        return Holder(b)
    }

    override fun getItemCount() = files.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val file = files[position]
        val type = NoticeBoardUi.fileType(file.type)
        val b = holder.b
        NoticeBoardUi.bindFileTile(b.imgFile, b.imgFileIcon, type, file.url)
        // The type is written under the icon, so documents use the plain file icon (the shared one has "DOC" in it)
        if (!isMedia(type) && type != FileType.AUDIO) b.imgFileIcon.setImageResource(R.drawable.ic_sc_file_text_duo)
        b.lnrFileType.isVisible = !isMedia(type)
        b.lblFileType.text = file.type.uppercase()
        b.imgFilePlay.isVisible = type == FileType.VIDEO
        b.root.contentDescription = b.root.context.getString(R.string.sc_nb_open_attachment, position + 1)
        b.root.setOnClickListener { onOpen(holder.bindingAdapterPosition) }
    }

    private fun isMedia(type: FileType) = type == FileType.IMAGE || type == FileType.VIDEO
}
