package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Wellbeing

import android.annotation.SuppressLint
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.widget.ImageViewCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Wellbeing.OneViewWellbeingEntry
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewDateUtil
import com.vs.schoolmessenger.databinding.ItemOneViewWellbeingEntryBinding

/** Well-being rows: positive (green medal) or negative (orange warning), type, report type, date. */
class OneViewWellbeingEntryAdapter :
    RecyclerView.Adapter<OneViewWellbeingEntryAdapter.EntryViewHolder>() {

    private var entries: List<OneViewWellbeingEntry> = emptyList()

    @SuppressLint("NotifyDataSetChanged")
    fun submit(newEntries: List<OneViewWellbeingEntry>) {
        entries = newEntries
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EntryViewHolder {
        val binding = ItemOneViewWellbeingEntryBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return EntryViewHolder(binding)
    }

    override fun onBindViewHolder(holder: EntryViewHolder, position: Int) {
        holder.bind(entries[position], showDivider = position > 0)
    }

    override fun getItemCount(): Int = entries.size

    class EntryViewHolder(private val binding: ItemOneViewWellbeingEntryBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(entry: OneViewWellbeingEntry, showDivider: Boolean) {
            val context = binding.root.context
            binding.viewDivider.visibility = if (showDivider) View.VISIBLE else View.GONE

            if (entry.isPositive) {
                binding.imgEntryIcon.setBackgroundResource(R.drawable.bg_one_view_circle_green)
                binding.imgEntryIcon.setImageResource(R.drawable.ic_one_view_certificate)
                ImageViewCompat.setImageTintList(
                    binding.imgEntryIcon,
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.one_view_approved_text))
                )
            } else {
                binding.imgEntryIcon.setBackgroundResource(R.drawable.bg_one_view_circle_orange)
                binding.imgEntryIcon.setImageResource(R.drawable.ic_one_view_warning)
                ImageViewCompat.setImageTintList(
                    binding.imgEntryIcon,
                    ColorStateList.valueOf(ContextCompat.getColor(context, R.color.one_view_pending_text))
                )
            }

            binding.lblEntryType.text = entry.type
            binding.lblEntryReport.text = entry.reportType
            binding.lblEntryReport.visibility =
                if (entry.reportType.isBlank()) View.GONE else View.VISIBLE
            binding.lblEntryDate.text = OneViewDateUtil.format(entry.rawDate)
        }
    }
}
