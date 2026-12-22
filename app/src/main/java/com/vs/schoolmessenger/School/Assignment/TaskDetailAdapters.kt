package com.vs.schoolmessenger.School.Assignment

import android.graphics.drawable.GradientDrawable
import android.text.format.Formatter
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Assignment.Model.StudentSubmission
import com.vs.schoolmessenger.School.Assignment.Utils.TpPalette
import com.vs.schoolmessenger.School.Homework.HomeWorkReportModel.FilePath
import com.vs.schoolmessenger.Utils.Constant
import java.net.HttpURLConnection
import java.net.URL

/** Task detail attachment tiles (tp_attachment_tile): type badge, file name from the URL, size from a HEAD request. */
class TpAttachmentAdapter(
    private val files: List<FilePath>,
    private val onOpen: (Int) -> Unit
) : RecyclerView.Adapter<TpAttachmentAdapter.Holder>() {

    // Sizes already fetched (url -> text, "" when the server sends no length), so rebinding makes no new request.
    private val sizes = HashMap<String, String>()

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val type: TextView = view.findViewById(R.id.lblAttachType)
        val name: TextView = view.findViewById(R.id.lblAttachName)
        val size: TextView = view.findViewById(R.id.lblAttachSize)
        val tile: View = view.findViewById(R.id.lnrAttachTile)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.tp_attachment_tile, parent, false)
    )

    override fun getItemCount() = files.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val file = files[position]
        val ctx = holder.itemView.context
        holder.type.text = typeLabel(ctx, file.type)
        holder.name.text = file.url.substringAfterLast("/")
        holder.tile.setOnClickListener { onOpen(holder.bindingAdapterPosition) }
        holder.size.tag = file.url
        val known = sizes[file.url]
        if (known != null) {
            showSize(holder.size, known)
            return
        }
        holder.size.text = ""
        Thread {
            val text = try {
                val connection = URL(file.url).openConnection() as HttpURLConnection
                connection.requestMethod = Constant.HEAD
                val bytes = connection.contentLengthLong
                connection.disconnect()
                if (bytes > 0) Formatter.formatShortFileSize(ctx, bytes) else ""
            } catch (e: Exception) {
                ""
            }
            holder.size.post {
                sizes[file.url] = text
                if (holder.size.tag == file.url) showSize(holder.size, text)
            }
        }.start()
    }

    private fun showSize(view: TextView, text: String) {
        view.text = text
        view.visibility = if (text.isEmpty()) View.INVISIBLE else View.VISIBLE
    }

    // Same type labels the old attachment list used.
    private fun typeLabel(ctx: android.content.Context, type: String?): String =
        when (type.orEmpty().uppercase()) {
            Constant.IMAGE -> ctx.getString(R.string.img)
            Constant.VIDEO -> ctx.getString(R.string.vid)
            Constant.PDF -> ctx.getString(R.string.pdf)
            Constant.DOC, Constant.DOCX -> ctx.getString(R.string.docx)
            Constant.TXT -> ctx.getString(R.string.txt)
            Constant.PPT, Constant.PPTX -> ctx.getString(R.string.pptx)
            Constant.EXCEL -> ctx.getString(R.string.exc)
            Constant.AUDIO -> ctx.getString(R.string.aud)
            else -> type.orEmpty().uppercase()
        }
}

/** Task detail student rows (tp_submission_row). Items are (student, place in the full list for the avatar colour). */
class TpSubmissionAdapter(
    private val dueDate: String?,
    private val onClick: (StudentSubmission) -> Unit
) : RecyclerView.Adapter<TpSubmissionAdapter.Holder>() {

    private var items: List<Pair<StudentSubmission, Int>> = emptyList()

    fun submit(list: List<Pair<StudentSubmission, Int>>) {
        items = list
        notifyDataSetChanged()
    }

    class Holder(view: View) : RecyclerView.ViewHolder(view) {
        val avatar: TextView = view.findViewById(R.id.lblRowAvatar)
        val name: TextView = view.findViewById(R.id.lblRowName)
        val klass: TextView = view.findViewById(R.id.lblRowClass)
        val date: TextView = view.findViewById(R.id.lblRowDate)
        val status: View = view.findViewById(R.id.lnrRowStatus)
        val statusIcon: ImageView = view.findViewById(R.id.imgRowStatus)
        val statusText: TextView = view.findViewById(R.id.lblRowStatus)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.tp_submission_row, parent, false)
    )

    override fun getItemCount() = items.size

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val (student, slot) = items[position]
        val ctx = holder.itemView.context
        val name = student.student_name.orEmpty().trim()

        holder.avatar.text = name.firstOrNull()?.uppercase() ?: "?"
        val (fg, bg) = TpPalette.avatarAt(ctx, slot)
        holder.avatar.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(bg)
        }
        holder.avatar.setTextColor(fg)

        holder.name.text = name
        holder.klass.text = listOf(student.standard, student.section)
            .mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }.joinToString(" - ")

        val submitted = student.submit_status.equals(Constant.SUBMITTED, true)
        if (submitted) {
            val on = student.submissions_details.firstOrNull()?.submitted_on
            holder.date.text = ctx.getString(R.string.sc_tp_submitted_on, Constant.convertSubmittedDateAssignment(on))
            holder.status.setBackgroundResource(R.drawable.sc_tp_pill_done)
            holder.statusIcon.setImageResource(R.drawable.ic_sc_tp_check)
            holder.statusIcon.setColorFilter(ContextCompat.getColor(ctx, R.color.sc_tp_success))
            holder.statusText.text = ctx.getString(R.string.submitted)
            holder.statusText.setTextColor(ContextCompat.getColor(ctx, R.color.sc_tp_success))
        } else {
            // Due = the task's end date from the report item (the deadline shown on the card).
            holder.date.text = ctx.getString(R.string.sc_tp_due_on, Constant.convertToReadableDate1(dueDate.orEmpty()))
            holder.status.setBackgroundResource(R.drawable.sc_tp_pill_pending)
            holder.statusIcon.setImageResource(R.drawable.ic_sc_tp_hourglass)
            holder.statusIcon.setColorFilter(ContextCompat.getColor(ctx, R.color.sc_tp_pending))
            holder.statusText.text = ctx.getString(R.string.pending)
            holder.statusText.setTextColor(ContextCompat.getColor(ctx, R.color.sc_tp_pending))
        }
        holder.itemView.isClickable = submitted
        holder.itemView.setOnClickListener(if (submitted) View.OnClickListener { onClick(student) } else null)
    }
}
