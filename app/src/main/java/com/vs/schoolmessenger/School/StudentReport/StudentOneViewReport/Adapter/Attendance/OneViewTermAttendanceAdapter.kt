package com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Adapter.Attendance

import android.view.LayoutInflater
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.StudentReport.StudentOneViewReport.Model.Attendance.OneViewTermPercentageData
import com.vs.schoolmessenger.databinding.ItemOneViewTermAttendanceBinding

// "By term" rows: term name, present %, "Absent x%" and a present bar.
class OneViewTermAttendanceAdapter(
    private val terms: List<OneViewTermPercentageData>
) : RecyclerView.Adapter<OneViewTermAttendanceAdapter.TermViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TermViewHolder {
        val binding = ItemOneViewTermAttendanceBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return TermViewHolder(binding)
    }

    override fun onBindViewHolder(holder: TermViewHolder, position: Int) {
        holder.bind(terms[position])
    }

    override fun getItemCount(): Int = terms.size

    class TermViewHolder(private val binding: ItemOneViewTermAttendanceBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(term: OneViewTermPercentageData) {
            val context = binding.root.context
            val present = term.present_percentage.orZero()
            val absent = term.absent_percentage.orZero()

            binding.lblTermName.text = term.name.orEmpty()
            binding.lblTermPresent.text = context.getString(R.string.one_view_percent, present)
            binding.lblTermAbsent.text = context.getString(R.string.one_view_absent_percent, absent)

            val params = binding.viewTermPresentBar.layoutParams as LinearLayout.LayoutParams
            params.weight = (present.toFloatOrNull() ?: 0f).coerceIn(0f, 100f)
            binding.viewTermPresentBar.layoutParams = params
        }

        private fun String?.orZero(): String = if (this.isNullOrBlank()) "0" else this.trim()
    }
}
