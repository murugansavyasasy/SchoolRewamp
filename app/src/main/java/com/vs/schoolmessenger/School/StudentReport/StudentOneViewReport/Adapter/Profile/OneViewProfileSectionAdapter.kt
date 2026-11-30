package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Profile

import android.annotation.SuppressLint
import android.graphics.Typeface
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Profile.OneViewProfileField
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Profile.OneViewProfileFieldType
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Profile.OneViewProfileSection
import com.vs.schoolmessenger.databinding.ItemOneViewProfileFieldBinding
import com.vs.schoolmessenger.databinding.ItemOneViewProfileSectionBinding

/**
 * One card per profile section. Rows are added into the card's container
 * (sections are short, so no nested RecyclerView).
 *
 * showEmpty = false → only filled rows; true → every row, empty ones as "—".
 */
class OneViewProfileSectionAdapter(
    private val onCallClick: (String) -> Unit
) : RecyclerView.Adapter<OneViewProfileSectionAdapter.SectionViewHolder>() {

    private var sections: List<OneViewProfileSection> = emptyList()
    private var showEmpty = false

    @SuppressLint("NotifyDataSetChanged")
    fun submit(newSections: List<OneViewProfileSection>, showEmptyFields: Boolean) {
        sections = newSections
        showEmpty = showEmptyFields
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SectionViewHolder {
        val binding = ItemOneViewProfileSectionBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return SectionViewHolder(binding)
    }

    override fun onBindViewHolder(holder: SectionViewHolder, position: Int) {
        holder.bind(sections[position])
    }

    override fun getItemCount(): Int = sections.size

    inner class SectionViewHolder(private val binding: ItemOneViewProfileSectionBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(section: OneViewProfileSection) {
            binding.lblSectionTitle.text = section.title
            binding.lytFields.removeAllViews()

            val rows = if (showEmpty) section.fields else section.filledFields
            val inflater = LayoutInflater.from(binding.root.context)
            rows.forEach { field ->
                val row = ItemOneViewProfileFieldBinding.inflate(inflater, binding.lytFields, false)
                bindField(row, field)
                binding.lytFields.addView(row.root)
            }
        }

        private fun bindField(row: ItemOneViewProfileFieldBinding, field: OneViewProfileField) {
            val context = row.root.context
            row.lblFieldLabel.text = field.label

            if (!field.hasValue) {
                row.lblFieldValue.text = context.getString(R.string.one_view_empty_value)
                row.lblFieldValue.setTextColor(ContextCompat.getColor(context, R.color.one_view_text_muted))
                row.lblFieldValue.typeface = Typeface.DEFAULT
                row.imgFieldCall.visibility = View.GONE
                return
            }

            row.lblFieldValue.text = field.value
            row.lblFieldValue.setTextColor(ContextCompat.getColor(context, R.color.one_view_text))

            // Numbers (mono / phone) use a monospace face, like the design.
            row.lblFieldValue.typeface = if (field.type == OneViewProfileFieldType.TEXT) {
                ResourcesCompat.getFont(context, R.font.inter_bold)
            } else {
                Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            }

            if (field.type == OneViewProfileFieldType.PHONE) {
                row.imgFieldCall.visibility = View.VISIBLE
                row.imgFieldCall.contentDescription =
                    context.getString(R.string.one_view_call) + " " + field.label
                row.imgFieldCall.setOnClickListener { onCallClick(field.value) }
            } else {
                row.imgFieldCall.visibility = View.GONE
                row.imgFieldCall.setOnClickListener(null)
            }
        }
    }
}
