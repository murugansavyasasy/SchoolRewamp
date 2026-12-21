package com.vs.schoolmessenger.School.PrincipalRequest.Utils

// Values exactly as the APIs send / accept them (Swagger: principal-request-list).
object PrincipalRequestKeys {

    // request_type (also the query value)
    const val TYPE_ALL = "ALL"
    const val TYPE_STUDENT_LEAVE = "STUDENT_LEAVE"
    const val TYPE_STAFF_LEAVE = "STAFF_LEAVE"
    const val TYPE_PARENT_CONCERN = "PARENT_CONCERN"

    // status query value
    const val STATUS_ALL = "ALL"

    // month_id query value for "All months"
    const val MONTH_ALL = 0

    // status_key of a request
    const val KEY_PENDING = "PENDING"
    const val KEY_APPROVED = "APPROVED"
    const val KEY_REJECTED = "REJECTED"
    const val KEY_ACKNOWLEDGED = "ACKNOWLEDGED"
    const val KEY_ACTION_TAKEN = "ACTION_TAKEN"

    // actions array of a request
    const val ACTION_APPROVE = "APPROVE"
    const val ACTION_REJECT = "REJECT"
    const val ACTION_ACKNOWLEDGE = "ACKNOWLEDGE"
    const val ACTION_TAKEN = "ACTION_TAKEN"

    // leave sessions as sent in from_session / to_session
    const val SESSION_FIRST_HALF = "First Half"
    const val SESSION_SECOND_HALF = "Second Half"

    // parent-concern/action-taken "action" values (same as SchoolRaiseConcern)
    const val CONCERN_ACTION_ACKNOWLEDGE = "acknowledge"
    const val CONCERN_ACTION_TAKEN = "action_taken"

    // Intent extras
    const val EXTRA_REQUEST_JSON = "principal_request_json"
    const val EXTRA_RESULT_MESSAGE = "principal_request_result_message"
}
