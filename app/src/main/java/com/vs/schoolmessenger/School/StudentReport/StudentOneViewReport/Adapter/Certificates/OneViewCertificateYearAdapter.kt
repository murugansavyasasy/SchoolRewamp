package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Certificates

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Certificates.OneViewCertificateItem
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Certificates.OneViewCertificateYearGroup
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Utils.OneViewDateUtil
import com.vs.schoolmessenger.databinding.ItemOneViewCertificateBinding
import com.vs.schoolmessenger.databinding.ItemOneViewCertificateYearBinding

/**
 * One item per year: header ("2026" · "2 certificates") + a card with that year's certificates.
 * The eye icon shows only when certificate_url is present; otherwise "No file".
 */
class OneViewCertificateYearAdapter(
    private val groups: List<OneViewCertificateYearGroup>,
    private val onViewClick: (OneViewCertificateItem) -> Unit
) : RecyclerView.Adapter<OneViewCertificateYearAdapter.YearViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): YearViewHolder {
        val binding = ItemOneViewCertificateYearBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return YearViewHolder(binding)
    }

    override fun onBindViewHolder(holder: YearViewHolder, position: Int) {
        holder.bind(groups[position])
    }

    override fun getItemCount(): Int = groups.size

    inner class YearViewHolder(private val binding: ItemOneViewCertificateYearBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(group: OneViewCertificateYearGroup) {
            val context = binding.root.context
            val count = group.certificates.size
            binding.lblYear.text = group.year
            binding.lblYearCount.text =
                if (count == 1) context.getString(R.string.one_view_cert_one)
                else context.getString(R.string.one_view_cert_n, count.toString())

            binding.lytCertificates.removeAllViews()
            val inflater = LayoutInflater.from(context)
            group.certificates.forEachIndexed { index, certificate ->
                val row = ItemOneViewCertificateBinding.inflate(inflater, binding.lytCertificates, false)
                bindRow(row, certificate, showDivider = index > 0)
                binding.lytCertificates.addView(row.root)
            }
        }

        private fun bindRow(
            row: ItemOneViewCertificateBinding,
            certificate: OneViewCertificateItem,
            showDivider: Boolean
        ) {
            val context = row.root.context
            row.viewDivider.visibility = if (showDivider) View.VISIBLE else View.GONE
            row.lblCertificateName.text = certificate.certificate_name.orEmpty()

            val issued = OneViewDateUtil.format(certificate.created_date)
            row.lblIssuedOn.text = context.getString(R.string.one_view_cert_issued_on, issued)
            row.lblIssuedOn.visibility = if (issued.isBlank()) View.GONE else View.VISIBLE

            val hasFile = !certificate.certificate_url.isNullOrBlank()
            row.imgViewCertificate.visibility = if (hasFile) View.VISIBLE else View.GONE
            row.lblNoFile.visibility = if (hasFile) View.GONE else View.VISIBLE
            if (hasFile) {
                row.imgViewCertificate.setOnClickListener { onViewClick(certificate) }
            } else {
                row.imgViewCertificate.setOnClickListener(null)
            }
        }
    }
}
