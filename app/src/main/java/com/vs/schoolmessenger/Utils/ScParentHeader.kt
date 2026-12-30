package com.vs.schoolmessenger.Utils

import android.content.Context
import android.content.Intent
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
import com.vs.schoolmessenger.Dashboard.Parent.ParentDashboard
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.databinding.SchoolSideToolBarBinding

/** The light header of a page: [title] with the child's name and class under it, or the school for the staff. */
fun BaseActivity<*>.showParentHeader(
    toolbar: SchoolSideToolBarBinding, statusBar: View, title: String, isParent: Boolean = true
) {
    isToolBarPrimarySchool(mainViewId = R.id.main, statusBarBgView = statusBar)
    applyScLightHeader(statusBar)
    toolbar.imgBack.setOnClickListener { onBackPressed() }
    toolbar.lblParentToolBar.text = title
    val owner = if (isParent) SharedPreference.getChildDetails(this)?.nameAndClass(this)
    else SharedPreference.getStaffDetails(this)?.school_name
    toolbar.lblSchoolName.text = owner
    toolbar.lblSchoolName.isVisible = !owner.isNullOrBlank()
    toolbar.lblSchoolName.typeface = ResourcesCompat.getFont(this, R.font.app_font_medium)
    toolbar.lytTitleAndName.updateLayoutParams<ViewGroup.MarginLayoutParams> {
        marginEnd = resources.getDimensionPixelSize(R.dimen.fourty) // a long name stays clear of the search icon
    }
}

/** Opened from a notification: the child it was sent to becomes the chosen child. */
fun BaseActivity<*>.takeChildOfNotification() {
    if (!intent.getBooleanExtra(Constant.fromNotification, false)) return
    Constant.isParentChoose = true
    val childId = intent.getStringExtra(Constant.receiverid)
    SharedPreference.getUserDetails(this)?.child_details?.find { it.child_id == childId }
        ?.let { SharedPreference.putChildDetails(this, it) }
    intent.getStringExtra(Constant.menu_name)?.let { Constant.isSelectedMenuName = it }
}

/** Opened from a notification: the school that sent it becomes the chosen school. */
fun BaseActivity<*>.takeSchoolOfNotification() {
    if (!intent.getBooleanExtra(Constant.fromNotification, false)) return
    Constant.isParentChoose = false
    val schoolId = intent.getStringExtra(Constant.institute_id)
    SharedPreference.getUserDetails(this)?.staff_details?.find { it.school_id == schoolId }
        ?.let { SharedPreference.putStaffDetails(this, it) }
    intent.getStringExtra(Constant.menu_name)?.let { Constant.isSelectedMenuName = it }
}

fun BaseActivity<*>.backToParentDashboard() {
    startActivity(
        Intent(this, ParentDashboard::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK)
    )
    finish()
}

/** "SATHISH KUMAR | III - A" */
fun ChildDetails.nameAndClass(context: Context): CharSequence = context.joinWithLine(listOf(name, className))

/** The [texts] with a pale line between them. Gson leaves a text null when the API does not send it. */
fun Context.joinWithLine(texts: List<CharSequence?>): CharSequence = buildSpannedString {
    texts.filterNot { it.isNullOrBlank() }.forEachIndexed { index, text ->
        if (index > 0) color(ContextCompat.getColor(this@joinWithLine, R.color.sc_radio_ring)) { append("  |  ") }
        append(text)
    }
}
