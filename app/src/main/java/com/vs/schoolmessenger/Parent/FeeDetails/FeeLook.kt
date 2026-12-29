package com.vs.schoolmessenger.Parent.FeeDetails

import android.app.Activity
import android.app.Dialog
import android.content.Context
import android.content.res.ColorStateList
import android.widget.TextView
import androidx.annotation.ColorRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.vs.schoolmessenger.Parent.ClassTestMark.leftToRight
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ScPickerSheet
import com.vs.schoolmessenger.Utils.format
import com.vs.schoolmessenger.Utils.joinWithLine
import com.vs.schoolmessenger.Utils.showAsScSheet
import com.vs.schoolmessenger.Utils.toLocalDate
import com.vs.schoolmessenger.databinding.SheetCertificateSentBinding

/** How far a payment or a payment proof is, as the colours of its tag. */
enum class FeeState(@ColorRes val text: Int, @ColorRes val back: Int) {
    GOOD(R.color.sc_success, R.color.sc_success_soft),
    WAITING(R.color.sc_ob_amber, R.color.sc_ob_amber_soft),
    BAD(R.color.sc_danger, R.color.sc_danger_soft)
}

/** Works on item_fee_tag. Without a text there is no tag. */
fun TextView.showTag(text: String?, state: FeeState) {
    this.text = text
    isVisible = !text.isNullOrBlank()
    setTextColor(ContextCompat.getColor(context, state.text))
    backgroundTintList = ColorStateList.valueOf(ContextCompat.getColor(context, state.back))
}

/** What the school decided about a payment proof. It is pending as long as the API sends nothing else. */
fun TextView.showProofStatus(status: String?) = when (status.orEmpty().trim().lowercase()) {
    "approved" -> showTag(context.getString(R.string.approved), FeeState.GOOD)
    "rejected" -> showTag(context.getString(R.string.rejected), FeeState.BAD)
    "pending", "" -> showTag(context.getString(R.string.pending), FeeState.WAITING)
    else -> showTag(status, FeeState.WAITING)
}

/** "12-07-2025 12:51 PM" of the API as "12 Jul 2025 | 12:51 PM". A text in another form stays as it is. */
fun Context.dayAndTime(text: String?): CharSequence {
    val parts = text.orEmpty().trim().split(" ", limit = 2)
    val day = parts.first().toLocalDate(Constant.ddMMyyyy) ?: return leftToRight(text).orEmpty()
    return joinWithLine(listOf(day.format("dd MMM yyyy", ScPickerSheet.localeOf(this)), leftToRight(parts.getOrNull(1))))
}

/** How a payment ended, or why it cannot go on. */
fun Activity.showPaymentResult(isGood: Boolean, @StringRes title: Int, @StringRes message: Int) {
    val sheet = SheetCertificateSentBinding.inflate(layoutInflater)
    if (!isGood) {
        sheet.imgResult.setImageResource(R.drawable.ic_sc_x_circle_bold)
        sheet.imgResult.imageTintList = ColorStateList.valueOf(ContextCompat.getColor(this, R.color.sc_danger))
    }
    sheet.lblResult.setText(title)
    sheet.lblSentMessage.setText(message)
    val dialog = Dialog(this, R.style.ScPickerSheet)
    sheet.btnOk.setOnClickListener { dialog.dismiss() }
    dialog.showAsScSheet(this, sheet.root)
}
