package com.vs.schoolmessenger.School.NoticeBoard

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.CommonScreens.CommonFileData
import com.vs.schoolmessenger.CommonScreens.FilesViewActivity
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.databinding.ItemNoticeAttachmentBinding
import java.io.File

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
            if (pos > 0 && pos < items.size) open(items[pos])
        }
    }

    /** Photos / videos and uploaded files open in the common viewer; other picked files in an app that can show them. */
    private fun open(item: FileItem) {
        val uploaded = item.path.startsWith("http://") || item.path.startsWith("https://")
        val media = item.type == FileType.IMAGE || item.type == FileType.VIDEO
        if (uploaded || media) {
            val files = items.drop(1).filter { uploaded || it.type == FileType.IMAGE || it.type == FileType.VIDEO }
            Constant.commonFileList.clear()
            Constant.commonFileList.addAll(files.map { CommonFileData(type = it.type.name, path = it.path) })
            Constant.selectedFileIndex = files.indexOf(item).coerceAtLeast(0)
            context.startActivity(Intent(context, FilesViewActivity::class.java))
            return
        }
        val uri: Uri = if (item.path.startsWith("content://") || item.path.startsWith("file://")) {
            Uri.parse(item.path)
        } else {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", File(item.path))
        }
        val mime = context.contentResolver.getType(uri)
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(
                MimeTypeMap.getFileExtensionFromUrl(item.path).lowercase()
            ) ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW).setDataAndType(uri, mime)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        try {
            context.startActivity(Intent.createChooser(intent, null))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, context.getString(R.string.something_went_wrong_please_try_again_later), Toast.LENGTH_SHORT).show()
        }
    }
}
