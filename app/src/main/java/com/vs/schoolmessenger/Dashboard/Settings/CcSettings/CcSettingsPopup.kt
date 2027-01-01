package com.vs.schoolmessenger.Dashboard.Settings.CcSettings

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.LayoutInflater
import android.view.ViewGroup
import android.view.Window
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.google.gson.JsonObject
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.Dashboard.Settings.CcSettings.Adapter.CcSettingsAdapter
import com.vs.schoolmessenger.Dashboard.Settings.CcSettings.Listener.CcSettingsClickListener
import com.vs.schoolmessenger.Dashboard.Settings.CcSettings.Model.CcSettingRow
import com.vs.schoolmessenger.Dashboard.Settings.CcSettings.Model.CcSettingStatus
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Repository.App
import com.vs.schoolmessenger.Repository.StatusMessageModel
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.databinding.DialogCcSettingsBinding
import kotlin.math.roundToInt

/**
 * CC Settings popup (school side, Settings > Preferences > CC Settings).
 *
 *  - Rows: SharedPreference.getUserDetails(context).staff_details, read again every time the popup opens.
 *  - Switch tap: PUT dashboard/api/dashboard/update-cc-settings { is_enable } with THAT row's access_token.
 *  - Success (status == true): only that item's is_cc_enabled is updated and saved back to SharedPreference.
 *  - Failure / no response: nothing is saved, the switch goes back to its previous value.
 *  - One call at a time: the API answer has no school id, so a second switch waits until the first finishes.
 *
 * Create it once in the fragment (after appViewModel.init()) so the observer is added once.
 */
class CcSettingsPopup(
    private val fragment: Fragment,
    private val appViewModel: App,
    private val onSettingsSaved: () -> Unit
) : CcSettingsClickListener {

    // The request waiting for its answer (identifies the school the answer belongs to)
    private data class PendingRequest(val staffId: String?, val schoolId: String?, val isEnable: Boolean)

    private var dialog: Dialog? = null
    private var binding: DialogCcSettingsBinding? = null
    private var adapter: CcSettingsAdapter? = null
    private val rows = mutableListOf<CcSettingRow>()
    private var pending: PendingRequest? = null

    init {
        appViewModel.updateCcSettings?.observe(fragment) { response ->
            onResult(response)
        }
    }

    fun show() {
        if (dialog?.isShowing == true) return
        val context = fragment.context ?: return

        // Latest saved values every time the popup opens
        rows.clear()
        rows += savedStaffList(context).map { CcSettingRow(staff = it, isOn = it.is_cc_enabled) }
        // A call still running from the last time the popup was open keeps its "Saving…" state
        pending?.let { request ->
            rows.firstOrNull { it.staff.isSameAs(request) }?.apply {
                isOn = request.isEnable
                status = CcSettingStatus.SAVING
            }
        }

        val b = DialogCcSettingsBinding.inflate(LayoutInflater.from(context))
        binding = b
        adapter = CcSettingsAdapter(rows, this)
        b.rcyCcSchools.layoutManager = LinearLayoutManager(context)
        b.rcyCcSchools.adapter = adapter
        b.rcyCcSchools.itemAnimator = null
        updateSummary()

        val metrics = context.resources.displayMetrics
        b.root.maxHeight = minOf(dp(context, 640f), metrics.heightPixels - dp(context, 48f))
        b.btnCcDone.setOnClickListener { dialog?.dismiss() }

        dialog = Dialog(context).apply {
            requestWindowFeature(Window.FEATURE_NO_TITLE)
            setContentView(b.root)
            window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setCanceledOnTouchOutside(true)
            setOnDismissListener {
                dialog = null
                binding = null
                adapter = null
            }
            show()
            window?.setDimAmount(0.55f)
            window?.setLayout(
                minOf(dp(context, 346f), metrics.widthPixels - dp(context, 44f)),
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
        }
    }

    override fun onCcSwitchClicked(row: CcSettingRow) {
        // One call at a time (see class comment)
        if (pending != null) return
        val activity = fragment.activity ?: return

        // Token of THIS school (staff_details item), not the currently selected school's token
        val token = row.staff.access_token
        if (token.isNullOrBlank()) {
            row.status = CcSettingStatus.FAILED
            row.message = activity.getString(R.string.cc_save_failed)
            notifyRow(row)
            return
        }

        val isEnable = !row.isOn // the value the user switched to
        pending = PendingRequest(row.staff.staff_id, row.staff.school_id, isEnable)
        row.isOn = isEnable
        row.status = CcSettingStatus.SAVING
        row.message = null
        notifyRow(row)
        updateSummary()

        val body = JsonObject().apply { addProperty(KEY_IS_ENABLE, isEnable) }
        appViewModel.updateCcSettings(token, body, activity)
    }

    private fun onResult(response: StatusMessageModel?) {
        // Only an answer to a call made from here (LiveData keeps the last value)
        val request = pending ?: return
        pending = null
        val context = fragment.context ?: return
        val success = response?.status == true

        if (success) {
            saveCcEnabled(context, request)
            onSettingsSaved()
        }

        // Popup closed meanwhile: it reads SharedPreference again when it opens
        if (dialog?.isShowing != true) return
        val row = rows.firstOrNull { it.staff.isSameAs(request) } ?: return
        if (success) {
            row.isOn = request.isEnable
            row.status = CcSettingStatus.SUCCESS
            row.message = response?.message?.takeIf { it.isNotBlank() }
                ?: context.getString(if (request.isEnable) R.string.cc_turned_on else R.string.cc_turned_off)
        } else {
            row.isOn = !request.isEnable // previous value
            row.status = CcSettingStatus.FAILED
            row.message = response?.message?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.cc_save_failed)
        }
        notifyRow(row)
        updateSummary()
    }

    /** Saves is_cc_enabled of the one school that was changed; every other school stays as it is. */
    private fun saveCcEnabled(context: Context, request: PendingRequest) {
        val userDetails = SharedPreference.getUserDetails(context) ?: return
        val updated = savedStaffList(context).map {
            if (it.isSameAs(request)) it.copy(is_cc_enabled = request.isEnable) else it
        }
        SharedPreference.putUserDetails(context, userDetails.copy(staff_details = updated))

        // Keep the selected school (StaffDetails key) in step when it is the same school
        SharedPreference.getStaffDetails(context)
            ?.takeIf { it.isSameAs(request) }
            ?.let { SharedPreference.putStaffDetails(context, it.copy(is_cc_enabled = request.isEnable)) }
    }

    private fun savedStaffList(context: Context): List<StaffDetails> {
        val list: List<StaffDetails>? = SharedPreference.getUserDetails(context)?.staff_details
        return list.orEmpty()
    }

    private fun StaffDetails.isSameAs(request: PendingRequest): Boolean =
        staff_id == request.staffId && school_id == request.schoolId

    private fun notifyRow(row: CcSettingRow) {
        val index = rows.indexOf(row)
        if (index >= 0) adapter?.notifyItemChanged(index)
    }

    private fun updateSummary() {
        val b = binding ?: return
        val on = rows.count { it.isOn && it.status != CcSettingStatus.SAVING }
        b.lblCcSummary.text = b.root.context.getString(R.string.cc_settings_summary, on, rows.size)
    }

    private fun dp(context: Context, value: Float): Int =
        (value * context.resources.displayMetrics.density).roundToInt()

    // Call from the fragment's onDestroyView so the dialog does not leak
    fun release() {
        dialog?.dismiss()
        dialog = null
        binding = null
        adapter = null
    }

    companion object {
        // Request body key of update-cc-settings (as given in the API)
        private const val KEY_IS_ENABLE = "is_enable"
    }
}
