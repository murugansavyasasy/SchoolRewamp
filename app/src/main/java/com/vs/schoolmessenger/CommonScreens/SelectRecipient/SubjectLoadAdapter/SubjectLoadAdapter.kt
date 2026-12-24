package com.vs.schoolmessenger.CommonScreens.SelectRecipient.SubjectLoadAdapter

import android.content.Context
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.NameAndIds
import com.vs.schoolmessenger.Utils.ScSpinnerAdapter

class SubjectLoadAdapter(context: Context, items: List<NameAndIds>?) :
    ScSpinnerAdapter<NameAndIds>(context, items, label = { it.name })
