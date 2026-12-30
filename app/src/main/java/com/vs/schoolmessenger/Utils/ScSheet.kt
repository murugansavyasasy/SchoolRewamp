package com.vs.schoolmessenger.Utils

import android.app.Activity
import android.app.Dialog
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.annotation.StringRes
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import androidx.core.widget.doAfterTextChanged
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.databinding.DialogBlockStudentBinding

/** Shows [content] as a bottom sheet above the navigation bar. The dialog needs the ScPickerSheet style. */
fun Dialog.showAsScSheet(activity: Activity, content: View) {
    setContentView(content)
    setCanceledOnTouchOutside(true)

    val bottom = content.paddingBottom
    ViewCompat.setOnApplyWindowInsetsListener(content) { view, insets ->
        view.updatePadding(bottom = bottom + insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom)
        insets
    }
    window?.apply {
        setGravity(Gravity.BOTTOM)
        // full width on phones, a centred sheet on tablets
        val screen = activity.resources.displayMetrics.widthPixels
        val widest = activity.resources.getDimensionPixelSize(R.dimen.sc_picker_max_w)
        setLayout(minOf(screen, widest), ViewGroup.LayoutParams.WRAP_CONTENT)
        decorView.setPadding(0, 0, 0, 0)
        decorView.layoutDirection = activity.resources.configuration.layoutDirection
    }
    show()
}

/**
 * Asks why, before [action] is done. [leave] closes the sheet without it. [isRequired] false also takes no text,
 * and [adapt] can change the texts and the look.
 */
fun Activity.askReason(
    title: String, @StringRes action: Int, @StringRes leave: Int = R.string.Cancel, isRequired: Boolean = true,
    adapt: (DialogBlockStudentBinding) -> Unit = {}, onReason: (String) -> Unit
) {
    val dialog = Dialog(this, R.style.ScPickerSheet)
    val sheet = DialogBlockStudentBinding.inflate(layoutInflater)
    sheet.lblBlockTitle.text = title
    sheet.btnBlock.setText(action)
    sheet.btnCancel.setText(leave)
    adapt(sheet)
    sheet.edtReason.doAfterTextChanged {
        sheet.edtReason.isActivated = false
        sheet.lblReasonError.isVisible = false
    }
    sheet.btnCancel.setOnClickListener { dialog.dismiss() }
    sheet.btnBlock.setOnClickListener {
        val reason = sheet.edtReason.text.trim().toString()
        if (isRequired && reason.isEmpty()) {
            sheet.edtReason.isActivated = true
            sheet.lblReasonError.isVisible = true
        } else if (dialog.isShowing) { // a second tap must not send it twice
            dialog.dismiss()
            onReason(reason)
        }
    }
    @Suppress("DEPRECATION") // still the way to keep a dialog above the keyboard on every version
    dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
    dialog.showAsScSheet(this, sheet.root)
}
