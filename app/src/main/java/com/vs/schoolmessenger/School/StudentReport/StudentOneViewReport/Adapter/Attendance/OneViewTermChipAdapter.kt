package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Attendance

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.databinding.ItemOneViewTermChipBinding

/**
 * Horizontal term chips. key = null means "All terms", otherwise the term name
 * (attendance-percentage terms are matched by name, as in the design).
 */
class OneViewTermChipAdapter(
    private val chips: List<Pair<String?, String>>,   // key to label
    private val onChipSelected: (String?) -> Unit
) : RecyclerView.Adapter<OneViewTermChipAdapter.ChipViewHolder>() {

    private var selectedKey: String? = null

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChipViewHolder {
        val binding = ItemOneViewTermChipBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ChipViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ChipViewHolder, position: Int) {
        holder.bind(chips[position])
    }

    override fun getItemCount(): Int = chips.size

    inner class ChipViewHolder(private val binding: ItemOneViewTermChipBinding) :
        RecyclerView.ViewHolder(binding.root) {

        @SuppressLint("NotifyDataSetChanged")
        fun bind(chip: Pair<String?, String>) {
            val context = binding.root.context
            val selected = chip.first == selectedKey

            binding.lblTermChip.text = chip.second
            binding.lblTermChip.isSelected = selected
            binding.lblTermChip.setBackgroundResource(
                if (selected) R.drawable.bg_one_view_term_chip_selected
                else R.drawable.bg_one_view_term_chip
            )
            binding.lblTermChip.setTextColor(
                ContextCompat.getColor(
                    context, if (selected) R.color.white else R.color.one_view_text_secondary
                )
            )
            binding.lblTermChip.setOnClickListener {
                if (selectedKey != chip.first) {
                    selectedKey = chip.first
                    notifyDataSetChanged()
                    onChipSelected(chip.first)
                }
            }
        }
    }
}
