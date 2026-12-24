package com.vs.schoolmessenger.School.DailyCollection.FeeDiscount.Helper

import android.content.Context
import android.text.style.ForegroundColorSpan
import androidx.core.content.ContextCompat
import androidx.core.text.buildSpannedString
import androidx.core.text.inSpans
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.ScSpinnerAdapter

/** Simple id/name pair used by Type, Discount type, Class and Section dropdowns. */
data class FilterOption(val id: String, val name: String, val type: String? = null)

/** Type, discount type, class and section dropdowns. With [showType] a row reads: name (type), the type in grey. */
class FilterDropDownAdapter(context: Context, items: List<FilterOption>, showType: Boolean = false) :
    ScSpinnerAdapter<FilterOption>(context, items, label = { labelOf(context, it, showType) }) {

    private companion object {
        fun labelOf(context: Context, option: FilterOption, showType: Boolean): CharSequence {
            val type = option.type
            if (!showType || type.isNullOrBlank()) return option.name
            return buildSpannedString {
                append(option.name)
                inSpans(ForegroundColorSpan(ContextCompat.getColor(context, R.color.sc_ink_secondary))) {
                    append(" (${type.uppercase()})")
                }
            }
        }
    }
}
