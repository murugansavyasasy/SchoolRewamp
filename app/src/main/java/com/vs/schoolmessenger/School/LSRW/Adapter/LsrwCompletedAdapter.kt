package com.vs.schoolmessenger.School.LSRW.Adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.LSRW.Listener.lsrwskillreportlistener
import com.vs.schoolmessenger.School.LSRW.Model.LsrwTask
import com.vs.schoolmessenger.School.LSRW.Utils.LsrwTaskRow

/** Completed LSRW tasks of skills-report; row look and data binding: LsrwTaskRow (layout lsrw_task_row).
 *  Tap opens the task; long-press opens edit/delete when the API allows it (can_edit / can_delete). */
class LsrwCompletedAdapter(
    private var itemList: List<LsrwTask>,
    private val context: Context,
    private var listener: lsrwskillreportlistener,
    private val noDataImage: ImageView? = null,
    private val noDataText: TextView? = null
) : RecyclerView.Adapter<LsrwCompletedAdapter.HeaderViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): HeaderViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.lsrw_task_row, parent, false)
        return HeaderViewHolder(view)
    }

    override fun onBindViewHolder(holder: HeaderViewHolder, position: Int) {
        holder.bind(itemList[position])
    }

    override fun getItemCount(): Int = itemList.size

    fun updateList(newList: List<LsrwTask>) {
        itemList = newList
        notifyDataSetChanged()
    }

    fun removeItemAt(position: Int) {
        if (position in itemList.indices) {
            val removed = itemList[position]
            itemList = itemList.filterNot { it.id == removed.id }
            notifyItemRemoved(position)
        }
    }

    inner class HeaderViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun bind(item: LsrwTask) {
            LsrwTaskRow.bind(
                row = itemView,
                item = item,
                onClick = { LsrwTaskRow.openTask(context, it) },
                onLongClick = { task, anchor ->
                    listener.onEditAndDeleteCompleted(task, anchor, bindingAdapterPosition, "COMPLETED")
                }
            )
        }
    }
}
