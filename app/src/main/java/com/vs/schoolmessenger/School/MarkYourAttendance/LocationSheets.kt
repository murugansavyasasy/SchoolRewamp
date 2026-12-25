package com.vs.schoolmessenger.School.MarkYourAttendance

import android.app.Activity
import android.app.Dialog
import android.view.WindowManager
import android.widget.Toast
import androidx.core.view.isVisible
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.MarkYourAttendance.DataClass.LocationHistoryData
import com.vs.schoolmessenger.Utils.showAsScSheet
import com.vs.schoolmessenger.databinding.ItemPunchLocationBinding
import com.vs.schoolmessenger.databinding.SheetPunchLocationEditBinding
import com.vs.schoolmessenger.databinding.SheetPunchLocationsBinding

/** Bottom sheets of the saved punch locations: the list, and one location to change. */
object LocationSheets {

    /** [message] says why the list is empty, [done] what was just changed in it. */
    fun list(
        activity: Activity,
        locations: List<LocationHistoryData>,
        message: String,
        done: String?,
        onEdit: (LocationHistoryData) -> Unit,
        onDelete: (LocationHistoryData) -> Unit
    ) {
        val dialog = Dialog(activity, R.style.ScPickerSheet)
        val sheet = SheetPunchLocationsBinding.inflate(activity.layoutInflater)
        sheet.imgSheetBack.setOnClickListener { dialog.dismiss() }
        sheet.lblDone.isVisible = !done.isNullOrBlank()
        sheet.lblDone.text = done
        sheet.lnrEmpty.isVisible = locations.isEmpty()
        sheet.lblEmpty.text = message
        locations.forEach { location ->
            val row = ItemPunchLocationBinding.inflate(activity.layoutInflater, sheet.lnrLocations, true)
            row.lblLocation.text = location.location.orEmpty().trim()
            row.lblDistance.text = activity.getString(R.string.sc_pa_within, location.distance.orEmpty())
            row.lblLatLong.text = latLong(activity, location.latitude.orEmpty(), location.longitude.orEmpty())
            row.btnEdit.setOnClickListener {
                dialog.dismiss()
                onEdit(location)
            }
            row.btnDelete.setOnClickListener {
                dialog.dismiss()
                onDelete(location)
            }
        }
        dialog.showAsScSheet(activity, sheet.root)
    }

    fun edit(activity: Activity, location: LocationHistoryData, onUpdate: (name: String, meters: Int) -> Unit) {
        val dialog = Dialog(activity, R.style.ScPickerSheet)
        val sheet = SheetPunchLocationEditBinding.inflate(activity.layoutInflater)
        sheet.edtLocationName.setText(location.location)
        sheet.edtDistance.setText(location.distance)
        sheet.btnCancel.setOnClickListener { dialog.dismiss() }
        sheet.btnUpdate.setOnClickListener {
            val name = sheet.edtLocationName.text.toString().trim()
            val meters = sheet.edtDistance.text.toString().trim().toIntOrNull()
            if (name.isEmpty() || meters == null) {
                Toast.makeText(activity, R.string.Please_enter_fields, Toast.LENGTH_SHORT).show()
            } else if (dialog.isShowing) { // a second tap must not send it twice
                dialog.dismiss()
                onUpdate(name, meters)
            }
        }
        @Suppress("DEPRECATION") // still the way to keep a dialog above the keyboard on every version
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        dialog.showAsScSheet(activity, sheet.root)
    }

    fun latLong(activity: Activity, latitude: String, longitude: String): String =
        "${activity.getString(R.string.Lat)} : $latitude , ${activity.getString(R.string.Long)} : $longitude"
}
