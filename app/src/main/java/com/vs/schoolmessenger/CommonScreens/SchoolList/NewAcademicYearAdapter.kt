package com.vs.schoolmessenger.CommonScreens.SchoolList

import android.content.Context
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.ScSpinnerAdapter

/** Academic years on a coloured header: white text in the field. */
class NewAcademicYearAdapter(context: Context, items: List<AcademicYear>?) :
    ScSpinnerAdapter<AcademicYear>(context, items, R.layout.new_simple_spinner_item, label = { it.year })
