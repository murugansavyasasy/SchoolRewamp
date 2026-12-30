package com.vs.schoolmessenger.Parent.Communication

import android.view.LayoutInflater
import android.widget.LinearLayout
import android.widget.TextView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.databinding.ItemLessonPlanStatusBinding

/** Two chips before the last one of [chipRow]: only voice or only text messages. A second tap shows both again. */
class MessageTypeFilter(private val chipRow: LinearLayout, private val onChange: () -> Unit) {

    private var type: String? = null // null for both

    private val chips: Map<String, TextView> =
        listOf(Constant.VOICE to R.string.voice, Constant.TEXT to R.string.text).associate { (item, label) ->
            val chip = ItemLessonPlanStatusBinding.inflate(LayoutInflater.from(chipRow.context), chipRow, false).root
            chip.setText(label)
            chip.setOnClickListener { choose(item.takeUnless { it == type }) }
            chipRow.addView(chip, chipRow.childCount - 1)
            item to chip
        }

    fun fits(message: VoiceData) = type == null || message.type == type

    fun reset() = choose(null)

    private fun choose(newType: String?) {
        type = newType
        chips.forEach { (item, chip) -> chip.isSelected = item == newType }
        onChange()
    }
}
