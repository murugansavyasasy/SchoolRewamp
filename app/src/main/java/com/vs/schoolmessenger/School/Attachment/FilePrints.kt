package com.vs.schoolmessenger.School.Attachment

import android.text.util.Linkify
import android.view.LayoutInflater
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.doOnLayout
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

/** One photo or video as wide as the box; more files as equal squares, as many in a row as fit. */
fun FlexboxLayout.showLargePrints(files: List<FileItem>, onOpen: (Int) -> Unit) {
    fun px(id: Int) = resources.getDimensionPixelSize(id)
    // the prints share the width of the box, which is known after the first layout
    doOnLayout {
        post {
            if (!isAttachedToWindow) return@post // the page was closed in the meantime
            val gap = px(R.dimen.twele) // after every print, see item_files_print
            val room = width - paddingStart - paddingEnd
            when (files.singleOrNull()?.type) {
                FileType.IMAGE, FileType.VIDEO -> {
                    val size = minOf(room - gap, px(R.dimen.four_hundred))
                    showPrints(files, size, size * 3 / 4, onOpen)
                }

                else -> showPrints(files, room / maxOf(2, room / px(R.dimen.one_fourty)) - gap, onOpen = onOpen)
            }
        }
    }
}

/** The web links in this text open in the browser. */
fun TextView.makeLinksTappable() {
    setLinkTextColor(ContextCompat.getColor(context, R.color.sc_primary_strong))
    Linkify.addLinks(this, Linkify.WEB_URLS)
}
