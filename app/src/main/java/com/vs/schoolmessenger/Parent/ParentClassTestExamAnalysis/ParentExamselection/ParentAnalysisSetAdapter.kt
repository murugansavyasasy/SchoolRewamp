package com.vs.schoolmessenger.Parent.ParentClassTestExamAnalysis.ParentExamselection

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.ExamReview.AnalysisSetResponseModel.AnalysisSet
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.databinding.ItemParentAnalysisSetBinding

class ParentAnalysisSetAdapter(
    private val onPicked: (AnalysisSet) -> Unit
) : RecyclerView.Adapter<ParentAnalysisSetAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemParentAnalysisSetBinding) : RecyclerView.ViewHolder(binding.root)

    private var sets = emptyList<AnalysisSet>()
    private var picked = RecyclerView.NO_POSITION

    @SuppressLint("NotifyDataSetChanged") // the list is loaded as a whole
    fun show(sets: List<AnalysisSet>) {
        this.sets = sets
        picked = RecyclerView.NO_POSITION
        notifyDataSetChanged()
    }

    override fun getItemCount() = sets.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemParentAnalysisSetBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.binding.run {
        val set = sets[position]
        val context = root.context
        // Gson leaves the list null when the API does not send it
        val tests = set.class_tests.orEmpty().mapIndexed { index, test ->
            context.getString(R.string.sc_ct_numbered, index + 1, test.examName)
        }
        lblSetName.text = set.setName
        lblTests.showOrHide(context.joinWithLine(tests))
        root.isSelected = position == picked
        root.setOnClickListener { pick(holder.bindingAdapterPosition) }
    }

    private fun pick(position: Int) {
        if (position == RecyclerView.NO_POSITION || position == picked) return
        val before = picked
        picked = position
        if (before != RecyclerView.NO_POSITION) notifyItemChanged(before)
        notifyItemChanged(position)
        onPicked(sets[position])
    }
}
