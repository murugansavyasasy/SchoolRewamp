package com.vs.schoolmessenger.School.ClassTest.Subject.ActivityClass

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.ClassTest.Class.Models.SelectedSubject
import com.vs.schoolmessenger.School.ClassTest.Subject.ModelClass.SectionDataDetail
import com.vs.schoolmessenger.School.ClassTest.Subject.ModelClass.SubjectDataDetail
import com.vs.schoolmessenger.Utils.ChipToggle
import com.vs.schoolmessenger.databinding.ItemLibraryFilterChipBinding
import com.vs.schoolmessenger.databinding.ItemSectionSubjectsBinding

/** Each section with its subjects as chips. The same subject can be chosen in one section and not in another. */
class SubjectAdapter(
    private val sections: List<SectionDataDetail>, private val onChanged: () -> Unit
) : RecyclerView.Adapter<SubjectAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemSectionSubjectsBinding) : RecyclerView.ViewHolder(binding.root)

    private val chosenIds = mutableSetOf<Pair<String, String>>() // section and subject

    val total = sections.sumOf { it.own.size }

    /** In the order of the list, not in the order of the taps. */
    val chosen: List<SelectedSubject>
        get() = sections.flatMap { section ->
            section.own.filter { section.section_id to it.id in chosenIds }.map {
                SelectedSubject(it.id, it.name, section.section_id, section.section_name)
            }
        }

    override fun getItemCount() = sections.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemSectionSubjectsBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.binding.run {
        val section = sections[position]
        lblSection.text = root.context.getString(R.string.section, section.section_name)
        showChosen(section)
        lytSubjects.removeAllViews()
        section.own.forEach { subject ->
            val chip = ItemLibraryFilterChipBinding.inflate(LayoutInflater.from(root.context), lytSubjects, true).root
            val key = section.section_id to subject.id
            chip.text = subject.name
            ChipToggle.bind(chip, key in chosenIds)
            chip.setOnClickListener {
                if (!chosenIds.remove(key)) chosenIds.add(key)
                ChipToggle.bind(it as TextView, key in chosenIds)
                showChosen(section)
                onChanged()
            }
        }
    }

    private fun ItemSectionSubjectsBinding.showChosen(section: SectionDataDetail) {
        val count = section.own.count { section.section_id to it.id in chosenIds }
        lblChosen.text = root.context.getString(R.string.sc_tour_step, count, section.own.size)
    }

    // Gson leaves the list null when the API does not send it
    private val SectionDataDetail.own: List<SubjectDataDetail>
        get() = (subjects as List<SubjectDataDetail>?).orEmpty()
}
