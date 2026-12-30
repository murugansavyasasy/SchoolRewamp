package com.vs.schoolmessenger.Parent.PTM.Adapter

import android.annotation.SuppressLint
import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.text.buildSpannedString
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.PTM.DataClass.MeetingItem
import com.vs.schoolmessenger.Parent.PTM.MeetingMode
import com.vs.schoolmessenger.Parent.PTM.inInk
import com.vs.schoolmessenger.Parent.PTM.largeTime
import com.vs.schoolmessenger.Parent.PTM.showMode
import com.vs.schoolmessenger.Parent.PTM.staffAndSubjects
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.toLocalDate
import com.vs.schoolmessenger.databinding.HistoryMeetingItemBinding

/** The booked meetings in groups, each with its heading. */
class MeetingHistoryAdapter(private val onCancel: (MeetingItem) -> Unit, private val onContact: (MeetingItem) -> Unit) :
    RecyclerView.Adapter<MeetingHistoryAdapter.MeetingHolder>() {

    /** [heading] is only there for the first meeting of a group. */
    private class Row(@StringRes val heading: Int?, val meeting: MeetingItem)

    private var rows = emptyList<Row>()

    @SuppressLint("NotifyDataSetChanged") // the headings move with the search
    fun show(groups: List<Pair<Int, List<MeetingItem>>>) {
        rows = groups.flatMap { (heading, meetings) ->
            meetings.mapIndexed { index, meeting -> Row(heading.takeIf { index == 0 }, meeting) }
        }
        notifyDataSetChanged()
    }

    override fun getItemCount() = rows.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        MeetingHolder(HistoryMeetingItemBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: MeetingHolder, position: Int) {
        val row = rows[position]
        holder.show(row.meeting, row.heading)
        holder.item.btnCancel.setOnClickListener { onCancel(row.meeting) }
        holder.item.btnContact.setOnClickListener { onContact(row.meeting) }
    }

    class MeetingHolder(val item: HistoryMeetingItemBinding) : RecyclerView.ViewHolder(item.root) {

        private val context: Context get() = itemView.context

        init {
            item.lytTitle.stackOnLargeText()
            item.lytTime.stackOnLargeText()
            item.lytWhen.stackOnLargeText()
        }

        fun show(meeting: MeetingItem, @StringRes heading: Int?) {
            val isCompleted = meeting.status.equals("Completed", ignoreCase = true)
            item.tvHeading.isVisible = heading != null
            heading?.let(item.tvHeading::setText)
            item.tvPurpose.text = meeting.purpose
            showStatus(meeting, isCompleted)
            item.tvStaff.text = context.staffAndSubjects(meeting.staff_name, meeting.subject_name)
            showTime(meeting)
            item.tvMode.showMode(meeting.mode)
            showDate(meeting.date)
            showActions(meeting, isCompleted)
        }

        private fun showStatus(meeting: MeetingItem, isCompleted: Boolean) {
            val isCancelled = meeting.is_cancelled_by_staff
            val (color, back) = when {
                isCancelled -> R.color.sc_danger to R.color.sc_danger_soft
                isCompleted -> R.color.sc_success to R.color.sc_success_soft
                else -> R.color.sc_primary_strong to R.color.sc_primary_soft
            }
            item.tvStatus.text = if (isCancelled) context.getString(R.string.cancelled) else meeting.status
            item.tvStatus.isVisible = !item.tvStatus.text.isNullOrBlank()
            item.tvStatus.setTextColor(ContextCompat.getColor(context, color))
            item.tvStatus.backgroundTintList =
                ColorStateList.valueOf(ContextCompat.getColor(context, back))
            when {
                isCancelled -> item.tvStatus.showStartIcon(R.drawable.ic_sc_x_bold, color, R.dimen.eleven)
                isCompleted -> item.tvStatus.showStartIcon(R.drawable.ic_sc_check_bold, color, R.dimen.fourteen)
                else -> item.tvStatus.setCompoundDrawablesRelative(null, null, null, null)
            }
        }

        /** "10:00 AM - 10:30 AM" as a line from the start to the end; any other text of the API as it is. */
        private fun showTime(meeting: MeetingItem) {
            val times = meeting.time.orEmpty().split(" - ")
            val hasEnd = times.size == 2
            val hasLine = hasEnd && !context.isLargeText
            item.tvTimeLabel.isVisible = !meeting.time.isNullOrBlank()
            item.lytTime.isVisible = !meeting.time.isNullOrBlank()
            item.tvStart.text = if (hasEnd) context.largeTime(times.first()) else meeting.time
            item.tvEnd.text = if (hasEnd) context.largeTime(times.last()) else null
            item.tvDuration.text = context.getString(R.string.sc_ptm_minutes, meeting.duration)
            item.tvDuration.isVisible = meeting.duration > 0
            item.tvEnd.isVisible = hasEnd
            listOf(item.imgStart, item.lineStart, item.lineEnd, item.imgEnd).forEach { it.isVisible = hasLine }
        }

        private fun showDate(date: String?) {
            val text = date.toLocalDate(API_DATE)?.format("dd MMM yyyy", ScPickerSheet.localeOf(context)) ?: date
            item.tvDate.isVisible = !text.isNullOrBlank()
            item.tvDate.text = buildSpannedString {
                append(context.getString(R.string.date)).append("  ").append(context.inInk(text.orEmpty()))
            }
        }

        private fun showActions(meeting: MeetingItem, isCompleted: Boolean) {
            val mode = MeetingMode.of(meeting.mode)
            val isCancelled = meeting.is_cancelled_by_staff
            item.btnCancel.isVisible = !isCompleted && !isCancelled
            item.btnContact.isVisible = when (mode) {
                MeetingMode.IN_PERSON -> false
                MeetingMode.PHONE_CALL -> !isCompleted && !isCancelled
                MeetingMode.VIRTUAL -> !isCompleted
            }
            item.btnContact.setText(if (mode == MeetingMode.VIRTUAL) R.string.join else R.string.call)
            item.spaceActions.isVisible = item.btnCancel.isVisible && item.btnContact.isVisible
            item.lytActions.isVisible = item.btnCancel.isVisible || item.btnContact.isVisible
        }
    }

    companion object {
        /** How the PTM API writes a date. */
        const val API_DATE = "dd-MM-yyyy"
    }
}
