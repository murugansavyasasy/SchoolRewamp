package com.vs.schoolmessenger.Utils

import android.content.Context
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StaffLeaveRequest.Model.StaffLeaveListCatorgies.getStaffCatorgiesData

class SpinnerLoadingAdapter_new3(context: Context, items: List<getStaffCatorgiesData>?) :
    ScSpinnerAdapter<getStaffCatorgiesData>(context, items, R.layout.simple_spinner_item_2, label = { it.leave_name })
