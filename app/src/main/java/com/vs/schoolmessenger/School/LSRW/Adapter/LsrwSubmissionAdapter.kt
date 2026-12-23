package com.vs.schoolmessenger.School.LSRW.Adapter

import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Assignment.Utils.TpPalette
import com.vs.schoolmessenger.School.LSRW.SubmissionStudentListModel.StudentSubmissionLsrw
import com.vs.schoolmessenger.School.LSRW.Utils.LsrwTaskRow
import com.vs.schoolmessenger.Utils.Constant

/**
 * LSRW task detail student rows (row layout shared with the Tasks detail: tp_submission_row).
 * Items are (student of submission-list, place in the full list for the avatar colour).
 */
class LsrwSubmissionAdapter(
    private val dueDate: String?, // the task's submission_date, already readable; null when the API has none
    private val onOpen: (StudentSubmissionLsrw) -> Unit
) : RecyclerView.Adapter<LsrwSubmissionAdapter.Holder>() {

    companion object {
        fun isSubmitted(s: StudentSubmissionLsrw) = s.submit_status.equals(Constant.SUBMITTED, true)

        // Declared non-null in the model, but the API can leave them out
        fun nameOf(s: StudentSubmissionLsrw): String = (s.student_name as String?)?.trim().orEmpty()
        fun classOf(s: StudentSubmissionLsrw): String = listOf<String?>(s.standard, s.section)
            .mapNotNull { it?.trim()?.takeIf(String::isNotEmpty) }.joinToString(" - ")
    }

    private var items: List<Pair<StudentSubmissionLsrw, Int>> = emptyList()

    fun submit(list: List<Pair<StudentSubmissionLsrw, Int>>) {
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

    override fun getItemCount() = items.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
        LayoutInflater.from(parent.context).inflate(R.layout.tp_submission_row, parent, false)
    )

    override fun onBindViewHolder(holder: Holder, position: Int) {
        val (student, slot) = items[position]
        val ctx = holder.itemView.context
        val name = nameOf(student)

        // Design: solid avatar with a white initial
        holder.avatar.text = name.firstOrNull()?.uppercase() ?: "-"
        holder.avatar.setTextColor(ContextCompat.getColor(ctx, R.color.white))
        holder.avatar.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(TpPalette.avatarAt(ctx, slot).first)
        }
        holder.name.text = name
        holder.klass.text = classOf(student)

        val submitted = isSubmitted(student)
        val submittedOn = (student.submitted_date as String?).orEmpty()
        val date = when {
            submitted && submittedOn.isNotBlank() -> LsrwTaskRow.submittedOn(ctx, submittedOn)
            !submitted && dueDate != null -> ctx.getString(R.string.sc_tp_due_on, dueDate)
            else -> null
        }
        holder.date.text = date
        holder.date.visibility = if (date == null) View.GONE else View.VISIBLE

        val color = ContextCompat.getColor(ctx, if (submitted) R.color.sc_tp_success else R.color.sc_tp_pending)
        holder.status.setBackgroundResource(if (submitted) R.drawable.sc_tp_pill_done else R.drawable.sc_tp_pill_pending)
        holder.statusIcon.setImageResource(if (submitted) R.drawable.ic_sc_tp_check else R.drawable.ic_sc_tp_hourglass)
        holder.statusIcon.setColorFilter(color)
        holder.statusText.text = ctx.getString(if (submitted) R.string.submitted else R.string.pending)
        holder.statusText.setTextColor(color)

        holder.itemView.setOnClickListener(if (submitted) View.OnClickListener { onOpen(student) } else null)
        holder.itemView.isClickable = submitted
    }
}
