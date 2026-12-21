package com.vs.schoolmessenger.School.PrincipalRequest.Adapter

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.res.ResourcesCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.PrincipalRequest.Listener.PrincipalRequestPickerListener
import com.vs.schoolmessenger.School.PrincipalRequest.Utils.PrincipalRequestStyle
import com.vs.schoolmessenger.databinding.ItemPrincipalRequestPickerCellBinding

// 3 x 4 grid of the month picker: 12 months, or 12 years in year mode
class PrincipalRequestMonthPickerAdapter(
    private val context: Context,
    private val listener: PrincipalRequestPickerListener
) : RecyclerView.Adapter<PrincipalRequestMonthPickerAdapter.CellHolder>() {

    data class Cell(
        val label: String,
        val description: String,
        val selected: Boolean,
        val current: Boolean,   // this month / this year
        val disabled: Boolean   // future month / year
    )

    private var cells: List<Cell> = emptyList()

    fun submit(newCells: List<Cell>) {
        cells = newCells
        notifyDataSetChanged()
    }

    inner class CellHolder(val binding: ItemPrincipalRequestPickerCellBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CellHolder =
        CellHolder(ItemPrincipalRequestPickerCellBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun getItemCount(): Int = cells.size

    override fun onBindViewHolder(holder: CellHolder, position: Int) {
        val cell = cells[position]
        holder.binding.lblCell.apply {
            text = cell.label
            contentDescription = cell.description
            when {
                cell.selected -> {
                    background = PrincipalRequestStyle.rounded(context, R.color.pr_primary, 12f, R.color.pr_primary)
                    PrincipalRequestStyle.textColor(this, R.color.white)
                    typeface = ResourcesCompat.getFont(context, R.font.inter_bold)
                }

                cell.current -> {
                    background = PrincipalRequestStyle.rounded(context, R.color.white, 12f, R.color.pr_primary, 1.5f)
                    PrincipalRequestStyle.textColor(this, R.color.pr_primary_dark)
                    typeface = ResourcesCompat.getFont(context, R.font.inter_bold)
                }

                else -> {
                    background = PrincipalRequestStyle.rounded(context, R.color.white, 12f, R.color.pr_border)
                    PrincipalRequestStyle.textColor(this, R.color.pr_text)
                    typeface = ResourcesCompat.getFont(context, R.font.inter_medium)
                }
            }
            alpha = if (cell.disabled && !cell.selected) 0.4f else 1f
            isEnabled = !cell.disabled
            isSelected = cell.selected
            setOnClickListener {
                if (!cell.disabled) listener.onPickerCellClick(holder.bindingAdapterPosition)
            }
        }
    }
}
