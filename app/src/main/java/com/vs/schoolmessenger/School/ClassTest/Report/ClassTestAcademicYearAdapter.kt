package com.vs.schoolmessenger.School.ClassTest.Report

import android.content.Context
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.ScSpinnerAdapter

class ClassTestAcademicYearAdapter(context: Context, items: List<AcademicYear>?) :
    ScSpinnerAdapter<AcademicYear>(context, items, R.layout.new_simple_spinner_item_class, label = { it.year })
