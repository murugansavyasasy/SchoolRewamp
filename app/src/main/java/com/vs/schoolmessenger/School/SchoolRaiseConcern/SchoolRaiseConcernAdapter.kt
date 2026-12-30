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

/** The concerns of the parents; the buttons are there when the API allows them. */
class SchoolRaiseConcernAdapter(
    private val onAcknowledge: (Concern) -> Unit,
    private val onTakeAction: (Concern) -> Unit,
    private val onOpenStep: (ConcernStepKind, ConcernStep) -> Unit
) : ListAdapter<Concern, SchoolRaiseConcernAdapter.Holder>(SameConcern) {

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

        btnAcknowledge.isVisible = concern.canAcknowledge
        btnAcknowledge.setOnClickListener { onAcknowledge(concern) }
        btnTakeAction.isVisible = concern.canTakeAction
        btnTakeAction.setOnClickListener { onTakeAction(concern) }
        lytButtons.isVisible = concern.canAcknowledge || concern.canTakeAction
    }

    private object SameConcern : DiffUtil.ItemCallback<Concern>() {
        override fun areItemsTheSame(oldItem: Concern, newItem: Concern) = oldItem.id == newItem.id
        override fun areContentsTheSame(oldItem: Concern, newItem: Concern) = oldItem == newItem
    }
}
