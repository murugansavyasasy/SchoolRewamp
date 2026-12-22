package com.vs.schoolmessenger.Utils

import android.app.Activity
import android.content.Intent
import android.graphics.Typeface
import android.media.MediaMetadataRetriever
import android.view.View
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Communication.CommunicationSchool
import com.vs.schoolmessenger.databinding.LayoutMsgPassCardBinding
import com.vs.schoolmessenger.databinding.LayoutMsgReviewBinding
import com.vs.schoolmessenger.databinding.LayoutMsgStepsBinding
import java.util.Locale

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
                val kind = activity.getString(
                    when {
                        voice?.isScheduleCall == true -> R.string.sc_msg_pass_scheduled
                        voice?.isEmergency == true -> R.string.sc_msg_pass_emergency
                        else -> R.string.sc_msg_pass_instant
                    }
                )
                card.lblPassSub.text = kind
                loadClipLength(activity, voice?.isAwsUrl) { length ->
                    if (length != null) card.lblPassSub.text = activity.getString(R.string.sc_msg_pass_with_length, kind, length)
                }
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

    /** Review screen, message part: From (signed-in staff), type, title, when and clip length. */
    fun fillReviewMessage(activity: Activity, review: LayoutMsgReviewBinding) {
        val staff = SharedPreference.getStaffDetails(activity)
        review.lblReviewFrom.text = staff?.name.orEmpty()
        review.lblReviewFromSub.text = staff?.role.orEmpty()
        if (Constant.isCommunicationType == 3) {
            review.lblReviewKind.text = activity.getString(R.string.text_message)
            review.lblReviewTitle.text = Constant.isTextSendingData?.isTitle.orEmpty()
            review.lnrReviewWhen.visibility = View.GONE
        } else {
            val voice = Constant.isVoiceSendingData
            review.lblReviewKind.text = activity.getString(
                if (voice?.isEmergency == true) R.string.emergency_call else R.string.sc_msg_voice_call
            )
            review.lblReviewTitle.text = voice?.title.orEmpty()
            review.lnrReviewWhen.visibility = View.VISIBLE
            review.lblReviewWhen.text = activity.getString(
                if (voice?.isScheduleCall == true) R.string.sc_msg_scheduled else R.string.sc_msg_instant
            )
            review.lblReviewLength.visibility = View.GONE
            loadClipLength(activity, voice?.isAwsUrl) { length ->
                review.lblReviewLength.text = length.orEmpty()
                review.lblReviewLength.visibility = if (length == null) View.GONE else View.VISIBLE
            }
        }
    }

    /** Length ("mm:ss") of the voice file chosen on the compose step (recorded file or history clip URL),
     *  read off the main thread. [onResult] gets null when it can't be read, and then nothing is shown. */
    fun loadClipLength(activity: Activity, path: String?, onResult: (String?) -> Unit) {
        if (path.isNullOrBlank() || path == "null") {
            onResult(null)
            return
        }
        Thread {
            val millis = try {
                val retriever = MediaMetadataRetriever()
                try {
                    if (path.startsWith("http")) retriever.setDataSource(path, HashMap()) else retriever.setDataSource(path)
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull()
                } finally {
                    retriever.release()
                }
            } catch (e: Exception) {
                null
            }
            val text = millis?.let {
                val seconds = it / 1000
                String.format(Locale.ENGLISH, "%02d:%02d", seconds / 60, seconds % 60)
            }
            activity.runOnUiThread { if (!activity.isFinishing) onResult(text) }
        }.start()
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
