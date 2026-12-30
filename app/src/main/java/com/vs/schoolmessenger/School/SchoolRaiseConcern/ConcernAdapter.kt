package com.vs.schoolmessenger.School.SchoolRaiseConcern

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.LeaveRequests.showInitials
import com.vs.schoolmessenger.databinding.ItemSchoolConcernBinding

/** Concerns of parents. A button is there when the API allows it and the page has an [actions] entry for it. */
class ConcernAdapter(
    private val actions: Map<ConcernButton, (Concern) -> Unit>,
    private val onOpenStep: (ConcernStepKind, ConcernStep) -> Unit
) : ListAdapter<Concern, ConcernAdapter.Holder>(SameConcern) {

    class Holder(val binding: ItemSchoolConcernBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        Holder(ItemSchoolConcernBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: Holder, position: Int) = holder.binding.run {
        val concern = getItem(position)
        lblInitials.showInitials(concern.studentName)
        lblName.text = concern.studentName
        lblClass.text = concern.className
        lblClass.isVisible = concern.className.isNotEmpty()
        status.showConcernStatus(concern.status)

        lblType.text = concern.type
        lblType.isVisible = concern.type.isNotEmpty()
        lblDescription.text = concern.description
        lblDescription.isVisible = concern.description.isNotEmpty()
        lytFiles.showConcernFiles(concern.files)
        lblRaisedOn.text = "${root.context.getString(R.string.Raised_on)} ${leftToRight(concern.raisedOn).orEmpty()}"
        lblRaisedOn.isVisible = concern.raisedOn.isNotEmpty()

        acknowledgement.show(ConcernStepKind.ACKNOWLEDGEMENT, concern.acknowledgement) {
            onOpenStep(ConcernStepKind.ACKNOWLEDGEMENT, it)
        }
        action.show(ConcernStepKind.ACTION, concern.action) { onOpenStep(ConcernStepKind.ACTION, it) }
        viewStepLine.isVisible = concern.acknowledgement != null && concern.action != null
        lytSteps.isVisible = concern.acknowledgement != null || concern.action != null

        val buttons = mapOf(
            ConcernButton.ACKNOWLEDGE to btnAcknowledge, ConcernButton.TAKE_ACTION to btnTakeAction,
            ConcernButton.DELETE to btnDelete
        )
        buttons.forEach { (button, view) ->
            val action = actions[button].takeIf { button in concern.buttons }
            view.isVisible = action != null
            view.setOnClickListener { action?.invoke(concern) }
        }
        lytButtons.isVisible = buttons.values.any { it.isVisible }
    }

    private object SameConcern : DiffUtil.ItemCallback<Concern>() {
        override fun areItemsTheSame(oldItem: Concern, newItem: Concern) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Concern, newItem: Concern) = oldItem == newItem
    }
}
