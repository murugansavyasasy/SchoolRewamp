package com.vs.schoolmessenger.Parent.ExamMarks.ViewMarksAdapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.MarkBarView
import com.vs.schoolmessenger.Parent.ClassTestMark.largeMark
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.Parent.ExamMarks.ExamMarkResultsModel.Group
import com.vs.schoolmessenger.Parent.ExamMarks.ExamMarkResultsModel.SubjectMark
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.databinding.ExamMarkRecycledetailBinding

/** One line of the marks page. [level] 0 is a subject or a group, 1 is a part of it, 2 a rubric of that part. */
class MarkLine(
    val level: Int, val name: String?, val mark: String?, val maxMark: String? = null, val bar: MarkBarView.Part? = null
)

/** A subject with its split marks and their rubrics. One split or rubric alone says the same as the line above it. */
fun SubjectMark.toLines(): List<MarkLine> {
    val percent = percentage?.replace("%", "")?.trim()?.toFloatOrNull()
    val bar = percent?.let { MarkBarView.Part(it / 100, colorOf(it)) }
    val parts = split.orEmpty().takeIf { it.size > 1 }.orEmpty().flatMap { part ->
        val rubrics = part.rubrics.orEmpty().takeIf { it.size > 1 }.orEmpty()
        listOf(MarkLine(1, part.name, part.mark_obtained, part.max_mark)) +
            rubrics.map { MarkLine(2, it.name, it.mark_obtained, it.max_mark) }
    }
    return listOf(MarkLine(0, name, mark_obtained, max_mark, bar)) + parts
}

fun Group.toLines(): List<MarkLine> = listOf(MarkLine(0, name, mark)) +
    subjects.orEmpty().takeIf { it.size > 1 }.orEmpty().map { MarkLine(1, it.name, it.mark) }

private fun colorOf(percent: Float): Int = when {
    percent <= 50 -> R.color.sc_danger
    percent <= 75 -> R.color.sc_amber_dark
    else -> R.color.sc_success
}

class ExamMarkResultsAdapter(private val lines: List<MarkLine>) :
    RecyclerView.Adapter<ExamMarkResultsAdapter.LineHolder>() {

    override fun getItemCount(): Int = lines.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): LineHolder {
        val binding = ExamMarkRecycledetailBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        binding.lytNameAndMark.stackOnLargeText()
        return LineHolder(binding)
    }

    override fun onBindViewHolder(holder: LineHolder, position: Int) = holder.bind(position)

    inner class LineHolder(private val binding: ExamMarkRecycledetailBinding) : RecyclerView.ViewHolder(binding.root) {
        fun bind(position: Int) = with(binding) {
            val line = lines[position]
            val isMain = line.level == 0
            lytMain.isVisible = isMain
            lytPart.isVisible = !isMain
            if (isMain) {
                lblName.text = line.name
                lblMark.text = root.context.largeMark(line.mark, line.maxMark)
                barMark.isVisible = line.bar != null
                barMark.show(listOfNotNull(line.bar))
            } else {
                lblPart.text = line.name
                lblPartMark.text = line.asText()
                lytPart.updateLayoutParams<ViewGroup.MarginLayoutParams> {
                    marginStart = (line.level - 1) * root.resources.getDimensionPixelSize(R.dimen.sixteen)
                }
            }
            lineBottom.isVisible = lines.getOrNull(position + 1)?.level.let { it == null || it == 0 }
        }
    }

    private fun MarkLine.asText(): String? =
        leftToRight(listOf(mark, maxMark).filterNot { it.isNullOrBlank() }.joinToString(" / "))
}
