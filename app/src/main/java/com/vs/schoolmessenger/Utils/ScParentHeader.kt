package com.vs.schoolmessenger.Utils

import android.content.Context
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.core.text.buildSpannedString
import androidx.core.text.color
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import com.vs.schoolmessenger.Auth.Base.BaseActivity
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.ChildDetails
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.className
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.databinding.SchoolSideToolBarBinding

/** The light header of a parent page: [title] with the child's name and class under it. */
fun BaseActivity<*>.showParentHeader(toolbar: SchoolSideToolBarBinding, statusBar: View, title: String) {
    isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = statusBar)
    applyScLightHeader(statusBar)
    toolbar.imgBack.setOnClickListener { onBackPressed() }
    toolbar.lblParentToolBar.text = title
    val child = SharedPreference.getChildDetails(this)?.nameAndClass(this)
    toolbar.lblSchoolName.text = child
    toolbar.lblSchoolName.isVisible = !child.isNullOrEmpty()
    toolbar.lblSchoolName.typeface = ResourcesCompat.getFont(this, R.font.app_font_medium)
    toolbar.lytTitleAndName.updateLayoutParams<ViewGroup.MarginLayoutParams> {
        marginEnd = resources.getDimensionPixelSize(R.dimen.fourty) // a long name stays clear of the search icon
    }
}

/** "SATHISH KUMAR | III - A" */
fun ChildDetails.nameAndClass(context: Context): CharSequence = context.joinWithLine(listOf(name, className))

/** The [texts] with a pale line between them. Gson leaves a text null when the API does not send it. */
fun Context.joinWithLine(texts: List<String?>): CharSequence = buildSpannedString {
    texts.filterNot { it.isNullOrBlank() }.forEachIndexed { index, text ->
        if (index > 0) color(ContextCompat.getColor(this@joinWithLine, R.color.sc_radio_ring)) { append("  |  ") }
        append(text)
    }
}
