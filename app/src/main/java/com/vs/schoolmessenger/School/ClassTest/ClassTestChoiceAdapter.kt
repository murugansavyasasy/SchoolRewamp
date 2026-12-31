package com.vs.schoolmessenger.School.ClassTest

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.databinding.ItemClassChoiceBinding

/** One tile: a standard or a section. */
data class ClassTestChoice(val id: String, val name: String, val detail: String? = null)

/** Tiles to choose from: one of them when [isSingle], otherwise as many as needed. */
class ClassTestChoiceAdapter(
    private val isSingle: Boolean, private val onChanged: () -> Unit = {}
) : RecyclerView.Adapter<ClassTestChoiceAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemClassChoiceBinding) : RecyclerView.ViewHolder(binding.root)

    private var choices = emptyList<ClassTestChoice>()
    val pickedIds = mutableSetOf<String>()

    @SuppressLint("NotifyDataSetChanged") // the list is loaded as a whole
    fun show(choices: List<ClassTestChoice>, pickedId: String? = null) {
        this.choices = choices
        pickedIds.clear()
        pickedId?.let(pickedIds::add)
        notifyDataSetChanged()
        onChanged()
    }

    override fun getItemCount() = choices.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        ViewHolder(ItemClassChoiceBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: ViewHolder, position: Int) = holder.binding.run {
        val choice = choices[position]
        val isPicked = choice.id in pickedIds
        lblName.text = choice.name
        lblDetail.showOrHide(choice.detail)
        lytChoice.isActivated = isPicked // the look of the tile
        lytChoice.isSelected = isPicked // what a screen reader says
        lytChoice.setOnClickListener { pick(choice.id) }
    }

    private fun pick(id: String) {
        val before = pickedIds.toSet()
        if (isSingle) pickedIds.clear()
        if (id in before && !isSingle) pickedIds.remove(id) else pickedIds.add(id)
        choices.forEachIndexed { index, choice ->
            if ((choice.id in before) != (choice.id in pickedIds)) notifyItemChanged(index)
        }
        onChanged()
    }
}
