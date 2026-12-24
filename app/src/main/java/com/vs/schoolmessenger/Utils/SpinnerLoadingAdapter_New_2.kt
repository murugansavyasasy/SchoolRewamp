package com.vs.schoolmessenger.Utils

import android.content.Context
import com.vs.schoolmessenger.Parent.RequestLeave.getCatorgiesData
import com.vs.schoolmessenger.R

class SpinnerLoadingAdapter_New_2(context: Context, items: List<getCatorgiesData>?) :
    ScSpinnerAdapter<getCatorgiesData>(context, items, R.layout.simple_spinner_item_2, label = { it.name })
