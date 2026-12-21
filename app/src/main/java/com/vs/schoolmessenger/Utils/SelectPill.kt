package com.vs.schoolmessenger.Utils

import android.widget.TextView
import com.vs.schoolmessenger.R

/** Reusable Select / Selected pill (style SC.Pill.Select): brand fill, tick and "Selected" when chosen. */
object SelectPill {
    fun bind(pill: TextView, selected: Boolean) {
        pill.isSelected = selected
        pill.setText(if (selected) R.string.sc_selected else R.string.sc_select)
        pill.setCompoundDrawablesRelativeWithIntrinsicBounds(
            if (selected) R.drawable.sc_pill_select_check else 0, 0, 0, 0
        )
    }
}
