package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.OneView

import android.content.Context
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.ScSpinnerAdapter

/**
 * Academic years of the One View header. The year with current_academic_year = true shows "Current year" on
 * the closed pill and "2026-2027(Current year)" in the menu; other years show their text as received.
 */
class OneViewAcademicYearAdapter(context: Context, items: List<AcademicYear>) : ScSpinnerAdapter<AcademicYear>(
    context, items, R.layout.new_simple_spinner_item,
    label = { if (it.current_academic_year) context.getString(R.string.one_view_current_year) else it.year },
    menuLabel = {
        if (it.current_academic_year) context.getString(R.string.one_view_current_year_with_year, it.year) else it.year
    }
)
