package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.OneView

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Listener.OneViewSectionClickListener
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.OneView.OneViewSection
import com.vs.schoolmessenger.databinding.ItemOneViewSectionBinding

// 4-column grid of section tiles (Profile, Fee, Exam, ...)
class OneViewSectionAdapter(
    private val sections: List<OneViewSection>,
    private val listener: OneViewSectionClickListener
) : RecyclerView.Adapter<OneViewSectionAdapter.SectionViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SectionViewHolder {
        val binding = ItemOneViewSectionBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return SectionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SectionViewHolder, position: Int) {
        holder.bind(sections[position])
    }

    override fun getItemCount(): Int = sections.size

    inner class SectionViewHolder(private val binding: ItemOneViewSectionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(section: OneViewSection) {
            binding.imgSectionIcon.setImageResource(section.iconRes)
            binding.lblSectionName.setText(section.titleRes)
            binding.lytSection.setOnClickListener { listener.onSectionClick(section) }
        }
    }
}
