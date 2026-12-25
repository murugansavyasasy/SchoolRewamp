package com.vs.schoolmessenger.School.Attachment

import android.view.LayoutInflater
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import com.google.android.flexbox.FlexboxLayout
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.NoticeBoard.NoticeBoardUi
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.Utils.FileType
import com.vs.schoolmessenger.databinding.ItemFilesPrintBinding

/** Fills the box with [files] as prints of [size] x [height] pixels; [onRemove] adds the red cross. */
fun FlexboxLayout.showPrints(
    files: List<FileItem>, size: Int, height: Int = size, onOpen: (Int) -> Unit, onRemove: ((Int) -> Unit)? = null
) {
    removeAllViews()
    files.forEachIndexed { i, file ->
        val print = ItemFilesPrintBinding.inflate(LayoutInflater.from(context), this, true)
        print.lytPrint.updateLayoutParams {
            width = size
            this.height = height
        }
        NoticeBoardUi.bindFileTile(print.imgFile, print.imgFileIcon, file.type, file.path)
        val hasPicture = print.imgFile.isVisible
        // the type is written under the icon, so documents use the plain file icon
        if (!hasPicture && file.type != FileType.AUDIO) print.imgFileIcon.setImageResource(R.drawable.ic_sc_file_text_duo)
        print.lytFileType.isVisible = !hasPicture
        print.lblFileType.text = file.type.name
        print.imgFilePlay.isVisible = file.type == FileType.VIDEO
        print.lytPrint.contentDescription = context.getString(R.string.sc_nb_open_attachment, i + 1)
        print.lytPrint.setOnClickListener { onOpen(i) }
        print.btnRemove.isVisible = onRemove != null
        print.btnRemove.setOnClickListener { onRemove?.invoke(i) }
    }
}
