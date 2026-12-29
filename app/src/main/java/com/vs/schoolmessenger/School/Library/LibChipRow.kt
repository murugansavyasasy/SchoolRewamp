package com.vs.schoolmessenger.School.Library

import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import com.vs.schoolmessenger.databinding.ItemLibraryFilterChipBinding

/** Chips of which one is chosen, each with how many fit it: "All 2", "Overdue 1". The first one is chosen at the start. */
class LibChipRow<K>(
    private val container: LinearLayout, items: List<Pair<K, Int>>, private val onChosen: () -> Unit
) {
    private class Chip(@StringRes val name: Int, val view: TextView)

    private val chips: Map<K, Chip> = items.associate { (key, name) -> key to Chip(name, addChip(key)) }

    var chosen: K = items.first().first
        private set

    init {
        choose(chosen)
    }

    private fun addChip(key: K): TextView {
        val chip = ItemLibraryFilterChipBinding.inflate(LayoutInflater.from(container.context), container, false).root
        container.addView(chip)
        chip.setOnClickListener {
            if (chosen == key) return@setOnClickListener
            choose(key)
            onChosen()
        }
        return chip
    }

    fun choose(key: K) {
        chosen = key
        chips.forEach { (other, chip) -> chip.view.isSelected = other == key }
    }

    fun show(key: K, count: Int, isVisible: Boolean = true) {
        val chip = chips[key] ?: return
        chip.view.text = listOf(container.context.getString(chip.name), count).joinToString(" ")
        chip.view.isVisible = isVisible
    }
}
