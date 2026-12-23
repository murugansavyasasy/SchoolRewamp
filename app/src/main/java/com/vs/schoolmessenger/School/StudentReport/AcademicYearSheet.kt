package com.vs.schoolmessenger.School.StudentReport

import android.app.Activity
import android.app.Dialog
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import androidx.core.content.res.ResourcesCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.AcademicYear
import com.vs.schoolmessenger.R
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
                row.lblYear.typeface = ResourcesCompat.getFont(activity, R.font.anek_latin_bold)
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
        dialog.setContentView(sheet.root)
        dialog.setCanceledOnTouchOutside(true)

        val bottom = sheet.root.paddingBottom
        ViewCompat.setOnApplyWindowInsetsListener(sheet.root) { view, insets ->
            view.updatePadding(bottom = bottom + insets.getInsets(WindowInsetsCompat.Type.navigationBars()).bottom)
            insets
        }
        dialog.window?.apply {
            setGravity(Gravity.BOTTOM)
            // full width on phones, a centred sheet on tablets
            val screen = activity.resources.displayMetrics.widthPixels
            val widest = activity.resources.getDimensionPixelSize(R.dimen.sc_picker_max_w)
            setLayout(minOf(screen, widest), ViewGroup.LayoutParams.WRAP_CONTENT)
            decorView.setPadding(0, 0, 0, 0)
            decorView.layoutDirection = activity.resources.configuration.layoutDirection
        }
        dialog.show()
    }
}
