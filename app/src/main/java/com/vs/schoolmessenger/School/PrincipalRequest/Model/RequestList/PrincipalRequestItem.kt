package com.vs.schoolmessenger.School.PrincipalRequest.Model.RequestList

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.vs.schoolmessenger.School.PrincipalRequest.Model.Details.ParentConcernDetails
import com.vs.schoolmessenger.School.PrincipalRequest.Model.Details.StaffLeaveDetails
import com.vs.schoolmessenger.School.PrincipalRequest.Model.Details.StudentLeaveDetails

// One request card. "request_details" has a different shape for every request_type,
// so it is kept as JSON and read with the matching Details model below.
data class PrincipalRequestItem(
    val id: String?,
    val request_type: String?,
    val request_type_label: String?,
    val requested_by: String?,
    val sub_title: String?,
    val requested_on: String?,
    val status: String?,
    val status_key: String?,
    val is_pending: Boolean?,
    val actions: List<String>?,
    val request_details: JsonObject?
) {
    fun studentLeave(): StudentLeaveDetails? = details(StudentLeaveDetails::class.java)

    fun staffLeave(): StaffLeaveDetails? = details(StaffLeaveDetails::class.java)

    fun parentConcern(): ParentConcernDetails? = details(ParentConcernDetails::class.java)

    private fun <T> details(type: Class<T>): T? {
        val json = request_details ?: return null
        return try {
            Gson().fromJson(json, type)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }
}
