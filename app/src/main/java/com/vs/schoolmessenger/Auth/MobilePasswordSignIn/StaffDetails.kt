package com.vs.schoolmessenger.Auth.MobilePasswordSignIn

data class StaffDetails(
    val staff_id: String,
    val name: String,
    val emp_id: String,
    val mobile_no: String,
    val address: String,
    val email: String,
    val blood_group: String,
    val staff_profile: String,
    val school_id: String,
    val school_name: String,
    val school_name_regional: String,
    val city: String?, // nullable: the API sends school_city, so Gson leaves this null (copy() would crash)
    val school_logo: String,
    val role: String,
    val is_payment_pending: String,
    val schedule_call_type: Int,
    val biometric_enable: Boolean,
    val access_token: String,
    val allow_video_download: Boolean,
    val school_address: String,
    // CC Settings: from validate-user; updated only after update-cc-settings succeeds
    val is_cc_enabled: Boolean = false
)
