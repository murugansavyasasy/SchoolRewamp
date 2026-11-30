package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils

import android.content.Intent
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Profile.OneViewProfileData

/**
 * is_older_details / fee_category_id for the One View APIs. null = not sent.
 *
 * Where each value comes from (in this order):
 *  1. StudentReport (previous screen) — get-student-report → data[].is_older_details ("0"/"1")
 *     and data[].fee_category_id, sent exactly as received; only for the academic year
 *     StudentReport opened One View with.
 *  2. Fallback for another year picked on the One View screen: the profile API response
 *     (profile.is_older_details / profile.fee_category_id, if it ever sends them).
 *
 * Endpoints that take them:
 *  is_older_details: profile, attendance-wellbeing-summary, certificate-exam-summary,
 *                    leave-requests, attendance-percentage, transport, hostel, certificates,
 *                    accomplishments, incidents, receipts, online-payments, discounts
 *  fee_category_id:  fee-summary, fee-details
 */
data class OneViewOptionalParams(
    val isOlderDetails: String?,
    val feeCategoryId: String?
) {
    /** Hands the values to the next screen. */
    fun putInto(intent: Intent) {
        intent.putExtra(EXTRA_IS_OLDER_DETAILS, isOlderDetails)
        intent.putExtra(EXTRA_FEE_CATEGORY_ID, feeCategoryId)
    }

    companion object {
        const val EXTRA_IS_OLDER_DETAILS = "one_view_is_older_details"
        const val EXTRA_FEE_CATEGORY_ID = "one_view_fee_category_id"

        val NONE = OneViewOptionalParams(null, null)

        /** Values given to a screen (by StudentReport or by the One View screen), as received. */
        fun fromIntent(intent: Intent): OneViewOptionalParams = OneViewOptionalParams(
            isOlderDetails = clean(intent.getStringExtra(EXTRA_IS_OLDER_DETAILS)),
            feeCategoryId = clean(intent.getStringExtra(EXTRA_FEE_CATEGORY_ID))
        )

        /**
         * Final values: a value passed in wins; otherwise the profile response's value.
         * [passedIn] is ignored for any other year than the one it was given for.
         */
        fun resolve(passedIn: OneViewOptionalParams, profile: OneViewProfileData): OneViewOptionalParams =
            OneViewOptionalParams(
                isOlderDetails = passedIn.isOlderDetails ?: clean(profile.is_older_details),
                feeCategoryId = passedIn.feeCategoryId ?: clean(profile.fee_category_id)
            )

        private fun clean(raw: String?): String? = raw?.trim()?.takeIf { it.isNotEmpty() }
    }
}
