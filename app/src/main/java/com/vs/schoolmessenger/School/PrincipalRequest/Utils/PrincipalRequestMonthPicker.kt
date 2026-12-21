package com.vs.schoolmessenger.School.PrincipalRequest.Utils

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.PopupWindow
import androidx.recyclerview.widget.GridLayoutManager
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.PrincipalRequest.Adapter.PrincipalRequestMonthPickerAdapter
import com.vs.schoolmessenger.School.PrincipalRequest.Listener.PrincipalRequestPickerListener
import com.vs.schoolmessenger.databinding.LayoutPrincipalRequestMonthPickerBinding
import java.util.Calendar
import kotlin.math.ceil

/**
 * Month / year picker of the design, shown under the month button.
 * - Month mode: "All months · <year>" + 12 months. Future months are disabled.
 * - Year mode (tap the year): 12 years per page, future years disabled.
 * "Today" is the device date. Picks are returned as (year, monthId) with monthId 0 = all months.
 */
class PrincipalRequestMonthPicker(
    private val activity: Activity,
    private val dimView: View,
    private val onOpenChanged: (Boolean) -> Unit,
    private val onPicked: (year: Int, monthId: Int) -> Unit
) : PrincipalRequestPickerListener {

    private val binding = LayoutPrincipalRequestMonthPickerBinding.inflate(LayoutInflater.from(activity))
    private val adapter = PrincipalRequestMonthPickerAdapter(activity, this)
    private var popup: PopupWindow? = null

    private val nowYear = Calendar.getInstance().get(Calendar.YEAR)
    private val nowMonth = Calendar.getInstance().get(Calendar.MONTH) + 1   // 1-12

    // Current selection on the screen
    private var selectedYear = nowYear
    private var selectedMonth = nowMonth

    // What the picker shows
    private var viewYear = nowYear
    private var yearMode = false
    private var yearPage = 0

    init {
        binding.rcyPickerCells.layoutManager = GridLayoutManager(activity, 3)
        binding.rcyPickerCells.adapter = adapter

        binding.btnYear.setOnClickListener {
            yearMode = !yearMode
            yearPage = if (viewYear > nowYear - 12) 0 else -ceil((nowYear - 11 - viewYear) / 12.0).toInt()
            render()
        }
        binding.btnPrev.setOnClickListener {
            if (yearMode) yearPage-- else viewYear--
            render()
        }
        binding.btnNext.setOnClickListener {
            if (nextDisabled()) return@setOnClickListener
            if (yearMode) yearPage++ else viewYear++
            render()
        }
        binding.btnAllMonths.setOnClickListener { pick(viewYear, PrincipalRequestKeys.MONTH_ALL) }
        binding.btnThisMonth.setOnClickListener { pick(nowYear, nowMonth) }
        binding.btnPickerCancel.setOnClickListener { dismiss() }
    }

    val isShowing: Boolean get() = popup?.isShowing == true

    fun show(anchor: View, year: Int, monthId: Int) {
        if (isShowing) return
        selectedYear = year
        selectedMonth = monthId
        viewYear = year
        yearMode = false
        yearPage = 0
        render()

        // The picker view is reused; make sure it is free of the previous popup
        (binding.root.parent as? ViewGroup)?.removeView(binding.root)
        popup = PopupWindow(
            binding.root,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            ViewGroup.LayoutParams.WRAP_CONTENT,
            true
        ).apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            isOutsideTouchable = true
            elevation = PrincipalRequestStyle.dp(activity, 12f).toFloat()
            setOnDismissListener {
                dimView.visibility = View.GONE
                onOpenChanged(false)
            }
        }
        dimView.visibility = View.VISIBLE
        onOpenChanged(true)
        popup?.showAsDropDown(anchor, 0, PrincipalRequestStyle.dp(activity, 6f), Gravity.START)
    }

    fun dismiss() {
        popup?.dismiss()
        popup = null
    }

    private fun pick(year: Int, monthId: Int) {
        dismiss()
        onPicked(year, monthId)
    }

    private fun windowEnd() = nowYear + yearPage * 12

    private fun nextDisabled(): Boolean = if (yearMode) windowEnd() >= nowYear else viewYear >= nowYear

    private fun render() {
        binding.lblYear.text = viewYear.toString()
        binding.btnYear.contentDescription = viewYear.toString()
        binding.imgYearChevron.rotation = if (yearMode) 180f else 0f

        val end = windowEnd()
        val start = end - 11
        binding.lblYearRange.visibility = if (yearMode) View.VISIBLE else View.GONE
        binding.lblYearRange.text = "$start – $end"

        val nextOff = nextDisabled()
        binding.btnNext.alpha = if (nextOff) 0.35f else 1f
        binding.btnNext.isEnabled = !nextOff

        // "All months · <year>"
        binding.btnAllMonths.visibility = if (yearMode) View.GONE else View.VISIBLE
        val allOn = selectedMonth == PrincipalRequestKeys.MONTH_ALL && selectedYear == viewYear
        binding.btnAllMonths.background = PrincipalRequestStyle.rounded(
            activity,
            if (allOn) R.color.pr_primary else R.color.white,
            12f,
            if (allOn) R.color.pr_primary else R.color.pr_border
        )
        val allFg = if (allOn) R.color.white else R.color.pr_text
        binding.lblAllMonths.text = activity.getString(R.string.pr_all_months_year, viewYear.toString())
        PrincipalRequestStyle.textColor(binding.lblAllMonths, allFg)
        PrincipalRequestStyle.tint(binding.imgAllMonths, allFg)

        val cells = if (yearMode) {
            (0 until 12).map { i ->
                val y = start + i
                PrincipalRequestMonthPickerAdapter.Cell(
                    label = y.toString(),
                    description = y.toString(),
                    selected = y == viewYear,
                    current = y == nowYear,
                    disabled = y > nowYear
                )
            }
        } else {
            val names = PrincipalRequestFormat.shortMonths()
            (1..12).map { m ->
                PrincipalRequestMonthPickerAdapter.Cell(
                    label = names.getOrElse(m - 1) { m.toString() },
                    description = PrincipalRequestFormat.monthYear(viewYear, m),
                    selected = viewYear == selectedYear && m == selectedMonth,
                    current = viewYear == nowYear && m == nowMonth,
                    disabled = viewYear > nowYear || (viewYear == nowYear && m > nowMonth)
                )
            }
        }
        adapter.submit(cells)
    }

    override fun onPickerCellClick(position: Int) {
        if (position < 0) return
        if (yearMode) {
            viewYear = windowEnd() - 11 + position
            yearMode = false
            render()
        } else {
            pick(viewYear, position + 1)
        }
    }
}
