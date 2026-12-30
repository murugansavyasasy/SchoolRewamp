package com.vs.schoolmessenger.Parent.Noticeboard.Adapter

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.vs.schoolmessenger.Parent.Noticeboard.tag
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Event.eventLook
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.databinding.ItemNoticeFileBinding

/** The files of one notice as tiles: the photo itself, or the kind of file in its colour. */
class NoticeFileAdapter(
    private val files: List<FileItem>, private val onOpen: (FileItem) -> Unit
) : RecyclerView.Adapter<NoticeFileAdapter.FileHolder>() {

    override fun getItemCount() = files.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        FileHolder(ItemNoticeFileBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: FileHolder, position: Int) = holder.bind(files[position], number = position + 1)

    inner class FileHolder(private val tile: ItemNoticeFileBinding) : RecyclerView.ViewHolder(tile.root) {

        fun bind(file: FileItem, number: Int) {
            val context = tile.root.context
            val tag = file.type.tag
            val look = file.type.eventLook
            val name = context.getString(tag.name ?: look.label)
            val ink = ColorStateList.valueOf(ContextCompat.getColor(context, tag.ink))
            tile.lytTile.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, tag.fill))
            tile.lblName.isVisible = tag.name != null
            tile.lblName.text = name
            tile.lblName.setTextColor(ink)
            tile.lytSign.isVisible = tag.name == null
            tile.imgSign.setImageResource(look.icon)
            tile.imgSign.imageTintList = ink
            tile.lblSign.text = name
            tile.lblSign.setTextColor(ink)

            // the photo covers its sign once it is loaded
            val isPhoto = file.type == FileType.IMAGE
            tile.imgPhoto.isVisible = isPhoto
            if (isPhoto) Glide.with(tile.imgPhoto).load(file.path).into(tile.imgPhoto)

            tile.lytTile.contentDescription =
                listOf(context.getString(R.string.sc_nb_open_attachment, number), name).joinToString()
            tile.lytTile.setOnClickListener { onOpen(file) }
        }
    }
}
