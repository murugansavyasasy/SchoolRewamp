package com.vs.schoolmessenger.School.MarkYourAttendance

import androidx.core.view.isVisible
import com.vs.schoolmessenger.School.LeaveRequests.colourWith
import com.vs.schoolmessenger.School.LeaveRequests.softenWith
import com.vs.schoolmessenger.School.LeaveRequests.tintWith
import com.vs.schoolmessenger.databinding.PunchBoundaryBinding

/** The map with the school boundary, what it means for the staff member, and the button that fits. */
class PunchPage(private val binding: PunchBoundaryBinding, onAction: (PunchState) -> Unit) {

    private var state = PunchState.FINDING

    init {
        binding.btnAction.setOnClickListener { onAction(state) }
    }

    /** [message] is the answer of the API, shown instead of the usual title. */
    fun show(state: PunchState, message: String? = null) {
        this.state = state
        val context = binding.root.context
        binding.map.show(state.you, isFinding = state == PunchState.FINDING)
        binding.imgNote.softenWith(state.look.soft)
        binding.imgNote.tintWith(state.look.strong)
        binding.imgNote.setImageResource(state.look.icon)
        binding.lblTitle.colourWith(state.look.strong)
        binding.lblTitle.text = message?.trim()?.ifEmpty { null } ?: context.getString(state.title)
        binding.lblHelp.isVisible = state.help != null
        state.help?.let { binding.lblHelp.text = context.getText(it) } // getText keeps the bold part
        binding.btnAction.isVisible = state.action != null
        state.action?.let(binding.lblAction::setText)
        binding.imgAction.isVisible = state == PunchState.INSIDE
    }
}
