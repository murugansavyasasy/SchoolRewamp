package com.vs.schoolmessenger.School.LeaveRequests

import android.view.LayoutInflater
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import androidx.core.view.doOnNextLayout
import androidx.core.view.isInvisible
import androidx.core.view.updateLayoutParams
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.databinding.ItemLeaveTabBinding

/** The status tabs in [row]: equally wide, and wider than the screen (so [scroll] moves) when a label needs it. */
class LeaveTabs(
    private val scroll: HorizontalScrollView,
    private val row: LinearLayout,
    private val onPick: () -> Unit
) {
    var selected = LeaveTab.ALL
        private set

    private val views = LeaveTab.values().associateWith { tab ->
        ItemLeaveTabBinding.inflate(LayoutInflater.from(row.context), row, false).apply {
            row.addView(root)
            lblTab.setText(tab.label)
            imgTab.setImageResource(tab.icon)
            viewTabBar.softenWith(tab.strong)
            root.setOnClickListener { pick(tab) }
        }
    }

    init {
        paint()
        scroll.addOnLayoutChangeListener { _, left, _, right, _, oldLeft, _, oldRight, _ ->
            if (right - left != oldRight - oldLeft) scroll.post { shareWidth() }
        }
    }

    private fun pick(tab: LeaveTab) {
        if (tab == selected) return
        selected = tab
        paint()
        showSelected()
        onPick()
    }

    private fun paint() = views.forEach { (tab, view) ->
        val isSelected = tab == selected
        view.root.isSelected = isSelected
        view.root.softenWith(if (isSelected) tab.soft else R.color.white)
        view.lblTab.colourWith(if (isSelected) tab.strong else R.color.sc_ink_secondary)
        view.imgTab.tintWith(if (isSelected) tab.strong else R.color.sc_ink_secondary)
        view.viewTabBar.isInvisible = !isSelected
    }

    private fun shareWidth() {
        val anySize = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        val widest = views.values.maxOf { view ->
            view.root.measure(anySize, anySize)
            view.root.measuredWidth
        }
        val share = (scroll.width - scroll.paddingStart - scroll.paddingEnd) / views.size
        views.values.forEach { view ->
            view.root.updateLayoutParams<LinearLayout.LayoutParams> { width = maxOf(widest, share) }
        }
        row.doOnNextLayout { scroll.post { showSelected() } }
    }

    /** Moves the chosen tab to the middle when the tabs are wider than the screen. */
    private fun showSelected() {
        val tab = views.getValue(selected).root
        scroll.smoothScrollTo(tab.left - (scroll.width - tab.width) / 2, 0)
    }
}
