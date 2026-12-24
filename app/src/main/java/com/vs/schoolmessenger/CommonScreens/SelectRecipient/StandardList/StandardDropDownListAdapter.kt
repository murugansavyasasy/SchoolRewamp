package com.vs.schoolmessenger.CommonScreens.SelectRecipient.StandardList

import android.content.Context
import com.vs.schoolmessenger.Utils.ScSpinnerAdapter

class StandardDropDownListAdapter(context: Context, items: List<Standard>?) :
    ScSpinnerAdapter<Standard>(context, items, label = { it.name })
