package com.vs.schoolmessenger.Utils

import android.view.View
import androidx.recyclerview.widget.RecyclerView

/** A row that only shimmers while the list loads. */
class ShimmerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
    fun startShimmer() = ShimmerUtil.startShimmer(itemView)
}
