package com.vs.schoolmessenger.Utils

import android.app.Activity
import android.app.Dialog
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.vs.schoolmessenger.R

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
