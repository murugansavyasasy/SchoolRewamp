package com.vs.schoolmessenger.Dashboard.School

import android.graphics.Typeface
import android.text.SpannableString
import android.text.Spanned
import android.text.TextPaint
import android.text.style.MetricAffectingSpan
import android.view.View
import android.view.ViewGroup
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.children
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.navigation.NavigationView
import com.vs.schoolmessenger.R

/**
 * Design: Switch login and Log out sit at the foot of the drawer (layout_drawer_footer inside the
 * NavigationView). Call after the dashboard has set role_click's visibility: the footer rows copy it,
 * run the same menu actions (so the dashboard's existing listener handles them), and the menu's own
 * account group is hidden. Also makes the current page's row bold, as in the design.
 */
fun NavigationView.useFooterForAccountItems() {
    val footer = findViewById<View>(R.id.lnrDrawerFooter) ?: return
    val switchRow = footer.findViewById<View>(R.id.lnrDrawerSwitch)
    switchRow.visibility = if (menu.findItem(R.id.role_click)?.isVisible == true) View.VISIBLE else View.GONE
    switchRow.setOnClickListener { menu.performIdentifierAction(R.id.role_click, 0) }
    footer.findViewById<View>(R.id.lnrDrawerLogout).setOnClickListener {
        menu.performIdentifierAction(R.id.log_out, 0)
    }
    menu.setGroupVisible(R.id.grpDrawerAccount, false)
    boldCheckedRowOnOpen()
    keepFooterClearOfNavigationBar(footer)
}

/**
 * Edge-to-edge: the NavigationView consumes the window insets for its own menu, so the footer would sit
 * under the gesture / 3-button navigation bar. Lift it by the navigation bar height and keep the menu's
 * last rows scrollable above it (short screens, landscape, large font), re-checked on every layout.
 */
private fun NavigationView.keepFooterClearOfNavigationBar(footer: View) {
    val baseMargin = (footer.layoutParams as? ViewGroup.MarginLayoutParams)?.bottomMargin ?: return
    val menuList = children.firstOrNull { it is RecyclerView }
    fun apply() {
        val navigationBar = ViewCompat.getRootWindowInsets(footer)
            ?.getInsets(WindowInsetsCompat.Type.systemBars())?.bottom ?: 0
        val margin = baseMargin + navigationBar
        if ((footer.layoutParams as ViewGroup.MarginLayoutParams).bottomMargin != margin) {
            footer.updateLayoutParams<ViewGroup.MarginLayoutParams> { bottomMargin = margin }
        }
        val clear = footer.height + margin
        if (menuList != null && menuList.paddingBottom != clear) {
            (menuList as? ViewGroup)?.clipToPadding = false
            menuList.updatePadding(bottom = clear)
        }
    }
    footer.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> apply() }
    menuList?.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> apply() }
}

/**
 * Design: the current page's row is Anek Latin Bold (700); the others keep the item text appearance
 * (semibold). Refreshed whenever the drawer starts to open, so it follows the item the dashboard checked.
 */
private fun NavigationView.boldCheckedRowOnOpen() {
    val drawer = parent as? DrawerLayout ?: return
    val bold = ResourcesCompat.getFont(context, R.font.anek_latin_bold) ?: return
    fun refresh() {
        for (i in 0 until menu.size()) {
            val item = menu.getItem(i)
            if (item.groupId != R.id.grpDrawerMain) continue
            val plain = item.title?.toString() ?: continue
            item.title = if (item.isChecked) {
                SpannableString(plain).apply { setSpan(FontSpan(bold), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE) }
            } else {
                plain
            }
        }
    }
    refresh()
    drawer.addDrawerListener(object : DrawerLayout.SimpleDrawerListener() {
        override fun onDrawerStateChanged(newState: Int) {
            if (newState != DrawerLayout.STATE_IDLE && !drawer.isDrawerOpen(this@boldCheckedRowOnOpen)) refresh()
        }
    })
}

// TypefaceSpan(Typeface) needs API 28; this does the same on minSdk 24
private class FontSpan(private val typeface: Typeface) : MetricAffectingSpan() {
    override fun updateDrawState(paint: TextPaint) {
        paint.typeface = typeface
    }

    override fun updateMeasureState(paint: TextPaint) {
        paint.typeface = typeface
    }
}
