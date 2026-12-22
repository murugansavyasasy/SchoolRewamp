package com.vs.schoolmessenger.Parent.Assignment

import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.widget.Filter
import android.widget.Filterable
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.facebook.shimmer.ShimmerFrameLayout
import com.vs.schoolmessenger.CommonScreens.ImageSliderAdapter
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Assignment.DataClass.AssignmentData
import com.vs.schoolmessenger.School.Assignment.TaskDetail
import com.vs.schoolmessenger.School.Assignment.Utils.TpTaskCard
import com.vs.schoolmessenger.School.NoticeBoard.SchoolNoticeBoardAdapter
import com.vs.schoolmessenger.Utils.Constant

class AssignmentAdapter(
    itemList: MutableList<AssignmentData>,
    private val listener: AssignmentClickListener,
    private val context: Context,
    private val isLoading: Boolean
) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), Filterable {

    private val TYPE_SHIMMER = 0
    private val TYPE_DATA = 1

    private var fullList: MutableList<AssignmentData> = ArrayList(itemList)
    private var filteredList: MutableList<AssignmentData> = ArrayList(itemList)

    override fun getItemViewType(position: Int): Int {
        return if (isLoading) TYPE_SHIMMER else TYPE_DATA
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_SHIMMER) {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.shimmer_view_small_list, parent, false)
            ShimmerViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.tp_task_card, parent, false)
            DataViewHolder(view, context)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is DataViewHolder) {
            filteredList[position].let {
                holder.bind(it, position, this, listener)
            }
        } else if (holder is SchoolNoticeBoardAdapter.ShimmerViewHolder) {
            holder.startShimmer()
        }
    }

    override fun getItemCount(): Int {
        return if (isLoading) 20 else filteredList.size
    }

    fun updateList(newList: List<AssignmentData>) {
        fullList.clear()
        fullList.addAll(newList)
        filteredList.clear()
        filteredList.addAll(newList)
        notifyDataSetChanged()
    }

    fun getPositionById(id: String?): Int {
        if (id == null) return -1
        return filteredList.indexOfFirst { it.id == id }
    }


    override fun getFilter(): Filter {
        return object : Filter() {
            override fun performFiltering(constraint: CharSequence?): FilterResults {
                val query = constraint?.toString()?.trim()?.lowercase() ?: ""
                val resultList = if (query.isEmpty()) {
                    fullList
                } else {
                    fullList.filter {
                        (it.title?.lowercase()?.contains(query) == true) ||
                                (it.description?.lowercase()?.contains(query) == true) ||
                                (it.subject?.lowercase()?.contains(query) == true)
                    }.toMutableList()
                }
                return FilterResults().apply { values = resultList }
            }

            override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                filteredList = (results?.values as? MutableList<AssignmentData>) ?: mutableListOf()
                notifyDataSetChanged()
            }
        }
    }

    fun removeItemAt(position: Int) {
        if (position in filteredList.indices) {
            val removedNotice = filteredList[position]
            filteredList.removeAt(position)
            fullList = fullList.filterNot { it.id == removedNotice.id }.toMutableList()

            notifyItemRemoved(position)
        }
    }


    // Tasks & Projects history card (tp_task_card): every value comes from the report API item.
    class DataViewHolder(itemView: View, private val context: Context) :
        RecyclerView.ViewHolder(itemView) {

        private val rcyAssignment: RecyclerView = itemView.findViewById(R.id.rcyAssignment)
        private val rytList2: View = itemView.findViewById(R.id.rytList2)
        private val options: ImageView = itemView.findViewById(R.id.options)
        private val total_numbers: TextView = itemView.findViewById(R.id.total_numbers)
        private val headerrelative_layout: View = itemView.findViewById(R.id.headerrelative_layout)

        private var current: AssignmentData? = null

        init {
            rcyAssignment.layoutManager =
                LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false)
            // Tapping an attachment opens the same detail as the card (added once, not per bind).
            rcyAssignment.addOnItemTouchListener(object : RecyclerView.SimpleOnItemTouchListener() {
                override fun onInterceptTouchEvent(rv: RecyclerView, e: MotionEvent): Boolean {
                    if (e.action == MotionEvent.ACTION_UP && rv.findChildViewUnder(e.x, e.y) != null) {
                        current?.let { openDetail(it) }
                    }
                    return false
                }
            })
        }

        fun bind(
            data: AssignmentData,
            position: Int,
            adapter: AssignmentAdapter,
            listener: AssignmentClickListener
        ) {
            current = data
            TpTaskCard.bind(itemView, data)

            val fileList = data.file_path
            if (fileList.isNullOrEmpty()) {
                rytList2.visibility = View.GONE
                rcyAssignment.adapter = null
            } else {
                rytList2.visibility = View.VISIBLE
                val visibleList = if (fileList.size > 3) fileList.subList(0, 3) else fileList
                total_numbers.visibility = if (fileList.size > 3) View.VISIBLE else View.GONE
                total_numbers.text = "+${fileList.size - 3}"
                rcyAssignment.adapter = ImageSliderAdapter(
                    subjectName = data.subject ?: "",
                    fullList = fileList,
                    visibleList = visibleList,
                    context = context,
                    isLoading = Constant.isShimmerViewDisable
                )
            }

            headerrelative_layout.setOnClickListener { openDetail(data) }
            rytList2.setOnClickListener { openDetail(data) }

            options.visibility = if (data.can_edit || data.can_delete) View.VISIBLE else View.GONE
            options.setOnClickListener {
                listener.onEditAndDeleteClick(data, it, adapterPosition)
            }
        }

        // Task detail (TaskDetail): the report item itself is passed, the screen loads targets + submissions.
        private fun openDetail(data: AssignmentData) {
            val intent = Intent(context, TaskDetail::class.java)
            intent.putExtra(TaskDetail.EXTRA_TASK, data)
            context.startActivity(intent)
        }
    }

    class ShimmerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val shimmerLayout: ShimmerFrameLayout =
            itemView.findViewById(R.id.shimmer_view_container)

        init {
            shimmerLayout.startShimmer()
        }
    }
}