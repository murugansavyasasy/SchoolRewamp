package com.vs.schoolmessenger.School.PrincipalRequest.Adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.annotation.ColorRes
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.PrincipalRequest.Listener.PrincipalRequestFilterListener
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestStyle
import com.vs.schoolmessenger.databinding.ItemPrincipalRequestChipBinding

// "All types" + one chip per request type, each with its count
class PrincipalRequestTypeChipAdapter(
    private val context: Context,
    private val listener: PrincipalRequestFilterListener
) : RecyclerView.Adapter<PrincipalRequestTypeChipAdapter.ChipHolder>() {

    data class Chip(
        val key: String,
        val label: String,
        val count: Int,
        @ColorRes val dot: Int?   // null = "All types" (no dot)
    )

    private var chips: List<Chip> = emptyList()
    private var selectedKey: String = ""

    fun submit(newChips: List<Chip>, selected: String) {
        chips = newChips
        selectedKey = selected
        notifyDataSetChanged()
    }

    inner class ChipHolder(val binding: ItemPrincipalRequestChipBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChipHolder =
        ChipHolder(ItemPrincipalRequestChipBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = chips.size

    override fun onBindViewHolder(holder: ChipHolder, position: Int) {
        val chip = chips[position]
        val on = chip.key == selectedKey
        holder.binding.apply {
            lytChip.background = PrincipalRequestStyle.rounded(
                context,
                if (on) R.color.pr_primary_soft else R.color.white,
                18f,
                if (on) R.color.pr_primary else R.color.pr_border
            )
            lblChip.text = chip.label
            PrincipalRequestStyle.textColor(lblChip, if (on) R.color.pr_primary_dark else R.color.pr_text_sub)
            lblChipCount.text = chip.count.toString()
            PrincipalRequestStyle.textColor(lblChipCount, if (on) R.color.pr_primary_dark else R.color.pr_text_muted)
            if (chip.dot == null) {
                viewChipDot.visibility = View.GONE
            } else {
                viewChipDot.visibility = View.VISIBLE
                viewChipDot.background = PrincipalRequestStyle.oval(context, chip.dot)
            }
            root.contentDescription = chip.label + " " + chip.count
            root.isSelected = on
            root.setOnClickListener { listener.onTypeSelected(chip.key) }
        }
    }
}
