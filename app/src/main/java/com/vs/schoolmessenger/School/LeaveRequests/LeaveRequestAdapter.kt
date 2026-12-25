package com.vs.schoolmessenger.School.LeaveRequests

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.databinding.ItemLeaveMonthBinding
import com.vs.schoolmessenger.databinding.LeaveRequestListItemBinding

/**
 * Months and their leave applications; [onDecide] gets the application and true for approve. Without [onOpen]
 * the cards have no link to the details.
 */
class LeaveRequestAdapter(
    private val onDecide: (LeaveApplication, Boolean) -> Unit,
    private val onOpen: ((LeaveApplication) -> Unit)?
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
            is LeaveRow.Application -> (holder as ApplicationHolder).binding.show(row.leave, onDecide, onOpen)
        }
    }

    private class MonthHolder(val binding: ItemLeaveMonthBinding) : RecyclerView.ViewHolder(binding.root)

    private class ApplicationHolder(val binding: LeaveRequestListItemBinding) : RecyclerView.ViewHolder(binding.root)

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
