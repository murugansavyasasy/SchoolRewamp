package com.vs.schoolmessenger.School.StudentReport

import android.content.Context
import android.content.Intent
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.Priority
import com.vs.schoolmessenger.CommonScreens.FilesViewActivity
import com.vs.schoolmessenger.Dashboard.Combination.PrioritySelection
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ShimmerUtil

class StudentReportAdapter(
    private var itemList: List<StudentReportData>? = emptyList(),
    private var listener: StudentReportClickListener,
    private var context: Context,
    private var isLoading: Boolean
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val TYPE_SHIMMER = 0
    private val TYPE_DATA = 1

    override fun getItemViewType(position: Int): Int {
        return if (isLoading) TYPE_SHIMMER else TYPE_DATA
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_SHIMMER) {
            val shimmerView = ShimmerUtil.wrapWithShimmer(parent, R.layout.student_report_item)
            ShimmerViewHolder(
                shimmerView
            )

        } else {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.student_report_item, parent, false)
            DataViewHolder(view, context)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is DataViewHolder) {
            itemList?.get(position)?.let { data ->
                holder.bind(data, listener)
            }
        }
    }

    override fun getItemCount(): Int {
        return if (isLoading) 20
        else itemList?.size ?: 0
    }

    class DataViewHolder(itemView: View, private val context: Context) :
        RecyclerView.ViewHolder(itemView) {
        private val lblAdmissionNumber: TextView = itemView.findViewById(R.id.lblAdmisionNumber)
        private val lblGender: TextView = itemView.findViewById(R.id.lblGender)
        private val lblDOB: TextView = itemView.findViewById(R.id.lblDOB)
        private val lblRollNo: TextView = itemView.findViewById(R.id.lblRollNo)
        private val lblStudentName: TextView = itemView.findViewById(R.id.lblStudentName)
        private val lblFatherName: TextView = itemView.findViewById(R.id.lblFatherName)
        private val lblTeacherName: TextView = itemView.findViewById(R.id.lblTeacherName)
        private val lblStandardAndSection: TextView =
            itemView.findViewById(R.id.lblStandardAndSection)
        private val profileImage: ImageView = itemView.findViewById(R.id.imgStudent)
        private val cameraicon: ImageView = itemView.findViewById(R.id.imgStudentIcon)
        private val lnrPhoneNumber: LinearLayout = itemView.findViewById(R.id.lnrMobileNumber)
        private val lnrSms: LinearLayout = itemView.findViewById(R.id.lnrSMS)
        private val lnrMail: LinearLayout = itemView.findViewById(R.id.lnrEmail)
        private val rlaEntireCard: RelativeLayout = itemView.findViewById(R.id.rlaEntireCard)
        private val lnrStudentFeeDetails: LinearLayout = itemView.findViewById(R.id.lnrStudentFeeDetails)
        private val lnrOneViewReport: LinearLayout = itemView.findViewById(R.id.lnrOneViewReport)
        private val lnrUpdateProfile: LinearLayout = itemView.findViewById(R.id.lnrUpdateProfile)

        fun bind(data: StudentReportData, listener: StudentReportClickListener) {
            lblAdmissionNumber.text = data.admission_no
            lblGender.text = data.gender
            lblDOB.text = Constant.convertDateTimeFormat(data.dob)
            lblRollNo.text = data.roll_no
            lblStudentName.text = data.name
            lblFatherName.text = data.father_name
            lblTeacherName.text = data.class_teacher
            lblStandardAndSection.text = data.class_name + "-" + data.section_name
            if (data.primary_mobile != "") {
                lnrPhoneNumber.visibility = View.VISIBLE
                lnrSms.visibility = View.VISIBLE

            } else {
                lnrPhoneNumber.visibility = View.GONE
                lnrSms.visibility = View.GONE
            }
            if (data.email != "") {
                lnrMail.visibility = View.VISIBLE
            } else {
                lnrMail.visibility = View.GONE
            }


            val canEditProfile = data.is_profile_edit == true
            cameraicon.visibility = if (canEditProfile) View.VISIBLE else View.GONE
            lnrUpdateProfile.visibility = if (canEditProfile) View.VISIBLE else View.GONE

            Glide.with(context)
                .load(data.profile)
                .placeholder(R.drawable.image_placeholder)
                .dontAnimate()
                .priority(Priority.HIGH)
                .error(R.drawable.default_profile)
                .into(profileImage)


            lnrMail.setOnClickListener {
                listener.onMailClick(data)
            }

            lnrStudentFeeDetails.setOnClickListener {
                listener.onClickStudentFee(data)
            }

            lnrOneViewReport.setOnClickListener {
                listener.onClickStudentOneViewReport(data)
            }

            lnrSms.setOnClickListener {
                listener.onMessageClick(data)
            }

            lnrPhoneNumber.setOnClickListener {
                listener.onPhoneClick(data)
            }


            cameraicon.setOnClickListener(null)
            lnrUpdateProfile.setOnClickListener(null)

            if (canEditProfile) {
                cameraicon.visibility = View.VISIBLE
                lnrUpdateProfile.visibility = View.VISIBLE

                cameraicon.isClickable = true
                cameraicon.isFocusable = true

                lnrUpdateProfile.isClickable = true
                lnrUpdateProfile.isFocusable = true

                cameraicon.setOnClickListener {
                    listener.onCamerClick(data)
                }

                lnrUpdateProfile.setOnClickListener {
                    listener.onCamerClick(data)
                }
            } else {
                cameraicon.visibility = View.GONE
                lnrUpdateProfile.visibility = View.GONE
            }
        }

    }

    fun updateData(newList: List<StudentReportData>) {
        itemList = newList
        notifyDataSetChanged()
    }


    class ShimmerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun startShimmer() {
            ShimmerUtil.startShimmer(itemView)
        }
    }

}