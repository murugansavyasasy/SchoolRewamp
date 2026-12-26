package com.vs.schoolmessenger.CommonScreens.SelectRecipient

import android.view.View
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.isVisible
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

/** The school has no current academic year: the shared page says whom to write to, instead of [page]. */
fun SelectRecipientBinding.showNoCurrentYear(page: View) {
    page.isVisible = false
    scrollRytList.isVisible = true
    lnrAcademicYearView.isVisible = false
    tabLayout.isVisible = false
    grouplabel.isVisible = false
    rytStandardDropDown.isVisible = false
    rytAcademicYear.isVisible = true
}
