package com.vs.schoolmessenger.School.PrincipalRequest.Listener

interface PrincipalRequestFilterListener {
    // Type chip tapped: PrincipalRequestKeys.TYPE_ALL or a request_type
    fun onTypeSelected(typeKey: String)
}
