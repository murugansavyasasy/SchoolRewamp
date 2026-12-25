package com.vs.schoolmessenger.School.LeaveRequests

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.School.LeaveRequests.Model.LeaveData
import com.vs.schoolmessenger.databinding.ItemLeaveMonthBinding
import com.vs.schoolmessenger.databinding.LeaveRequestListItemBinding

/** Months and their leave applications; [onDecide] gets the application and true for approve. */
class LeaveRequestAdapter(
    private val onDecide: (LeaveData, Boolean) -> Unit
) : ListAdapter<LeaveRow, RecyclerView.ViewHolder>(SameRow) {

    override fun getItemViewType(position: Int) = if (getItem(position) is LeaveRow.Month) MONTH else APPLICATION

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == MONTH) MonthHolder(ItemLeaveMonthBinding.inflate(inflater, parent, false))
        else ApplicationHolder(LeaveRequestListItemBinding.inflate(inflater, parent, false))
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = getItem(position)) {
            is LeaveRow.Month -> (holder as MonthHolder).binding.lblMonth.text = row.name
            is LeaveRow.Application -> (holder as ApplicationHolder).bind(row)
        }
    }

    private class MonthHolder(val binding: ItemLeaveMonthBinding) : RecyclerView.ViewHolder(binding.root)

    private inner class ApplicationHolder(private val binding: LeaveRequestListItemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(row: LeaveRow.Application) {
            val leave = row.leave
            val tab = LeaveTab.of(row.status)
            val reason = leave.reason.orEmpty().trim()
            binding.application.show(leave, LeaveDayLook.of(tab))
            binding.application.pill.showStatus(row.status, tab)
            binding.type.showType(leave)
            binding.lytReason.isVisible = reason.isNotEmpty()
            binding.lblReason.text = reason
            binding.lytTypeReason.isVisible = reason.isNotEmpty() || binding.type.root.isVisible
            binding.lytDecide.isVisible = tab == LeaveTab.WAITING
            binding.btnReject.setOnClickListener { onDecide(leave, false) }
            binding.btnApprove.setOnClickListener { onDecide(leave, true) }
        }
    }

    private object SameRow : DiffUtil.ItemCallback<LeaveRow>() {
        override fun areItemsTheSame(oldItem: LeaveRow, newItem: LeaveRow) =
            if (oldItem is LeaveRow.Application && newItem is LeaveRow.Application) oldItem.leave.id == newItem.leave.id
            else oldItem == newItem

        override fun areContentsTheSame(oldItem: LeaveRow, newItem: LeaveRow) = oldItem == newItem
    }

    private companion object {
        const val MONTH = 0
        const val APPLICATION = 1
    }
}
