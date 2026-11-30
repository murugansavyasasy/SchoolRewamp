package com.vs.schoolmessenger.School.Library.TransactionhistoryModel

import com.google.gson.annotations.SerializedName

data class LibraryTransactionResponse(

    @SerializedName("status")
    val status: Boolean = false,

    @SerializedName("message")
    val message: String? = null,

    @SerializedName("data")
    val data: List<LibraryTransactionData>? = null
)
