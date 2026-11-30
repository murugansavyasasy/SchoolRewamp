package com.vs.schoolmessenger.School.Library

import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.databinding.ItemLibraryFilterChipBinding

/**
 * Single-select row of pill chips ("All 2", "Overdue 1", ...).
 * Selected chip = dark navy, others = white with outline.
 */
class LibChipRow<K>(
    private val container: LinearLayout,
    items: List<Pair<K, String>>,
    initial: K,
    private val onSelected: (K) -> Unit
) {
    private val chips = LinkedHashMap<K, ItemLibraryFilterChipBinding>()

    var selected: K = initial
        private set

    init {
        container.removeAllViews()
        val inflater = LayoutInflater.from(container.context)
        items.forEach { (key, label) ->
            val chip = ItemLibraryFilterChipBinding.inflate(inflater, container, false)
            chip.tvChipLabel.text = label
            chip.root.setOnClickListener {
                if (selected == key) return@setOnClickListener
                select(key)
                onSelected(key)
            }
            container.addView(chip.root)
            chips[key] = chip
        }
        select(initial)
    }

    fun select(key: K) {
        selected = key
        val c = container.context
        chips.forEach { (k, chip) ->
            val on = k == key
            chip.root.setBackgroundResource(if (on) R.drawable.lib_bg_pill else R.drawable.lib_bg_pill_outline)
            chip.root.backgroundTintList =
                if (on) ColorStateList.valueOf(ContextCompat.getColor(c, R.color.lib_navy)) else null
            chip.tvChipLabel.setTextColor(
                ContextCompat.getColor(c, if (on) android.R.color.white else R.color.lib_neutral_text)
            )
            chip.tvChipCount.setTextColor(
                ContextCompat.getColor(c, if (on) R.color.lib_bar_onloan else R.color.lib_text_secondary)
            )
        }
    }

    fun setVisible(key: K, visible: Boolean) {
        chips[key]?.root?.visibility = if (visible) android.view.View.VISIBLE else android.view.View.GONE
    }

    fun setCount(key: K, count: Int) {
        chips[key]?.tvChipCount?.text = count.toString()
    }
}
