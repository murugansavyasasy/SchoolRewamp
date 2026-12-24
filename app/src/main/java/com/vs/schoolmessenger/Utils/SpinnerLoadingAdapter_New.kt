package com.vs.schoolmessenger.Utils

import android.content.Context
import com.vs.schoolmessenger.R

class SpinnerLoadingAdapter_New(context: Context, items: List<String>?) :
    ScSpinnerAdapter<String>(context, items, R.layout.simple_spinner_item_2, label = { it })
