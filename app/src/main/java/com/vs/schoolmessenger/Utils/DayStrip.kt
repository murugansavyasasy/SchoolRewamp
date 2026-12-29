package com.vs.schoolmessenger.Utils

import android.content.Context
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.LinearSnapHelper
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.databinding.ItemDayCellBinding
import com.vs.schoolmessenger.databinding.LayoutDayStripBinding
import java.time.LocalDate

private const val DAYS_IN_VIEW = 7
private const val LARGE_DAYS_IN_VIEW = 3

/** [days] to pick one from. It opens at the last one, which is then the [chosen] day. */
class DayStrip(
    private val binding: LayoutDayStripBinding, private val days: List<LocalDate>,
    private val onPick: (LocalDate) -> Unit
) {
    private val context = binding.root.context
    private val locale = ScPickerSheet.localeOf(context)
    private val layoutManager = EqualDays(context, if (context.isLargeText) LARGE_DAYS_IN_VIEW else DAYS_IN_VIEW)
    private val dayAdapter = DayAdapter()

    var chosen: LocalDate = days.last()
        private set

    init {
        binding.root.clipToOutline = true
        if (context.isLargeText) layMonthFlat()
        binding.rvDays.layoutManager = layoutManager
        binding.rvDays.adapter = dayAdapter
        binding.rvDays.itemAnimator = null
        LinearSnapHelper().attachToRecyclerView(binding.rvDays)
        binding.rvDays.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) = showMonth()
        })
        binding.rvDays.scrollToPosition(days.lastIndex)
    }

    /** Large text has no room in the narrow tab. */
    private fun layMonthFlat() {
        val gap = context.resources.getDimensionPixelSize(R.dimen.eight)
        binding.lblMonth.rotation = 0f
        binding.lblMonth.updatePadding(left = gap, right = gap)
        binding.lblMonth.updateLayoutParams { width = ViewGroup.LayoutParams.WRAP_CONTENT }
        binding.lytMonth.updateLayoutParams { width = ViewGroup.LayoutParams.WRAP_CONTENT }
    }

    /** The month of the day in the middle. */
    private fun showMonth() {
        val middle = (layoutManager.findFirstVisibleItemPosition() + layoutManager.findLastVisibleItemPosition()) / 2
        binding.lblMonth.text = days.getOrNull(middle)?.format("MMM", locale) ?: return
    }

    private fun choose(cell: DayHolder) {
        val position = cell.bindingAdapterPosition
        val day = days.getOrNull(position) ?: return
        val before = days.indexOf(chosen)
        chosen = day
        dayAdapter.notifyItemChanged(before)
        dayAdapter.notifyItemChanged(position)
        binding.rvDays.smoothScrollBy((cell.itemView.left + cell.itemView.right - binding.rvDays.width) / 2, 0)
        onPick(day)
    }

    private inner class DayAdapter : RecyclerView.Adapter<DayHolder>() {

        override fun getItemCount() = days.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DayHolder {
            val cell = DayHolder(ItemDayCellBinding.inflate(LayoutInflater.from(parent.context), parent, false))
            cell.itemView.setOnClickListener { choose(cell) }
            return cell
        }

        override fun onBindViewHolder(holder: DayHolder, position: Int) = holder.bind(days[position])
    }

    private inner class DayHolder(private val cell: ItemDayCellBinding) : RecyclerView.ViewHolder(cell.root) {

        fun bind(day: LocalDate) {
            cell.lblWeekday.text = day.format("EEE", locale).removeSuffix(".") // Tamil ends its short names with one
            cell.lblDay.text = day.format("dd", locale)
            cell.root.isSelected = day == chosen
            cell.root.contentDescription = day.format("EEEE, dd MMMM", locale)
        }
    }

    /** Days of the same width that fill the strip, on every screen. */
    private class EqualDays(context: Context, private val count: Int) :
        LinearLayoutManager(context, RecyclerView.HORIZONTAL, false) {

        override fun checkLayoutParams(lp: RecyclerView.LayoutParams?): Boolean {
            lp?.let { it.width = width / count - it.marginStart - it.marginEnd }
            return super.checkLayoutParams(lp)
        }
    }
}
