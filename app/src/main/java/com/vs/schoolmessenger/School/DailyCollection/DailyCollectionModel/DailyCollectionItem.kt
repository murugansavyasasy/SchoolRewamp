package com.vs.schoolmessenger.School.DailyCollection.DailyCollectionModel

/** One fee category, class or payment mode, as asked with the type of the request. */
data class DailyCollectionItem(
    val category: String?,
    val total: String?,
    val fee_data: List<DailyCollectionData>?
)
