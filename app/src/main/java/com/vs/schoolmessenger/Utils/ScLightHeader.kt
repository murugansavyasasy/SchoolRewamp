package com.vs.schoolmessenger.Utils

import android.app.Activity
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import com.vs.schoolmessenger.R

/**
 * Redesign: turns the shared school_side_tool_bar of a detail screen into the light header of the new
 * design (white bar and status bar, dark status icons, caret back button, 19sp bold title), without
 * touching the shared layout. Call after isToolBarPrimarySchool(...).
 */
fun Activity.applyScLightHeader(statusBarBg: View) {
    val white = ContextCompat.getColor(this, R.color.white)
    statusBarBg.setBackgroundColor(white)
    @Suppress("DEPRECATION")
    window.statusBarColor = white
    WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = true

    // 56dp bar under the status bar: the status bar space comes from statusBarBg only, so the header
    // drops the top inset padding the shared helper adds
    findViewById<View>(R.id.rytHeader)?.let { header ->
        header.setBackgroundColor(white)
        val pad = resources.getDimensionPixelSize(R.dimen.six)
        header.setPadding(header.paddingLeft, pad, header.paddingRight, pad)
        ViewCompat.setOnApplyWindowInsetsListener(header) { _, _ -> WindowInsetsCompat.CONSUMED }
    }
    findViewById<View>(R.id.lytTitleAndName)?.updateLayoutParams<ViewGroup.MarginLayoutParams> {
        topMargin = 0
        marginStart = resources.getDimensionPixelSize(R.dimen.four)
    }
    findViewById<ImageView>(R.id.imgBack)?.apply {
        setImageResource(R.drawable.ic_sc_caret_left)
        setBackgroundResource(R.drawable.sc_msg_round_ghost)
        updateLayoutParams<ViewGroup.MarginLayoutParams> {
            topMargin = 0
            marginStart = resources.getDimensionPixelSize(R.dimen.six)
        }
        val pad = resources.getDimensionPixelSize(R.dimen.six)
        setPadding(pad, pad, pad, pad)
        contentDescription = getString(R.string.back)
    }
    findViewById<TextView>(R.id.lblParentToolBar)?.apply {
        setTextColor(ContextCompat.getColor(context, R.color.sc_ink))
        setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.nineteen_sp))
        typeface = ResourcesCompat.getFont(context, R.font.anek_latin_bold)
        maxLines = 1
        ellipsize = android.text.TextUtils.TruncateAt.END
    }
    findViewById<TextView>(R.id.lblSchoolName)?.apply {
        setTextColor(ContextCompat.getColor(context, R.color.sc_ink_secondary))
        setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(R.dimen.thirteen_sp))
        typeface = ResourcesCompat.getFont(context, R.font.anek_latin_regular)
    }
    findViewById<ImageView>(R.id.imgSearchToolBar)?.apply {
        setImageResource(R.drawable.ic_sc_search)
        imageTintList = ContextCompat.getColorStateList(context, R.color.sc_ink)
    }
    // Search field and select-all that some screens show inside the shared toolbar
    findViewById<View>(R.id.rytSearch)?.setBackgroundResource(R.drawable.sc_msg_textarea)
    findViewById<ImageView>(R.id.imgSearch)?.imageTintList =
        ContextCompat.getColorStateList(this, R.color.sc_ink_secondary)
    findViewById<CheckBox>(R.id.cbSelect)?.apply {
        setButtonDrawable(R.drawable.sc_checkbox)
        buttonTintList = null
        setTextColor(ContextCompat.getColor(context, R.color.sc_ink))
    }
}
