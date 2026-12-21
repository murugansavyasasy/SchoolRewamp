package com.vs.schoolmessenger.Utils

import android.widget.TextView
import com.vs.schoolmessenger.R

/** Reusable toggle chip (style SC.Chip.Toggle): selected state plus a leading tick when selected. */
object ChipToggle {
    fun bind(chip: TextView, selected: Boolean) {
        chip.isSelected = selected
        chip.setCompoundDrawablesRelativeWithIntrinsicBounds(
            if (selected) R.drawable.sc_chip_tick else 0, 0, 0, 0
        )
    }
}
