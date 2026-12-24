package com.vs.schoolmessenger.Utils

import android.content.Context
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.SectionList.Section

class SectionDropDownListAdapter(context: Context, items: List<Section>?) :
    ScSpinnerAdapter<Section>(context, items, label = { it.name })
