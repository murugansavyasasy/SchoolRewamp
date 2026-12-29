package com.vs.schoolmessenger.Parent.LSRW

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.showOrHide
import com.vs.schoolmessenger.Parent.LSRW.Model.SkillData
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Attachment.makeLinksTappable
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.School.QuizExam.showStartIcon
import com.vs.schoolmessenger.databinding.ItemSkillBinding

/** The LSRW skills the child got. */
class LSRWAdapter(private val onOpen: (SkillData) -> Unit) : RecyclerView.Adapter<LSRWAdapter.SkillHolder>() {

    private var skills = emptyList<SkillData>()
    private var highlighted: SkillData? = null

    @SuppressLint("NotifyDataSetChanged") // always a whole new list: loaded or searched
    fun show(list: List<SkillData>) {
        skills = list
        notifyDataSetChanged()
    }

    /** Gives [skill] another background, null takes it away. */
    fun highlight(skill: SkillData?) {
        val changed = listOfNotNull(highlighted, skill).map(skills::indexOf)
        highlighted = skill
        changed.filter { it >= 0 }.forEach(::notifyItemChanged)
    }

    override fun getItemCount() = skills.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        SkillHolder(ItemSkillBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: SkillHolder, position: Int) = holder.bind(skills[position])

    inner class SkillHolder(private val row: ItemSkillBinding) : RecyclerView.ViewHolder(row.root) {

        init {
            row.lytTop.stackOnLargeText()
            row.lytBottom.stackOnLargeText()
            row.lblSentBy.showStartIcon(R.drawable.ic_sc_tp_user, R.color.sc_ink_secondary, R.dimen.sixteen)
        }

        fun bind(skill: SkillData) {
            row.signSkill.skill = Skill.of(skill.activity_type)
            row.lblSubject.showOrHide(skill.subject)
            row.lblSkill.showOrHide(skill.activity_type)
            row.lblNew.isVisible = skill.is_unread
            row.lblTitle.showOrHide(skill.title?.trim())
            row.lblDescription.showOrHide(skill.description?.trim())
            row.lblDescription.makeLinksTappable()
            row.lblDescription.openLinksOnly()
            row.lblSentBy.text = skill.sent_by
            row.lblSentBy.alpha = if (skill.sent_by.isNullOrBlank()) 0f else 1f // its room keeps Start at the end
            val colour = if (skill === highlighted) R.color.sc_primary_soft else R.color.white
            row.root.setBackgroundColor(ContextCompat.getColor(itemView.context, colour))
            row.root.setOnClickListener { onOpen(skill) }
        }
    }
}
