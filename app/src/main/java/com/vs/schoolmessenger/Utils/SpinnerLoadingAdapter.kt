package com.vs.schoolmessenger.Utils

import android.content.Context

class SpinnerLoadingAdapter(context: Context, items: List<String>?) :
    ScSpinnerAdapter<String>(context, items, label = { it })
