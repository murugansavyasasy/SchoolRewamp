package com.vs.schoolmessenger.School.AbsenteesReport.Adapter

import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.view.children
import androidx.core.view.isInvisible
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.AbsenteesReport.Model.ClassWise
import com.vs.schoolmessenger.School.AbsenteesReport.Model.SectionWise
import com.vs.schoolmessenger.Utils.AppColors
import com.vs.schoolmessenger.databinding.AbsenteesDetailListBinding

/** Sections with absentees on one day. One section fills the row; more become cards to swipe, the picked one ringed. */
class AbsenteesReportDetailAdapter(
    private val sections: List<Pair<ClassWise, SectionWise>>,
    private val onSectionPicked: (ClassWise, SectionWise) -> Unit
) : RecyclerView.Adapter<AbsenteesReportDetailAdapter.SectionViewHolder>() {

    private var selectedPosition = 0

    class SectionViewHolder(val binding: AbsenteesDetailListBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SectionViewHolder {
        val binding = AbsenteesDetailListBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        // With a very large font three equal columns would break the words
        val isLargeFont = parent.resources.configuration.fontScale > LARGE_FONT
        if (sections.size > 1 || isLargeFont) styleAsCard(binding, parent)
        return SectionViewHolder(binding)
    }

    /** A card is as wide as its text, so a class name is not broken in the middle of a word. */
    private fun styleAsCard(binding: AbsenteesDetailListBinding, parent: ViewGroup) {
        val card = binding.root
        val resources = card.resources
        val padding = resources.getDimensionPixelSize(R.dimen.sixteen)
        // The window width: the list itself has no width yet when the first card is made
        val room = resources.displayMetrics.widthPixels - parent.paddingStart - parent.paddingEnd
        card.setBackgroundResource(R.drawable.sc_option_card)
        card.setPadding(padding, padding, padding, padding)
        card.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            width = ViewGroup.LayoutParams.WRAP_CONTENT
            marginEnd = resources.getDimensionPixelSize(R.dimen.ten)
        }
        card.minimumWidth = (room * CARD_MIN_SHARE).toInt().coerceAtMost(resources.getDimensionPixelSize(R.dimen.three_hundred))
        binding.lnrSectionColumns.children.filterIsInstance<LinearLayout>().forEach { column ->
            column.updateLayoutParams { width = ViewGroup.LayoutParams.WRAP_CONTENT }
            // A reused card measures its new text only when the labels themselves wrap their content
            column.children.forEach { it.updateLayoutParams { width = ViewGroup.LayoutParams.WRAP_CONTENT } }
        }
        listOf(binding.lblSectionClass, binding.lblSectionName).forEach { it.maxWidth = room / 2 }
    }

    override fun getItemCount() = sections.size

    override fun onBindViewHolder(holder: SectionViewHolder, position: Int) = with(holder.binding) {
        val (classWise, section) = sections[position]
        lblSectionClass.text = classWise.class_name.orEmpty()
        lblSectionName.text = section.section_name.orEmpty()

        val absent = section.absentCount
        val total = section.studentCount
        val counts = if (total == null) "$absent" else "$absent / $total"
        lblSectionAbsent.text = SpannableString(counts).apply {
            setSpan(
                ForegroundColorSpan(AppColors.get(R.color.sc_danger)), 0, "$absent".length,
                Spanned.SPAN_EXCLUSIVE_EXCLUSIVE
            )
        }
        lnrSectionShare.isInvisible = total == null
        if (total != null) {
            setShare(viewShareAbsent, absent)
            setShare(viewSharePresent, total - absent)
        }

        root.isActivated = position == selectedPosition
        root.isSelected = position == selectedPosition
        root.setOnClickListener {
            val picked = holder.bindingAdapterPosition
            if (picked == RecyclerView.NO_POSITION) return@setOnClickListener
            val previous = selectedPosition
            selectedPosition = picked
            notifyItemChanged(previous)
            notifyItemChanged(picked)
            onSectionPicked(classWise, section)
        }
    }

    private fun setShare(view: View, count: Int) {
        view.isVisible = count > 0
        view.updateLayoutParams<LinearLayout.LayoutParams> { weight = count.toFloat() }
    }

    private companion object {
        /** Smallest part of the row one card takes. */
        const val CARD_MIN_SHARE = 0.7f
        const val LARGE_FONT = 1.5f
    }
}
