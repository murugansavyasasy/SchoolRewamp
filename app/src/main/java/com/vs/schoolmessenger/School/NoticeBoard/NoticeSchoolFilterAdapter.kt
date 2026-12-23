package com.vs.schoolmessenger.School.NoticeBoard

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import androidx.core.view.isInvisible
import com.vs.schoolmessenger.R

/** School filter list of the notice history ("All Schools" + the user's schools); the chosen one is ticked. */
class NoticeSchoolFilterAdapter(context: Context, names: List<String>) :
    ArrayAdapter<String>(context, R.layout.item_notice_school_option, R.id.lblSchoolOption, names) {

    var selectedPosition = 0

    override fun getDropDownView(position: Int, convertView: View?, parent: ViewGroup): View =
        getView(position, convertView, parent).apply {
            isActivated = position == selectedPosition
            findViewById<View>(R.id.imgSchoolOptionTick).isInvisible = position != selectedPosition
        }
}
