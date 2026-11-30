package com.vs.schoolmessenger.School.Library.FineAmountReportModel

import com.google.gson.annotations.SerializedName

data class LibraryFineAmountResponse(

    @SerializedName("status")
    val status: Boolean = false,

    @SerializedName("message")
    val message: String? = null,

    @SerializedName("data")
    val data: List<LibraryFineAmountData>? = null
)
