package com.vs.schoolmessenger.Parent.ClassTestMark.Adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.DataClass.MarkSubjectData
import com.vs.schoolmessenger.Parent.ClassTestMark.plain
import com.vs.schoolmessenger.Parent.ClassTestMark.scoredOf
import com.vs.schoolmessenger.Parent.ClassTestMark.show
import com.vs.schoolmessenger.Parent.ClassTestMark.shareOf
import com.vs.schoolmessenger.Parent.ClassTestMark.toTestMark
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.databinding.ItemMarkActivityBinding
import com.vs.schoolmessenger.databinding.ItemMarkSubjectBinding

class MarksReportAdapter(
    private val subjects: List<MarkSubjectData>
) : RecyclerView.Adapter<MarksReportAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemMarkSubjectBinding) : RecyclerView.ViewHolder(binding.root)

    override fun getItemCount() = subjects.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemMarkSubjectBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.binding.run {
        val context = root.context
        val subject = subjects[position]
        val marks = subject.activities.orEmpty().map { it.toTestMark() }
        val scored = marks.mapNotNull { it.scored }.sumOf { it }
        val max = marks.mapNotNull { it.max }.sumOf { it }

        tvSubjectName.text = subject.subjectName
        tvSubjectPercentage.text =
            context.getString(R.string.one_view_percent, (shareOf(scored, max) * 100).toInt().toString())
        tvSubjectTotal.text = context.scoredOf(scored.plain(), max.plain())

        lytColumns.isVisible = !context.isLargeText // the marks then stand below the names
        activitiesContainer.removeAllViews()
        marks.forEachIndexed { index, mark ->
            ItemMarkActivityBinding.inflate(LayoutInflater.from(context), activitiesContainer, true)
                .show(index + 1, mark)
        }
    }
}
