package com.vs.schoolmessenger.School.MessageFromManagement.Adapter

import android.content.Context
import android.text.TextUtils
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.MessageFromManagement.Model.GetMessagesStaffData
import com.vs.schoolmessenger.School.MessageFromManagement.MsgStaffListener
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.SharedPreference
import com.vs.schoolmessenger.Utils.ShimmerUtil

class MessageFromStaffAdapter(
    private var itemList: MutableList<GetMessagesStaffData> = mutableListOf(),
    private val listener: MsgStaffListener,
    private val context: Context,
    private var isLoading: Boolean
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val TYPE_SHIMMER = 0
    private val TYPE_DATA = 1

    // School logo for the card's school strip: the signed-in staff's schools (session), matched by school_id
    private val schoolLogos: Map<String, String> by lazy {
        val logos = SharedPreference.getUserDetails(context)?.staff_details.orEmpty()
            .associate { it.school_id to it.school_logo }.toMutableMap()
        SharedPreference.getStaffDetails(context)?.let { logos.putIfAbsent(it.school_id, it.school_logo) }
        logos
    }

    override fun getItemViewType(position: Int): Int {
        return if (isLoading) TYPE_SHIMMER else TYPE_DATA
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_SHIMMER) {
            val shimmerView = ShimmerUtil.wrapWithShimmer(parent, R.layout.message_from_staff)
            ShimmerViewHolder(shimmerView)
        } else {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.message_from_staff, parent, false)
            DataViewHolder(view)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is DataViewHolder && !isLoading) {
            holder.bind(itemList[position], position)
        } else if (holder is ShimmerViewHolder) {
            holder.startShimmer()
        }
    }

    override fun getItemCount(): Int {
        return if (isLoading) 20 else itemList.size
    }

    // Replace all data
    fun updateData(newList: List<GetMessagesStaffData>) {
        itemList.clear()
        itemList.addAll(newList)
        notifyDataSetChanged()
    }

    // Append new data safely
    fun AppendData(newList: List<GetMessagesStaffData>?) {
        if (newList.isNullOrEmpty()) return

        if (itemList == null) {
            itemList = mutableListOf()
        }

        val oldSize = itemList!!.size
        itemList!!.addAll(newList)
        Log.d("ListSize", itemList.size.toString())
        Log.d("ListSize", itemList.toString())

        // Notify correctly based on whether it was empty or not
        if (oldSize == 0) {
            notifyDataSetChanged()
        } else {
            notifyItemRangeInserted(oldSize, newList.size)
        }
    }


    fun getCurrentListSize(): Int {
        return itemList.size
    }

    inner class DataViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val lblTitle: TextView = itemView.findViewById(R.id.lblTitle)
        private val lblLogo: TextView = itemView.findViewById(R.id.lblLogo)
        private val lblName: TextView = itemView.findViewById(R.id.lblName)
        private val lblRole: TextView = itemView.findViewById(R.id.lblRole)
        private val lblTimeDate: TextView = itemView.findViewById(R.id.lblTimeDate)
        private val lblSchoolName: TextView = itemView.findViewById(R.id.lblSchoolName)
        private val lblDescription: TextView = itemView.findViewById(R.id.lblDescription)
        private val imgReadStatus: View = itemView.findViewById(R.id.imgReadStatus)
        private val ryrEmergencyvoice: View = itemView.findViewById(R.id.ryrEmergencyvoice)
        private val rlaHeader: View = itemView.findViewById(R.id.rlaHeader)
        private val lblView: TextView = itemView.findViewById(R.id.lblView)
        private val imgSchoolLogo: ImageView = itemView.findViewById(R.id.imgSchoolLogo)
        private val imgSchoolIcon: ImageView = itemView.findViewById(R.id.imgSchoolIcon)

        fun bind(data: GetMessagesStaffData, position: Int) {
            lblTitle.text = data.title
            val name = data.sent_by ?: ""
            lblLogo.text = Constant.getInitials(name)
            lblName.text = name

            if (!data.role.isNullOrBlank()) {
                lblRole.text = data.role
                lblRole.visibility = View.VISIBLE
            } else {
                lblRole.visibility = View.GONE
            }
            if (data.is_emergency) {
                ryrEmergencyvoice.visibility = View.VISIBLE
            } else {
                ryrEmergencyvoice.visibility = View.GONE
            }


            lblSchoolName.text = data.school_name
            val logo = schoolLogos[data.school_id]
            imgSchoolLogo.visibility = if (logo.isNullOrBlank()) View.GONE else View.VISIBLE
            imgSchoolIcon.visibility = if (logo.isNullOrBlank()) View.VISIBLE else View.GONE
            if (logo.isNullOrBlank()) Glide.with(imgSchoolLogo).clear(imgSchoolLogo)
            else Glide.with(imgSchoolLogo).load(logo).centerCrop().into(imgSchoolLogo)

            lblTimeDate.text = "${Constant.isFormatDate(data.date.toString())} ${data.time}"

            lblTitle.apply {
                ellipsize = TextUtils.TruncateAt.END
                maxLines = 2
            }

            lblDescription.apply {
                ellipsize = TextUtils.TruncateAt.END
                maxLines = 2
            }

            imgReadStatus.visibility = if (data.is_unread) View.VISIBLE else View.GONE

            // Text and attachment messages show their description (2 lines); voice messages none
            val showDescription = (data.type == Constant.TEXT || data.type == Constant.ATTACHMENT_) &&
                    !data.description.isNullOrBlank()
            lblDescription.visibility = if (showDescription) View.VISIBLE else View.GONE
            lblDescription.text = if (showDescription) data.description else ""

            val open = View.OnClickListener {
                Constant.isVideoPostedDate = data.date.toString() + " " + data.time
                imgReadStatus.visibility = View.GONE
                listener.onStaffClick(data)
            }
            rlaHeader.setOnClickListener(open)
            lblView.setOnClickListener(open)
            lblView.contentDescription =
                context.getString(R.string.sc_am_view_from, data.title.orEmpty(), name)
        }
    }

    class ShimmerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun startShimmer() {
            ShimmerUtil.startShimmer(itemView)
        }
    }
}