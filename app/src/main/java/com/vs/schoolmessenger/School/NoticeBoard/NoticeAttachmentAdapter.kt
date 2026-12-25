package com.vs.schoolmessenger.School.NoticeBoard

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.databinding.ItemNoticeAttachmentBinding

/**
 * Notice compose attachments (Module 5 design): a row of 72dp tiles. [items] is Constant.selectedFiles, whose
 * item 0 is the "+" placeholder the upload code removes before sending, so position 0 is drawn as the "Add"
 * tile. Removing works like the shared ImagePickingAdapter (Constant.Remaining + 1).
 */
class NoticeAttachmentAdapter(
    private val context: Context,
    private val items: MutableList<FileItem>,
    private val onAdd: () -> Unit,
) : RecyclerView.Adapter<NoticeAttachmentAdapter.Holder>() {

    class Holder(val b: ItemNoticeAttachmentBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemNoticeAttachmentBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val b = holder.b
        val isAdd = position == 0
        b.lnrAddTile.visibility = if (isAdd) View.VISIBLE else View.GONE
        b.imgAttachmentRemove.visibility = if (isAdd) View.GONE else View.VISIBLE
        if (isAdd) {
            b.imgAttachment.visibility = View.GONE
            b.imgAttachmentType.visibility = View.GONE
            b.imgAttachmentPlay.visibility = View.GONE
            b.root.setOnClickListener(null)
            b.lnrAddTile.setOnClickListener { onAdd() }
            return
        }
        val item = items[position]
        NoticeBoardUi.bindFileTile(b.imgAttachment, b.imgAttachmentType, item.type, item.path)
        b.imgAttachmentPlay.visibility = if (item.type == FileType.VIDEO) View.VISIBLE else View.GONE
        b.imgAttachmentRemove.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos <= 0 || pos >= items.size) return@setOnClickListener
            Constant.Remaining += 1
            items.removeAt(pos)
            notifyItemRemoved(pos)
        }
        b.root.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos > 0 && pos < items.size) NoticeBoardUi.openFile(context, items.drop(1), items[pos])
        }
    }
}
