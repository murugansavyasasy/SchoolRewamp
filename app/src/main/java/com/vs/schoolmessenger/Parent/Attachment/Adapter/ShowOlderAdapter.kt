package com.vs.schoolmessenger.Parent.Attachment.Adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.databinding.ItemShowOlderBinding

/** One row after the list: the button for the archive, then what the API said when the archive is empty. */
class ShowOlderAdapter(private val onShowOlder: () -> Unit) : RecyclerView.Adapter<ShowOlderAdapter.RowHolder>() {

    private var canShowOlder = true
    private var message: String? = null

    fun show(canShowOlder: Boolean, message: String?) {
        this.canShowOlder = canShowOlder
        this.message = message
        notifyItemChanged(0)
    }

    override fun getItemCount() = 1

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = RowHolder(
        ItemShowOlderBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: RowHolder, position: Int) = holder.bind()

    inner class RowHolder(private val row: ItemShowOlderBinding) : RecyclerView.ViewHolder(row.root) {
        fun bind() {
            row.lblOlder.text = message
            row.lblOlder.isVisible = !message.isNullOrBlank()
            row.btnOlder.root.isVisible = canShowOlder
            row.btnOlder.root.setOnClickListener { onShowOlder() }
        }
    }
}
