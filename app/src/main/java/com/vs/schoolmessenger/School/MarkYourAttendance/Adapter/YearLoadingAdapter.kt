package com.vs.schoolmessenger.School.MarkYourAttendance.Adapter

import android.content.Context
import com.vs.schoolmessenger.Utils.ScSpinnerAdapter

class YearLoadingAdapter(context: Context, items: List<String>?) :
    ScSpinnerAdapter<String>(context, items, label = { it })
