package com.vs.schoolmessenger.School.AbsenteesMarking.AbsenteesFinalListAdapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.AbsenteesMarking.AbsenteesMarkingModel.GetAttendanceDetails.GetAttendanceStudentListData

/**
 * Confirm sheet list (design frame Attendance-Confirm): one tab's students (Absent, Late or OD) with a Remove pill.
 * Remove drops the row here and hands the student back to the screen, which sets them to present.
 */
class AbsenteesFinalListAdapter(
    private val itemList: MutableList<GetAttendanceStudentListData>,
    private val onRemove: (GetAttendanceStudentListData) -> Unit
) : RecyclerView.Adapter<AbsenteesFinalListAdapter.DataViewHolder>() {

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DataViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.absentees_final_list_item, parent, false)
        return DataViewHolder(view)
    }

    override fun onBindViewHolder(holder: DataViewHolder, position: Int) {
        holder.bind(itemList[position])
    }

    override fun getItemCount(): Int = itemList.size

    inner class DataViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val lblName: TextView = itemView.findViewById(R.id.lblName)
        private val lblAdmissionNo: TextView = itemView.findViewById(R.id.lblAdmissionNo)
        private val btnRemove: TextView = itemView.findViewById(R.id.btnRemove)

        fun bind(data: GetAttendanceStudentListData) {
            val context = itemView.context
            val name = data.name.orEmpty()
            lblName.text = name

            // admission_no / roll_no from get-student-list
            val admission = data.admission_no.orEmpty()
            val roll = data.roll_no.orEmpty()
            val subtitle = when {
                admission.isNotEmpty() && roll.isNotEmpty() ->
                    context.getString(R.string.sc_atr_admn_roll, admission, roll)
                admission.isNotEmpty() -> context.getString(R.string.sc_atr_admn_no, admission)
                roll.isNotEmpty() -> context.getString(R.string.sc_atr_roll_no, roll)
                else -> ""
            }
            lblAdmissionNo.text = subtitle
            lblAdmissionNo.visibility = if (subtitle.isEmpty()) View.GONE else View.VISIBLE

            btnRemove.contentDescription = context.getString(R.string.sc_atr_remove_cd, name)
            btnRemove.setOnClickListener {
                val position = bindingAdapterPosition
                if (position != RecyclerView.NO_POSITION) {
                    val removed = itemList.removeAt(position)
                    notifyItemRemoved(position)
                    onRemove(removed)
                }
            }
        }
    }
}
