package com.vs.schoolmessenger.School.LSRW.Adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R

/**
 * LSRW dashboard filter chips (layout lsrw_filter_chip). [filters] are the filter keys LsrwMain matches on
 * (All / skill activity_type values from the API / Pending / Completed); [labelOf] gives the text shown.
 */
class LsrwFilterAdapter(
    private var filters: List<String>,
    private val labelOf: (String) -> String = { it },
    private val onFilterClick: (String) -> Unit
) : RecyclerView.Adapter<LsrwFilterAdapter.FilterViewHolder>() {

    private var selectedPosition = 0

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): FilterViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.lsrw_filter_chip, parent, false)
        return FilterViewHolder(view)
    }

    override fun onBindViewHolder(holder: FilterViewHolder, position: Int) {
        val filter = filters[position]
        holder.bind(labelOf(filter), position == selectedPosition)

        holder.itemView.setOnClickListener {
            val pos = holder.bindingAdapterPosition
            if (pos == RecyclerView.NO_POSITION || pos == selectedPosition) return@setOnClickListener
            val previous = selectedPosition
            selectedPosition = pos
            notifyItemChanged(previous)
            notifyItemChanged(selectedPosition)
            onFilterClick(filters[pos])
        }
    }

    override fun getItemCount(): Int = filters.size

    class FilterViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val txtFilter: TextView = itemView.findViewById(R.id.txtFilter)
        private val imgCheck: ImageView = itemView.findViewById(R.id.imgFilterCheck)

        fun bind(label: String, isSelected: Boolean) {
            txtFilter.text = label
            txtFilter.setTextColor(
                ContextCompat.getColor(itemView.context, if (isSelected) R.color.white else R.color.sc_ink)
            )
            imgCheck.visibility = if (isSelected) View.VISIBLE else View.GONE
            itemView.setBackgroundResource(if (isSelected) R.drawable.sc_lw_chip_on else R.drawable.sc_lw_chip_off)
            itemView.isSelected = isSelected
        }
    }
}
