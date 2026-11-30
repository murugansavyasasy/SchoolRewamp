package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Attendance

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import android.content.res.ColorStateList
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Attendance.OneViewLeaveRequestData
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Attendance.OneViewLeaveStatus
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewDateUtil
import com.vs.schoolmessenger.databinding.ItemOneViewLeaveRequestBinding

// Leave request cards: reason + status pill, date range, "N days · Applied <date>".
class OneViewLeaveRequestAdapter(
    private val leaves: List<OneViewLeaveRequestData>
) : RecyclerView.Adapter<OneViewLeaveRequestAdapter.LeaveViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LeaveViewHolder {
        val binding = ItemOneViewLeaveRequestBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return LeaveViewHolder(binding)
    }

    override fun onBindViewHolder(holder: LeaveViewHolder, position: Int) {
        holder.bind(leaves[position])
    }

    override fun getItemCount(): Int = leaves.size

    class LeaveViewHolder(private val binding: ItemOneViewLeaveRequestBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(leave: OneViewLeaveRequestData) {
            val context = binding.root.context
            binding.lblLeaveReason.text = leave.reason.orEmpty()

            // Pill colour/icon come from status_id; the label is the API's status text.
            val status = OneViewLeaveStatus.fromStatusId(leave.status_id)
            val (bgRes, iconRes, colorRes, fallbackLabel) = when (status) {
                OneViewLeaveStatus.APPROVED -> StatusStyle(
                    R.drawable.bg_one_view_status_approved, R.drawable.ic_one_view_status_approved,
                    R.color.one_view_approved_text, R.string.one_view_att_approved
                )
                OneViewLeaveStatus.REJECTED -> StatusStyle(
                    R.drawable.bg_one_view_status_rejected, R.drawable.ic_one_view_status_rejected,
                    R.color.one_view_rejected_text, R.string.one_view_att_rejected
                )
                OneViewLeaveStatus.WAITING -> StatusStyle(
                    R.drawable.bg_one_view_status_waiting, R.drawable.ic_one_view_status_waiting,
                    R.color.one_view_waiting_text, R.string.one_view_att_waiting
                )
            }
            val color = ContextCompat.getColor(context, colorRes)
            binding.lytLeaveStatus.setBackgroundResource(bgRes)
            binding.imgLeaveStatus.setImageResource(iconRes)
            ImageViewCompat.setImageTintList(binding.imgLeaveStatus, ColorStateList.valueOf(color))
            binding.lblLeaveStatus.setTextColor(color)
            binding.lblLeaveStatus.text =
                leave.status?.takeIf { it.isNotBlank() } ?: context.getString(fallbackLabel)

            binding.lblLeaveDates.text = OneViewDateUtil.range(leave.from_date, leave.to_date)

            val days = leave.no_of_days?.trim().orEmpty().ifBlank { "0" }
            val daysText = if (days == "1") context.getString(R.string.one_view_att_one_day)
            else context.getString(R.string.one_view_att_n_days, days)
            val applied = OneViewDateUtil.format(leave.applied_on)
            binding.lblLeaveDaysApplied.text =
                if (applied.isBlank()) daysText
                else context.getString(R.string.one_view_att_days_applied, daysText, applied)
        }

        private data class StatusStyle(
            val bgRes: Int, val iconRes: Int, val colorRes: Int, val labelRes: Int
        )
    }
}
