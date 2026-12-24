package com.vs.schoolmessenger.School.StudentReport

import android.app.Activity
import android.app.Dialog
import android.view.View
import androidx.core.content.res.ResourcesCompat
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.showAsScSheet
import com.vs.schoolmessenger.databinding.ItemSrAcademicYearBinding
import com.vs.schoolmessenger.databinding.SheetSrAcademicYearBinding

/** Bottom sheet with the academic years from the API; the current choice has a tick. */
object AcademicYearSheet {

    fun show(activity: Activity, years: List<AcademicYear>, selectedId: Int, onPick: (AcademicYear) -> Unit) {
        val dialog = Dialog(activity, R.style.ScPickerSheet)
        val sheet = SheetSrAcademicYearBinding.inflate(activity.layoutInflater)
        years.forEach { year ->
            val row = ItemSrAcademicYearBinding.inflate(activity.layoutInflater, sheet.lytYears, false)
            val selected = year.id == selectedId
            row.lblYear.text = year.year
            if (selected) {
                row.root.setBackgroundResource(R.drawable.bg_sr_year_row_on)
                row.lblYear.typeface = ResourcesCompat.getFont(activity, R.font.app_font_bold)
                row.imgYearArrow.visibility = View.GONE
                row.imgYearCheck.visibility = View.VISIBLE
            }
            row.root.isSelected = selected
            row.root.setOnClickListener {
                dialog.dismiss()
                if (!selected) onPick(year)
            }
            sheet.lytYears.addView(row.root)
        }
        dialog.showAsScSheet(activity, sheet.root)
    }
}
