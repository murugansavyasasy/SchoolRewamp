package com.vs.schoolmessenger.School.AttendanceReportFromStaff

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.databinding.ItemRibbonDayBinding
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** The last six weeks as a ribbon that ends at today; its oldest end opens the calendar for earlier days. */
class DayRibbonAdapter(
    private val days: AttendanceDays,
    locale: Locale,
    private val onDay: (Int) -> Unit,
    private val onOlder: () -> Unit
) : RecyclerView.Adapter<DayRibbonAdapter.DayHolder>() {

    private val weekday = SimpleDateFormat("EEE", locale)
    private val month = SimpleDateFormat("MMM", locale)
    private val number = SimpleDateFormat("d", locale)
    private val fullDate = SimpleDateFormat("EEEE, MMM d, yyyy", locale)
    private var dayCount = SIX_WEEKS

    var range = DayRange()
        private set

    fun show(range: DayRange) {
        this.range = range
        dayCount = maxOf(SIX_WEEKS, range.from + 1)
        notifyDataSetChanged()
    }

    override fun getItemCount() = dayCount + 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        DayHolder(ItemRibbonDayBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: DayHolder, position: Int) =
        if (position == dayCount) holder.bindOlder() else holder.bindDay(position)

    inner class DayHolder(private val binding: ItemRibbonDayBinding) : RecyclerView.ViewHolder(binding.root) {

        private val context = binding.root.context

        fun bindDay(daysAgo: Int) {
            val day = days.at(daysAgo)
            val isEnd = daysAgo == range.from || daysAgo == range.to
            val isInside = daysAgo > range.to && daysAgo < range.from
            val isFirstOfMonth = day.get(Calendar.DAY_OF_MONTH) == 1
            binding.imgOlder.isVisible = false
            binding.lblDay.isVisible = true
            binding.lblDay.text = number.format(day.time)
            binding.lblWeekday.text = (if (isFirstOfMonth) month else weekday).format(day.time)
            binding.lnrDay.isSelected = isEnd
            binding.lnrDay.isActivated = daysAgo == 0
            binding.lblDay.setTextColor(
                colorOf(if (isEnd) R.color.white else if (isInside) R.color.sc_primary_strong else R.color.sc_ink)
            )
            binding.lblWeekday.setTextColor(
                colorOf(if (isEnd) R.color.white else if (isFirstOfMonth) R.color.sc_primary_strong else R.color.sc_ink_muted)
            )
            binding.root.contentDescription = fullDate.format(day.time)
            binding.root.isSelected = isEnd
            binding.root.setOnClickListener { onDay(daysAgo) }
        }

        fun bindOlder() {
            binding.imgOlder.isVisible = true
            binding.lblDay.isVisible = false
            binding.lblWeekday.setText(R.string.sc_sar_older)
            binding.lblWeekday.setTextColor(colorOf(R.color.sc_primary_strong))
            binding.lnrDay.isSelected = false
            binding.lnrDay.isActivated = false
            binding.root.contentDescription = context.getString(R.string.sc_sar_older)
            binding.root.isSelected = false
            binding.root.setOnClickListener { onOlder() }
        }

        private fun colorOf(color: Int) = ContextCompat.getColor(context, color)
    }

    private companion object {
        const val SIX_WEEKS = 45
    }
}

/** The band that joins the first and the last chosen day. */
class DayBandDecoration(context: Context, private val adapter: DayRibbonAdapter) : RecyclerView.ItemDecoration() {

    private val paint = Paint().apply { color = ContextCompat.getColor(context, R.color.sc_primary_soft) }

    override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
        val range = adapter.range
        if (range.isOneDay) return
        val isRtl = parent.layoutDirection == RecyclerView.LAYOUT_DIRECTION_RTL
        for (index in 0 until parent.childCount) {
            val child = parent.getChildAt(index)
            val day = parent.getChildAdapterPosition(child)
            if (day !in range.to..range.from) continue
            val middle = (child.left + child.right) / 2f
            val leftDay = if (isRtl) range.to else range.from
            val rightDay = if (isRtl) range.from else range.to
            canvas.drawRect(
                if (day == leftDay) middle else child.left.toFloat(), child.top + child.paddingTop.toFloat(),
                if (day == rightDay) middle else child.right.toFloat(), child.bottom - child.paddingBottom.toFloat(), paint
            )
        }
    }
}
