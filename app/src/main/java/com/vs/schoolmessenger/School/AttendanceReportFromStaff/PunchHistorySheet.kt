package com.vs.schoolmessenger.School.AttendanceReportFromStaff

import android.app.Activity
import android.app.Dialog
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.MarkYourAttendance.DataClass.PunchTimingsData
import com.vs.schoolmessenger.Utils.showAsScSheet
import com.vs.schoolmessenger.databinding.ItemPunchInfoBinding
import com.vs.schoolmessenger.databinding.ItemPunchTimingBinding
import com.vs.schoolmessenger.databinding.SheetPunchHistoryBinding

/** Whose punches are shown, and for which day (already in display form). */
data class PunchOwner(val school: String, val name: String, val designation: String, val date: String)

/** Bottom sheet with every punch of one staff member on one day; [message] is shown when there are none. */
object PunchHistorySheet {

    fun show(activity: Activity, owner: PunchOwner, punches: List<PunchTimingsData>, message: String) {
        val dialog = Dialog(activity, R.style.ScPickerSheet)
        val sheet = SheetPunchHistoryBinding.inflate(activity.layoutInflater)
        sheet.imgSheetBack.setOnClickListener { dialog.dismiss() }
        sheet.infoSchool.show(R.drawable.ic_sc_building_bold, R.string.institution, owner.school)
        sheet.infoName.show(R.drawable.ic_sc_tp_user, R.string.staff_name, owner.name)
        sheet.infoDesignation.show(R.drawable.ic_sc_id_badge_bold, R.string.designation, owner.designation)
        sheet.lblPunchDate.text = owner.date
        sheet.lblNoPunches.isVisible = punches.isEmpty()
        sheet.lblNoPunches.text = message
        punches.forEach { punch ->
            val row = ItemPunchTimingBinding.inflate(activity.layoutInflater, sheet.lnrPunches, true)
            row.lblPunchTime.text = punch.time
            row.lblPunchType.text = punch.punch_type.value
            row.lblPunchDevice.text = punch.device_model
            row.lblPunchDevice.isVisible = !punch.device_model.isNullOrBlank()
        }
        dialog.showAsScSheet(activity, sheet.root)
    }

    private fun ItemPunchInfoBinding.show(@DrawableRes icon: Int, @StringRes label: Int, value: String) {
        root.isVisible = value.isNotBlank()
        imgInfo.setImageResource(icon)
        lblInfo.setText(label)
        lblInfoValue.text = value
    }
}
