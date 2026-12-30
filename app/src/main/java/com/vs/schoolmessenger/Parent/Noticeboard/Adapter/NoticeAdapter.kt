package com.vs.schoolmessenger.Parent.Noticeboard.Adapter

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.util.TypedValue
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.Noticeboard.dayText
import com.vs.schoolmessenger.Parent.Noticeboard.files
import com.vs.schoolmessenger.Parent.Noticeboard.postedTime
import com.vs.schoolmessenger.Parent.Noticeboard.tag
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Event.eventLook
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.NoticeBoard.Model.NoticeStaffData
import com.vs.schoolmessenger.Utils.FileItem
import com.vs.schoolmessenger.databinding.ItemNoticeBinding
import com.vs.schoolmessenger.databinding.ItemNoticeFileTagBinding

/** The notices of the school, each with its first files. A tap opens the notice. */
class NoticeAdapter(
    private val onOpen: (NoticeStaffData) -> Unit
) : RecyclerView.Adapter<NoticeAdapter.NoticeHolder>() {

    private var notices = emptyList<NoticeStaffData>()
    private var highlighted: NoticeStaffData? = null

    @SuppressLint("NotifyDataSetChanged") // always a whole new list: loaded or searched
    fun show(list: List<NoticeStaffData>) {
        notices = list
        notifyDataSetChanged()
    }

    /** Gives [notice] another background, null takes it away. */
    fun highlight(notice: NoticeStaffData?) {
        val changed = listOfNotNull(highlighted, notice)
        highlighted = notice
        changed.map { item -> notices.indexOfFirst { it === item } }.filter { it >= 0 }.forEach(::notifyItemChanged)
    }

    override fun getItemCount() = notices.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        NoticeHolder(ItemNoticeBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: NoticeHolder, position: Int) = holder.bind(notices[position])

    inner class NoticeHolder(private val row: ItemNoticeBinding) : RecyclerView.ViewHolder(row.root) {

        private val context = row.root.context

        init {
            if (context.isLargeText) {
                row.lblTitle.setTextSize(TypedValue.COMPLEX_UNIT_PX, context.resources.getDimension(R.dimen.twenty_sp))
            }
        }

        fun bind(notice: NoticeStaffData) {
            row.lblDay.showOrHide(notice.dayText(context))
            row.lblTitle.showOrHide((notice.title as String?)?.trim())
            row.lblDescription.showOrHide((notice.description as String?)?.trim())
            row.lblTime.text = notice.postedTime
            showFiles(notice.files)

            val colour = if (notice === highlighted) R.color.sc_primary_soft else R.color.white
            row.lytNotice.setBackgroundColor(ContextCompat.getColor(context, colour))
            row.lytNotice.setOnClickListener { onOpen(notice) }
        }

        /** Two files, then "+3" for the rest. */
        private fun showFiles(files: List<FileItem>) {
            row.lytFiles.isVisible = files.isNotEmpty()
            row.lytFiles.removeAllViews()
            files.take(SHOWN_FILES).forEach(::addFile)
            val more = files.size - SHOWN_FILES
            if (more > 0) newTag().lblTag.text = context.getString(R.string.sc_leave_more_days, more.toString())
        }

        private fun addFile(file: FileItem) {
            val tag = file.type.tag
            val look = file.type.eventLook
            val ink = ContextCompat.getColor(context, tag.ink)
            val view = newTag()
            view.root.backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, tag.fill))
            view.lblTag.isVisible = tag.name != null
            view.imgTag.isVisible = tag.name == null
            if (tag.name == null) {
                view.imgTag.setImageResource(look.icon)
                view.imgTag.imageTintList = ColorStateList.valueOf(ink)
                view.imgTag.contentDescription = context.getString(look.label)
            } else {
                view.lblTag.setText(tag.name)
                view.lblTag.setTextColor(ink)
            }
        }

        private fun newTag() = ItemNoticeFileTagBinding.inflate(LayoutInflater.from(context), row.lytFiles, true)
    }

    private companion object {
        const val SHOWN_FILES = 2
    }
}
