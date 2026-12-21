package com.vs.schoolmessenger.Utils

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Communication.CommunicationSchool
import com.vs.schoolmessenger.databinding.LayoutMsgPassCardBinding
import com.vs.schoolmessenger.databinding.LayoutMsgStepsBinding

/** Messages 3-step bar (layout_msg_steps): steps before [current] are done, [current] is highlighted. */
object MessagesSteps {
    fun show(steps: LayoutMsgStepsBinding, current: Int) {
        val context = steps.root.context
        val bars = listOf(steps.viewStep1, steps.viewStep2, steps.viewStep3)
        val labels = listOf(steps.lblStep1, steps.lblStep2, steps.lblStep3)
        bars.forEachIndexed { i, bar ->
            val step = i + 1
            val color = when {
                step < current -> R.color.PrimaryColor
                step == current -> R.color.sc_primary_strong
                else -> R.color.sc_tile_stroke
            }
            bar.backgroundTintList = ContextCompat.getColorStateList(context, color)
            style(labels[i], step, current)
        }
    }

    /** Fills the Messages pass card from the message saved on the compose step (Constant.isVoiceSendingData /
     *  isTextSendingData); Edit returns to that compose screen. */
    fun bindPassCard(activity: Activity, card: LayoutMsgPassCardBinding) {
        card.root.visibility = View.VISIBLE
        when (Constant.isCommunicationType) {
            3 -> {
                card.imgPassIcon.setImageResource(R.drawable.ic_sc_text_aa_duo)
                card.lblPassTitle.text = Constant.isTextSendingData?.isTitle.orEmpty()
                card.lblPassSub.text = activity.getString(R.string.text_message)
            }

            else -> {
                val voice = Constant.isVoiceSendingData
                card.imgPassIcon.setImageResource(R.drawable.ic_sc_microphone_duo)
                card.lblPassTitle.text = voice?.title.orEmpty()
                card.lblPassSub.text = activity.getString(
                    when {
                        voice?.isScheduleCall == true -> R.string.sc_msg_pass_scheduled
                        voice?.isEmergency == true -> R.string.sc_msg_pass_emergency
                        else -> R.string.sc_msg_pass_instant
                    }
                )
            }
        }
        card.imgPassEdit.setOnClickListener {
            activity.startActivity(
                Intent(activity, CommunicationSchool::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            )
        }
    }

    /** Messages review: fills the ticket in alert_popup (From you, To the school, the message) and labels
     *  the confirm button "Yes, send". [toTitle] / [toSub] describe where it goes. */
    fun fillReviewTicket(activity: Activity, dialogView: View, toTitle: String, toSub: String?) {
        val staff = SharedPreference.getStaffDetails(activity)
        dialogView.findViewById<View>(R.id.lnrMsgTicket)?.visibility = View.VISIBLE
        dialogView.findViewById<TextView>(R.id.lblTicketFrom)?.text = staff?.name.orEmpty()
        dialogView.findViewById<TextView>(R.id.lblTicketFromSub)?.text = staff?.role.orEmpty()
        dialogView.findViewById<TextView>(R.id.lblTicketTo)?.text = toTitle
        dialogView.findViewById<TextView>(R.id.lblTicketToSub)?.apply {
            text = toSub.orEmpty()
            visibility = if (toSub.isNullOrBlank()) View.GONE else View.VISIBLE
        }
        val kind: String
        val title: String
        if (Constant.isCommunicationType == 3) {
            kind = activity.getString(R.string.text_message)
            title = Constant.isTextSendingData?.isTitle.orEmpty()
        } else {
            val voice = Constant.isVoiceSendingData
            kind = activity.getString(
                when {
                    voice?.isScheduleCall == true -> R.string.sc_msg_pass_scheduled
                    voice?.isEmergency == true -> R.string.sc_msg_pass_emergency
                    else -> R.string.sc_msg_pass_instant
                }
            )
            title = voice?.title.orEmpty()
        }
        dialogView.findViewById<TextView>(R.id.lblTicketKind)?.text = kind
        dialogView.findViewById<TextView>(R.id.lblTicketTitle)?.text = title
        dialogView.findViewById<TextView>(R.id.btnOk)?.text = activity.getString(R.string.sc_msg_yes_send)
    }

    private fun style(label: TextView, step: Int, current: Int) {
        val context = label.context
        label.setTextColor(
            ContextCompat.getColor(
                context, when {
                    step < current -> R.color.sc_ink
                    step == current -> R.color.sc_primary_strong
                    else -> R.color.sc_ink_secondary
                }
            )
        )
        label.typeface = ResourcesCompat.getFont(
            context, if (step == current) R.font.anek_latin_bold else R.font.anek_latin_medium
        ) ?: Typeface.DEFAULT
    }
}
