package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.OneView

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Profile.OneViewSiblingData
import com.vs.schoolmessenger.databinding.ItemOneViewSiblingBinding

// "Sibling in this school" rows inside the Family card
class OneViewSiblingAdapter(
    private val siblings: List<OneViewSiblingData>
) : RecyclerView.Adapter<OneViewSiblingAdapter.SiblingViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SiblingViewHolder {
        val binding = ItemOneViewSiblingBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return SiblingViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SiblingViewHolder, position: Int) {
        holder.bind(siblings[position])
    }

    override fun getItemCount(): Int = siblings.size

    class SiblingViewHolder(private val binding: ItemOneViewSiblingBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(data: OneViewSiblingData) {
            val name = listOf(data.student_name, data.last_name)
                .filterNot { it.isNullOrBlank() }
                .joinToString(" ")
            val classSection = listOf(data.class_name, data.section_name)
                .filterNot { it.isNullOrBlank() }
                .joinToString(" – ")
            binding.lblSiblingDetails.text = listOf(name, classSection)
                .filter { it.isNotBlank() }
                .joinToString(" · ")
        }
    }
}
