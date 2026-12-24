package com.vs.schoolmessenger.CommonScreens.SchoolList

import android.content.Context
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.Utils.ScSpinnerAdapter

class AcademicYearAdapter(context: Context, items: List<AcademicYear>?) :
    ScSpinnerAdapter<AcademicYear>(context, items, label = { it.year })
