package com.vs.schoolmessenger.School.StudentReport

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.Priority
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.databinding.StudentReportItemBinding

/** Student cards; placeholder cards while [isLoading]. */
class StudentReportAdapter(
    private var itemList: List<StudentReportData>,
    private val listener: StudentReportClickListener,
    private var isLoading: Boolean
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private companion object {
        const val TYPE_SHIMMER = 0
        const val TYPE_DATA = 1
        const val SHIMMER_CARDS = 4
    }

    override fun getItemViewType(position: Int): Int = if (isLoading) TYPE_SHIMMER else TYPE_DATA

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return if (viewType == TYPE_SHIMMER) {
            ShimmerViewHolder(inflater.inflate(R.layout.student_report_skeleton, parent, false))
        } else {
            DataViewHolder(StudentReportItemBinding.inflate(inflater, parent, false))
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is DataViewHolder) holder.bind(itemList[position], listener)
    }

    override fun getItemCount(): Int = if (isLoading) SHIMMER_CARDS else itemList.size

    fun showLoading() {
        isLoading = true
        itemList = emptyList()
        notifyDataSetChanged()
    }

    fun updateData(newList: List<StudentReportData>) {
        isLoading = false
        itemList = newList
        notifyDataSetChanged()
    }

    class ShimmerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView)

    class DataViewHolder(private val binding: StudentReportItemBinding) :
        RecyclerView.ViewHolder(binding.root) {

        init {
            // android:clipToOutline works in XML only from Android 12
            binding.lytCard.clipToOutline = true
            binding.lytPhoto.clipToOutline = true
        }

        fun bind(data: StudentReportData, listener: StudentReportClickListener) {
            // The API may send null for any of these
            val name = clean(data.name)
            binding.lblStudentName.text = name
            binding.lblInitial.text = name.firstOrNull()?.uppercase().orEmpty()
            val classSection = listOf(clean(data.class_name), clean(data.section_name))
                .filter { it.isNotEmpty() }.joinToString("-")
            binding.lblStandardAndSection.text = classSection
            binding.lytClassChip.visibility = visibleIf(classSection.isNotEmpty())

            setValue(binding.lblAdmisionNumber, clean(data.admission_no))
            setValue(binding.lblGender, clean(data.gender))
            val dob = clean(data.dob)
            setValue(binding.lblDOB, if (dob.isEmpty()) "" else clean(Constant.convertDateTimeFormat(dob)))
            setValue(binding.lblFatherName, clean(data.father_name))
            setValue(binding.lblTeacherName, clean(data.class_teacher))
            setValue(binding.lblRollNo, clean(data.roll_no))

            val hasMobile = clean(data.primary_mobile).isNotEmpty()
            val hasMail = clean(data.email).isNotEmpty()
            val canEditProfile = data.is_profile_edit
            binding.lnrMobileNumber.visibility = visibleIf(hasMobile)
            binding.lnrSMS.visibility = visibleIf(hasMobile)
            binding.lnrEmail.visibility = visibleIf(hasMail)
            binding.lnrUpdateProfile.visibility = visibleIf(canEditProfile)
            binding.imgStudentIcon.visibility = visibleIf(canEditProfile)
            binding.lytActions.visibility = visibleIf(hasMobile || hasMail || canEditProfile)

            // The first letter of the name stays behind the photo when there is none or it cannot load
            Glide.with(binding.imgStudent)
                .load(clean(data.profile).ifEmpty { null })
                .dontAnimate()
                .priority(Priority.HIGH)
                .into(binding.imgStudent)

            binding.lnrMobileNumber.setOnClickListener { listener.onPhoneClick(data) }
            binding.lnrSMS.setOnClickListener { listener.onMessageClick(data) }
            binding.lnrEmail.setOnClickListener { listener.onMailClick(data) }
            binding.lnrUpdateProfile.setOnClickListener { listener.onCamerClick(data) }
            binding.imgStudentIcon.setOnClickListener { listener.onCamerClick(data) }
            binding.lnrStudentFeeDetails.setOnClickListener { listener.onClickStudentFee(data) }
            binding.lnrOneViewReport.setOnClickListener { listener.onClickStudentOneViewReport(data) }
        }

        private fun setValue(view: TextView, value: String) {
            val empty = value.isEmpty() || value == NO_VALUE
            view.text = if (empty) NO_VALUE else value
            view.setTextColor(
                ContextCompat.getColor(view.context, if (empty) R.color.sc_ink_muted else R.color.sc_ink)
            )
        }

        private fun visibleIf(show: Boolean): Int = if (show) View.VISIBLE else View.GONE

        private fun clean(value: String?): String = value?.trim().orEmpty()

        private companion object {
            const val NO_VALUE = "--"
        }
    }
}
