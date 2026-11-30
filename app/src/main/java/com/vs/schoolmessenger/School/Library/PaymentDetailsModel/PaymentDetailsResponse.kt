package com.vs.schoolmessenger.School.Library.PaymentDetailsModel

import com.google.gson.annotations.SerializedName

data class PaymentDetailsResponse (

    @SerializedName("status")
    val status: Boolean = false,

    @SerializedName("message")
    val message: String? = null,

    /** receipt PDF url(s) */
    @SerializedName("data")
    val data: List<String>? = null
)
