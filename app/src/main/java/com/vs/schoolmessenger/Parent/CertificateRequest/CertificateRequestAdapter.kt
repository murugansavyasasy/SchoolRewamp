package com.vs.schoolmessenger.Parent.CertificateRequest

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.School.Homework.isLargeText
import com.vs.schoolmessenger.School.Homework.stackOnLargeText
import com.vs.schoolmessenger.databinding.ItemCertificaterequestBinding

/** The requests by day; the year stands on the first row of each year. */
class CertificateRequestAdapter(
    private val onOpen: (CertificateListData) -> Unit
) : RecyclerView.Adapter<CertificateRequestAdapter.RequestRow>() {

    private var requests: List<CertificateListData> = emptyList()

    fun show(requests: List<CertificateListData>) {
        this.requests = requests
        notifyDataSetChanged()
    }

    override fun getItemCount() = requests.size

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) =
        RequestRow(ItemCertificaterequestBinding.inflate(LayoutInflater.from(parent.context), parent, false))

    override fun onBindViewHolder(holder: RequestRow, position: Int) =
        holder.bind(requests[position], requests.getOrNull(position - 1))

    inner class RequestRow(private val row: ItemCertificaterequestBinding) : RecyclerView.ViewHolder(row.root) {

        private val context = row.root.context

        init {
            row.lytRow.stackOnLargeText()
            row.lytTexts.stackOnLargeText()
        }

        fun bind(request: CertificateListData, before: CertificateListData?) {
            val year = request.requestedDay?.year
            row.lblYear.text = year?.toString().orEmpty()
            row.lblYear.visibility = when {
                year != null && year != before?.requestedDay?.year -> View.VISIBLE
                context.isLargeText -> View.GONE
                else -> View.INVISIBLE // keeps the column
            }
            row.lblDate.text = request.requested_on.asDay(context, "dd MMM")
            row.lblType.text = request.type.orEmpty()
            row.root.setOnClickListener { onOpen(request) }
        }
    }
}
