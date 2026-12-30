package com.vs.schoolmessenger.School.NoticeBoard

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Filter
import android.widget.Filterable
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.NoticeBoard.Model.NoticeStaffData
import com.vs.schoolmessenger.Utils.ShimmerUtil
import com.vs.schoolmessenger.databinding.ItemNoticeHistoryBinding

/** School-side history (NoticeBoardReport): Module 5 history rows by day. */
class SchoolNoticeBoardAdapter(
    private var itemList: List<NoticeStaffData>?,
    private val listener: NoticeBoardClickListener,
    var isLoading: Boolean
) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), Filterable {
    private val TYPE_SHIMMER = 0
    private val TYPE_DATA = 1
    private var originalList: MutableList<NoticeStaffData> =
        (itemList ?: emptyList()).toMutableList()
    private var filteredList: MutableList<NoticeStaffData> =
        (itemList ?: emptyList()).toMutableList()

    init {
        originalList = (itemList ?: emptyList()).toMutableList()
        filteredList = originalList.toMutableList()
    }

    override fun getItemViewType(position: Int): Int {
        return if (isLoading) TYPE_SHIMMER else TYPE_DATA
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_SHIMMER) {
            val shimmerView = ShimmerUtil.wrapWithShimmer(parent, R.layout.item_notice_history)
            ShimmerViewHolder(shimmerView)
        } else {
            NoticeHistoryHolder(ItemNoticeHistoryBinding.inflate(LayoutInflater.from(parent.context), parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is NoticeHistoryHolder) {
            filteredList.getOrNull(position)?.let {
                holder.bind(it, filteredList.getOrNull(position - 1), listener)
            }
        } else if (holder is ShimmerViewHolder) {
            holder.startShimmer()
        }
    }

    override fun getItemCount(): Int {
        return if (isLoading) {
            3
        } else {
            filteredList.size
        }
    }

    override fun getFilter(): Filter {
        return object : Filter() {
            override fun performFiltering(constraint: CharSequence?): FilterResults {
                val query = constraint?.toString()?.lowercase()?.trim() ?: ""
                val result = if (query.isEmpty()) {
                    originalList
                } else {
                    originalList.filter {
                        it.title.lowercase().contains(query) ||
                                it.description.lowercase().contains(query)
                    }
                }
                val filterResults = FilterResults()
                filterResults.values = result
                return filterResults
            }

            override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                filteredList =
                    (results?.values as? List<NoticeStaffData>)?.toMutableList() ?: mutableListOf()
                val isEmpty = filteredList.isEmpty()
                listener.onSearchResultEmpty(isEmpty)
                notifyDataSetChanged()
            }
        }
    }

    fun updateList(newList: List<NoticeStaffData>, isFullList: Boolean = true) {
        Log.d("AdapterUpdate", "updateList called with ${newList.size} items")
        if (isFullList) {
            originalList.clear()
            originalList.addAll(newList)
            Log.d("AdapterUpdate", "originalList size after update: ${originalList.size}")
        }
        filteredList.clear()
        filteredList.addAll(newList)
        isLoading = false
        notifyDataSetChanged()
        filter.filter("")
    }

    fun removeItemAt(position: Int) {
        if (position in filteredList.indices) {
            val removedItem = filteredList.removeAt(position)
            originalList.remove(removedItem)
            notifyItemRemoved(position)
            notifyItemRangeChanged(position, filteredList.size)
            // NEW: Re-evaluate post-removal
            val nowEmpty = filteredList.isEmpty()
            listener.onSearchResultEmpty(nowEmpty)
        }
    }

    class ShimmerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun startShimmer() = ShimmerUtil.startShimmer(itemView)
    }

}
