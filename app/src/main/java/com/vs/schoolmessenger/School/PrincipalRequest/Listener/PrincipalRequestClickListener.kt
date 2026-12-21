package com.vs.schoolmessenger.School.PrincipalRequest.Listener

import com.vs.schoolmessenger.School.PrincipalRequest.Model.RequestList.PrincipalRequestItem

interface PrincipalRequestClickListener {
    // Card tapped -> open the detail screen
    fun onRequestClick(item: PrincipalRequestItem)

    // One of the card buttons (value from the API "actions" array: APPROVE, REJECT, ACKNOWLEDGE, ACTION_TAKEN)
    fun onRequestAction(item: PrincipalRequestItem, action: String)
}
