package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.OneView

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.vs.schoolmessenger.R

// The 8 tiles in the "Sections" grid at the top of the One View screen.
enum class OneViewSection(@StringRes val titleRes: Int, @DrawableRes val iconRes: Int) {
    PROFILE(R.string.one_view_profile, R.drawable.ic_one_view_profile),
    FEE(R.string.one_view_fee, R.drawable.ic_one_view_fee),
    EXAM(R.string.one_view_exam, R.drawable.ic_one_view_exam),
    ATTENDANCE(R.string.one_view_attendance, R.drawable.ic_one_view_attendance),
    TRANSPORT(R.string.one_view_transport, R.drawable.ic_one_view_transport),
    HOSTEL(R.string.one_view_hostel, R.drawable.ic_one_view_hostel),
    CERTIFICATES(R.string.one_view_certificates, R.drawable.ic_one_view_certificate),
    WELLBEING(R.string.one_view_wellbeing, R.drawable.ic_one_view_wellbeing)
}
