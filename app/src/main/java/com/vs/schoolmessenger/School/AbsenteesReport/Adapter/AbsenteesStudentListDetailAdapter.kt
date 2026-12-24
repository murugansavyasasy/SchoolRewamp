package com.vs.schoolmessenger.School.AbsenteesReport.Adapter

import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Filter
import android.widget.Filterable
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.AbsenteesReport.Listener.AbsenteesStudentDetailClickListener
import com.vs.schoolmessenger.School.AbsenteesReport.Model.Student
import com.vs.schoolmessenger.School.Assignment.Utils.TpPalette
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ShimmerUtil
import com.vs.schoolmessenger.databinding.AbsenteesStudentFooterlistBinding

class AbsenteesStudentListDetailAdapter(
    private var itemList: List<Student>?,
    private val listener: AbsenteesStudentDetailClickListener?,
    private val context: Context,
    private var isLoading: Boolean
) : RecyclerView.Adapter<RecyclerView.ViewHolder>(), Filterable {

    private val TYPE_SHIMMER = 0
    private val TYPE_DATA = 1

    private var fullList: List<Student> = itemList ?: listOf()
    private var filteredList: List<Student> = itemList ?: listOf()

    init {
        fullList = itemList ?: listOf()
        filteredList = fullList
    }

    override fun getItemViewType(position: Int): Int {
        return if (isLoading) TYPE_SHIMMER else TYPE_DATA
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_SHIMMER) {
            val shimmerView =
                ShimmerUtil.wrapWithShimmer(parent, R.layout.absentees_student_footerlist)
            ShimmerViewHolder(shimmerView)
        } else {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.absentees_student_footerlist, parent, false)
            DataViewHolder(view, context)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is DataViewHolder) {
            holder.bind(filteredList[position], position, listener)
        } else if (holder is ShimmerViewHolder) {
            holder.startShimmer()
        }
    }

    override fun getItemCount(): Int {
        return if (isLoading) 5 else filteredList.size
    }

    fun updateData(newList: List<Student>) {
        isLoading = false
        itemList = newList
        fullList = newList
        filteredList = newList
        notifyDataSetChanged()
    }

    override fun getFilter(): Filter {
        return object : Filter() {
            override fun performFiltering(constraint: CharSequence?): FilterResults {
                val query = constraint?.toString()?.lowercase()?.trim() ?: ""
                val result = if (query.isEmpty()) {
                    fullList
                } else {
                    fullList.filter {
                        // Safe null checks with Elvis (default to empty string)
                        val studentName = it.student_name?.lowercase() ?: ""
                        val admissionNo = it.admission_no?.lowercase() ?: ""
                        val primaryMobile = it.primary_mobile?.lowercase() ?: ""
                        val studentId = it.student_id?.lowercase() ?: ""
                        val rollNo = it.roll_no?.lowercase() ?: ""

                        studentName.contains(query) ||
                                admissionNo.contains(query) ||
                                primaryMobile.contains(query) ||
                                studentId.contains(query) ||
                                rollNo.contains(query)
                    }
                }
                return FilterResults().apply { values = result }
            }

            override fun publishResults(constraint: CharSequence?, results: FilterResults?) {
                filteredList = results?.values as? List<Student> ?: listOf()
                listener?.onSearchResultEmpty(filteredList.isEmpty())
                notifyDataSetChanged()
            }
        }
    }

    class DataViewHolder(itemView: View, private val context: Context) :
        RecyclerView.ViewHolder(itemView) {
        private val binding = AbsenteesStudentFooterlistBinding.bind(itemView)

        fun bind(data: Student, position: Int, listener: AbsenteesStudentDetailClickListener?) {
            val name = data.student_name.orEmpty().trim()
            binding.lblStudentName.text = name
            showNumber(binding.lblAdmissionNo, R.string.admission_no, data.admission_no)
            showNumber(binding.lblRollNo, R.string.roll_no, data.roll_no)
            showAvatar(name, data.photo_path, position)

            // attd_status: "forenoon/afternoon", for example "A/P"
            val status = data.att_status.orEmpty().split("/")
            showStatus(binding.lblStatusFn, R.string.fn, status.getOrNull(0))
            showStatus(binding.lblStatusAn, R.string.an, status.getOrNull(1))

            if (listener != null) itemView.setOnClickListener { listener.onFooterItemClicked(position, data) }
        }

        private fun showNumber(view: TextView, label: Int, number: String?) {
            view.isVisible = !number.isNullOrBlank()
            view.text = "${context.getString(label)}: ${number.orEmpty()}"
        }

        private fun showAvatar(name: String, photo: String?, position: Int) {
            val (textColor, circleColor) = TpPalette.avatarAt(context, position)
            binding.lblStudentInitials.text = Constant.getFirstLetters(name)
            binding.lblStudentInitials.setTextColor(textColor)
            binding.lblStudentInitials.backgroundTintList = ColorStateList.valueOf(circleColor)
            // The initials stay visible behind the photo until it is loaded, or when it can't be loaded
            binding.imgStudentPhoto.isVisible = !photo.isNullOrBlank()
            if (photo.isNullOrBlank()) Glide.with(context).clear(binding.imgStudentPhoto)
            else Glide.with(context).load(photo).into(binding.imgStudentPhoto)
        }

        private fun showStatus(view: TextView, session: Int, status: String?) {
            val code = status?.trim()?.uppercase().orEmpty()
            val color = when (code) {
                "P" -> R.color.sc_success
                "A" -> R.color.sc_danger
                "P~" -> R.color.sc_emergency_icon
                "OD" -> R.color.sc_primary_strong
                else -> R.color.sc_ink_muted
            }
            view.text = if (code == "P~") "LA" else code.ifEmpty { "-" }
            view.backgroundTintList = ContextCompat.getColorStateList(context, color)
            view.contentDescription = "${context.getString(session)}: ${view.text}"
        }
    }

    class ShimmerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun startShimmer() {
            ShimmerUtil.startShimmer(itemView)
        }
    }
}
