package com.vs.schoolmessenger.Parent.RequestLeave

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.School.LeaveRequests.LeaveApplication
import com.vs.schoolmessenger.School.LeaveRequests.LeaveRow
import com.vs.schoolmessenger.School.LeaveRequests.LeaveTab
import com.vs.schoolmessenger.School.LeaveRequests.SameLeaveRow
import com.vs.schoolmessenger.databinding.ItemParentLeaveBinding
import com.vs.schoolmessenger.databinding.ItemParentLeaveMonthBinding

/** Months and the child's leave applications in them; [onMore] opens the menu of one at the tapped view. */
class ParentLeaveAdapter(
    private val onMore: (View, LeaveApplication) -> Unit
) : ListAdapter<LeaveRow, RecyclerView.ViewHolder>(SameLeaveRow) {

    override fun getItemViewType(position: Int) = if (getItem(position) is LeaveRow.Month) MONTH else APPLICATION

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == MONTH) MonthHolder(ItemParentLeaveMonthBinding.inflate(inflater, parent, false))
        else ApplicationHolder(ItemParentLeaveBinding.inflate(inflater, parent, false))
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val row = getItem(position)) {
            is LeaveRow.Month -> (holder as MonthHolder).binding.root.text = row.name
            is LeaveRow.Application -> (holder as ApplicationHolder).binding.run {
                val hasMenu = row.leave.tab == LeaveTab.WAITING || row.leave.tab == LeaveTab.APPROVED
                show(row.leave, if (hasMenu) ({ onMore(imgMore, row.leave) }) else null)
            }
        }
    }

    private class MonthHolder(val binding: ItemParentLeaveMonthBinding) : RecyclerView.ViewHolder(binding.root)
    private class ApplicationHolder(val binding: ItemParentLeaveBinding) : RecyclerView.ViewHolder(binding.root)

    private companion object {
        const val MONTH = 0
        const val APPLICATION = 1
    }
}
