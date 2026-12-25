package com.vs.schoolmessenger.Utils

import android.view.View
import android.view.inputmethod.InputMethodManager
import androidx.core.content.getSystemService
import androidx.core.view.isVisible
import com.vs.schoolmessenger.databinding.LayoutSearchRowBinding

/** [button] of the header opens and closes the search field under it. */
fun LayoutSearchRowBinding.openWith(button: View) {
    button.setOnClickListener { if (root.isVisible) close() else open() }
    imgCloseSearch.setOnClickListener { close() }
}

private fun LayoutSearchRowBinding.open() {
    root.isVisible = true
    edtSearch.requestFocus()
    keyboard()?.showSoftInput(edtSearch, InputMethodManager.SHOW_IMPLICIT)
}

fun LayoutSearchRowBinding.close() {
    root.isVisible = false
    edtSearch.text.clear()
    keyboard()?.hideSoftInputFromWindow(edtSearch.windowToken, 0)
}

private fun LayoutSearchRowBinding.keyboard() = root.context.getSystemService<InputMethodManager>()
