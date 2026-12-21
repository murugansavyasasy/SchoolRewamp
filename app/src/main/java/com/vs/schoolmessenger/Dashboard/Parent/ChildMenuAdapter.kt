package com.vs.schoolmessenger.Dashboard.Parent

import android.content.Context
import com.vs.schoolmessenger.CommonScreens.MenuDetails.MenuClickListener
import com.vs.schoolmessenger.CommonScreens.MenuDetails.MenuCountDetail
import com.vs.schoolmessenger.CommonScreens.MenuDetails.MenuDetail
import com.vs.schoolmessenger.Dashboard.School.DashboardMenuAdapter

/** Parent home menu (redesign): sectioned layout from [DashboardMenuAdapter]. */
class ChildMenuAdapter(
    context: Context,
    listener: MenuClickListener,
    itemList: List<MenuDetail>?,
    itemCountList: ArrayList<MenuCountDetail>?,
    isLoading: Boolean
) : DashboardMenuAdapter(context, listener, itemList, itemCountList, isLoading, isSchool = false)
