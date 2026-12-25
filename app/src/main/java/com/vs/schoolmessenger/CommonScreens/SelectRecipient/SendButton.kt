package com.vs.schoolmessenger.CommonScreens.SelectRecipient

import androidx.appcompat.content.res.AppCompatResources
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.databinding.SelectRecipientBinding

/** Makes Send grey while it is disabled, see [enableSend]. */
fun SelectRecipientBinding.setupSendColors() {
    rytSend.setBackgroundResource(R.drawable.sc_nb_cta)
    val color = AppCompatResources.getColorStateList(root.context, R.color.sc_btn_primary_text)
    lblSend.setTextColor(color)
    imgSendIcon.imageTintList = color
}

fun SelectRecipientBinding.enableSend(isEnabled: Boolean) {
    listOf(rytSend, lblSend, imgSendIcon).forEach { it.isEnabled = isEnabled }
}
