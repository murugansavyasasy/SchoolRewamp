package com.vs.schoolmessenger.Dashboard.School

import android.content.Context
import com.vs.schoolmessenger.CommonScreens.MenuDetails.MenuClickListener
import com.vs.schoolmessenger.CommonScreens.MenuDetails.MenuCountDetail
import com.vs.schoolmessenger.CommonScreens.MenuDetails.MenuDetail

/** School home menu (redesign): sectioned layout from [DashboardMenuAdapter]. */
class SchoolMenuAdapter(
    context: Context,
    listener: MenuClickListener,
    itemList: List<MenuDetail>?,
    itemCountList: ArrayList<MenuCountDetail>?,
    isLoading: Boolean
) : DashboardMenuAdapter(context, listener, itemList, itemCountList, isLoading, isSchool = true)
