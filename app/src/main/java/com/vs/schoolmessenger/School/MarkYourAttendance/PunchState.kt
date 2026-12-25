package com.vs.schoolmessenger.School.MarkYourAttendance

import androidx.annotation.ColorRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.vs.schoolmessenger.R

enum class PunchLook(@ColorRes val strong: Int, @ColorRes val soft: Int, @DrawableRes val icon: Int) {
    NEUTRAL(R.color.sc_primary_strong, R.color.sc_primary_soft, R.drawable.ic_sc_map_pin),
    GOOD(R.color.sc_success, R.color.sc_success_soft, R.drawable.ic_sc_check_bold),
    BAD(R.color.sc_danger, R.color.sc_scp_spam_bg, R.drawable.ic_sc_warning_bold)
}

/** What the punch page shows; exactly one at a time, so Punch is never there together with a problem. */
enum class PunchState(
    val look: PunchLook,
    @StringRes val status: Int,
    @StringRes val title: Int,
    @StringRes val help: Int? = null,
    @StringRes val action: Int? = null,
    val you: BoundaryMapView.You? = null
) {
    FINDING(PunchLook.NEUTRAL, R.string.sc_pa_finding, R.string.sc_pa_finding),
    INSIDE(
        PunchLook.GOOD, R.string.sc_pa_inside, R.string.sc_pa_you_inside,
        R.string.mark_attendance_instruction, R.string.punch, BoundaryMapView.You.INSIDE
    ),
    OUTSIDE(
        PunchLook.BAD, R.string.sc_pa_outside, R.string.sc_pa_you_outside,
        R.string.sc_pa_outside_help, you = BoundaryMapView.You.OUTSIDE
    ),
    NO_BOUNDARY(PunchLook.BAD, R.string.sc_pa_no_boundary, R.string.sc_pa_no_boundary),
    LOCATION_OFF(
        PunchLook.BAD, R.string.sc_pa_location_off, R.string.allow_location_access_to_mark_your_attendance,
        action = R.string.enable_location
    ),
    FAILED(
        PunchLook.BAD, R.string.sc_pa_not_checked, R.string.Something_went_wrong_Please_try_again,
        action = R.string.sc_try_again
    )
}
