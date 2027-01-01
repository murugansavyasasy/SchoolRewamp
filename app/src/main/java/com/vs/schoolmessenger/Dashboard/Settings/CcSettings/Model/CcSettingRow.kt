package com.vs.schoolmessenger.Dashboard.Settings.CcSettings.Model

import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails

/**
 * One row of the CC Settings popup.
 *  - staff: the staff_details item from SharedPreference (UserDetails), incl. its own access_token
 *  - isOn: what the switch shows (saved is_cc_enabled, or the requested value while SAVING)
 *  - message: success / failure text shown under the school name after the API answers
 */
data class CcSettingRow(
    val staff: StaffDetails,
    var isOn: Boolean,
    var status: CcSettingStatus = CcSettingStatus.IDLE,
    var message: String? = null
)

enum class CcSettingStatus { IDLE, SAVING, SUCCESS, FAILED }
