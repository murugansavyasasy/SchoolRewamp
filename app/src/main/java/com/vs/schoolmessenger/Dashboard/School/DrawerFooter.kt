package com.vs.schoolmessenger.Dashboard.School

import android.view.View
import com.google.android.material.navigation.NavigationView
import com.vs.schoolmessenger.R

/**
 * Design: Switch login and Log out sit at the foot of the drawer (layout_drawer_footer inside the
 * NavigationView). Call after the dashboard has set role_click's visibility: the footer rows copy it,
 * run the same menu actions (so the dashboard's existing listener handles them), and the menu's own
 * account group is hidden.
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
}
