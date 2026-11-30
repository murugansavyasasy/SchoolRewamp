package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Exam

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Exam.OneViewExamCardItem
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewExamBinder
import com.vs.schoolmessenger.databinding.ItemOneViewExamCardBinding

/**
 * Exam / term cards on the Exam overview. Exam cards show a chevron and open the detail
 * screen ([onExamClick] with the index into data.exams); term cards are not tappable.
 */
class OneViewExamCardAdapter(
    private val items: List<OneViewExamCardItem>,
    private val onExamClick: ((Int) -> Unit)? = null
) : RecyclerView.Adapter<OneViewExamCardAdapter.CardViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): CardViewHolder {
        val binding = ItemOneViewExamCardBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return CardViewHolder(binding)
    }

    override fun onBindViewHolder(holder: CardViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    inner class CardViewHolder(private val binding: ItemOneViewExamCardBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(item: OneViewExamCardItem) {
            binding.lblCardName.text = item.name
            binding.lblCardTerm.text = item.term
            binding.lblCardTerm.visibility = if (item.term.isBlank()) View.GONE else View.VISIBLE
            binding.lblCardPercent.text = item.percent

            binding.lblCardGrade.text = item.grade
            binding.lblCardGrade.visibility = if (item.grade.isBlank()) View.GONE else View.VISIBLE
            binding.lblCardRank.text = item.rank.orEmpty()
            binding.lblCardRank.visibility = if (item.rank.isNullOrBlank()) View.GONE else View.VISIBLE
            OneViewExamBinder.bindResultPill(binding.pillCardResult, item.result)

            binding.lblCardLine.text = item.line

            val clickable = item.examIndex != null && onExamClick != null
            binding.imgCardChevron.visibility = if (clickable) View.VISIBLE else View.GONE
            if (clickable) {
                binding.lytExamCard.setOnClickListener { onExamClick?.invoke(item.examIndex!!) }
            } else {
                binding.lytExamCard.setOnClickListener(null)
                binding.lytExamCard.isClickable = false
            }
        }
    }
}
