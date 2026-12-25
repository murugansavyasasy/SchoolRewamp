package com.vs.schoolmessenger.School.Homework

import android.widget.EditText
import android.widget.TextView
import androidx.core.view.isVisible
import androidx.core.widget.doAfterTextChanged
import com.vs.schoolmessenger.databinding.LayoutTitleDescriptionBinding

/** The red message of a field goes away as soon as something is typed in it. */
fun LayoutTitleDescriptionBinding.clearErrorsOnTyping() {
    edtTitle.doAfterTextChanged { showError(edtTitle, lblTitleError, false) }
    edtDescription.doAfterTextChanged { showError(edtDescription, lblDescError, false) }
}

/** Shows what is missing and goes to the first empty field. */
fun LayoutTitleDescriptionBinding.isFilled(): Boolean {
    val isTitleEmpty = edtTitle.text.isNullOrBlank()
    val isDescriptionEmpty = edtDescription.text.isNullOrBlank()
    showError(edtTitle, lblTitleError, isTitleEmpty)
    showError(edtDescription, lblDescError, isDescriptionEmpty)
    if (isTitleEmpty) {
        edtTitle.requestFocus()
    } else if (isDescriptionEmpty) {
        edtDescription.requestFocus()
    }
    return !isTitleEmpty && !isDescriptionEmpty
}

private fun showError(field: EditText, message: TextView, isShown: Boolean) {
    field.isActivated = isShown
    message.isVisible = isShown
}
