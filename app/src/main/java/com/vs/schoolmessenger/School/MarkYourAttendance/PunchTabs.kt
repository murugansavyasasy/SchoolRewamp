package com.vs.schoolmessenger.School.MarkYourAttendance

import android.view.View
import android.widget.LinearLayout
import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.view.updateLayoutParams
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.LeaveRequests.colourWith
import com.vs.schoolmessenger.School.LeaveRequests.tintWith
import com.vs.schoolmessenger.databinding.ItemPunchTabBinding

enum class PunchTab(@StringRes val title: Int, @DrawableRes val icon: Int) {
    PUNCH(R.string.punch, R.drawable.ic_sc_fingerprint_bold),
    MY_ATTENDANCE(R.string.my_attendance, R.drawable.ic_sc_pt_cal_check_bold)
}

/** The two tabs in [row]: next to each other, or below each other when a text does not fit half the width. */
class PunchTabs(private val row: LinearLayout, private val onPick: (PunchTab) -> Unit) {

    var selected = PunchTab.PUNCH
        private set

    private val statusColors = mutableMapOf<PunchTab, Int>()

    private val views = PunchTab.values().associateWith { tab ->
        ItemPunchTabBinding.bind(row.getChildAt(tab.ordinal)).apply {
            lblTab.setText(tab.title)
            imgTab.setImageResource(tab.icon)
            root.setOnClickListener { pick(tab) }
        }
    }

    init {
        paint()
        row.addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (right - left != oldRight - oldLeft) row.post(::fitTexts)
        }
    }

    /** The second line of a tab; [color] is used while the tab is selected. */
    fun showStatus(tab: PunchTab, status: String, @ColorRes color: Int) {
        views.getValue(tab).lblTabStatus.text = status
        statusColors[tab] = color
        paint()
        row.post(::fitTexts)
    }

    private fun pick(tab: PunchTab) {
        if (tab == selected) return
        selected = tab
        paint()
        onPick(tab)
    }

    private fun paint() = views.forEach { (tab, view) ->
        val isSelected = tab == selected
        view.root.isSelected = isSelected
        view.imgTab.tintWith(if (isSelected) R.color.white else R.color.sc_ink_muted)
        view.lblTab.colourWith(if (isSelected) R.color.sc_ink else R.color.sc_ink_secondary)
        val statusColor = statusColors[tab] ?: R.color.sc_primary_strong
        view.lblTabStatus.colourWith(if (isSelected) statusColor else R.color.sc_ink_muted)
    }

    private fun fitTexts() {
        val anySize = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        val widest = views.values.maxOf { view ->
            view.root.measure(anySize, anySize)
            view.root.measuredWidth
        }
        val gap = row.resources.getDimensionPixelSize(R.dimen.six)
        val isSideBySide = widest <= (row.width - gap) / views.size
        row.orientation = if (isSideBySide) LinearLayout.HORIZONTAL else LinearLayout.VERTICAL
        views.values.forEach { view ->
            view.root.updateLayoutParams<LinearLayout.LayoutParams> {
                width = if (isSideBySide) 0 else LinearLayout.LayoutParams.MATCH_PARENT
                weight = if (isSideBySide) 1f else 0f
            }
        }
        views.values.last().root.updateLayoutParams<LinearLayout.LayoutParams> {
            marginStart = if (isSideBySide) gap else 0
            topMargin = if (isSideBySide) 0 else gap
        }
    }
}
