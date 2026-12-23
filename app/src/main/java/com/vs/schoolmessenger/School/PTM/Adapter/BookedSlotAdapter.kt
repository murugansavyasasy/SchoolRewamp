package com.vs.schoolmessenger.School.PTM.Adapter

import android.content.Context
import android.graphics.PorterDuff
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.graphics.ColorUtils
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.facebook.shimmer.ShimmerFrameLayout
import com.google.android.material.imageview.ShapeableImageView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.PTM.DataClass.BookedSlotItem
import com.vs.schoolmessenger.School.PTM.InterFace.BookedSlotCancelReOpenClickListener
import com.vs.schoolmessenger.Utils.Constant

class BookedSlotAdapter(
    private val bookedSlotList: List<BookedSlotItem>,
    private val context: Context,
    private val listener: BookedSlotCancelReOpenClickListener,
    private val isShimmer: Boolean
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val TYPE_SHIMMER = 0
    private var expandedPosition: Int = -1

    private val TYPE_DATA = 1

    override fun getItemViewType(position: Int): Int =
        if (isShimmer) TYPE_SHIMMER else TYPE_DATA

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_SHIMMER) {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.shimmer_view_big_list, parent, false)
            ShimmerViewHolder(view)
        } else {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_booked_slot, parent, false)
            BookedViewHolder(view)
        }
    }

    override fun getItemCount(): Int = if (isShimmer) 6 else bookedSlotList.size

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is ShimmerViewHolder) holder.startShimmer()
        else if (holder is BookedViewHolder) holder.bind(bookedSlotList[position])
    }

    class ShimmerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val shimmer: ShimmerFrameLayout = itemView.findViewById(R.id.shimmer_view_container)
        fun startShimmer() = shimmer.startShimmer()
    }

    inner class BookedViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        private val lblTitle: TextView = itemView.findViewById(R.id.lblTitle)
        private val lblMode: TextView = itemView.findViewById(R.id.lblMode)
        private val lblTime: TextView = itemView.findViewById(R.id.lblTime)
        private val lblDuration: TextView = itemView.findViewById(R.id.lblDuration)
        private val lblName: TextView = itemView.findViewById(R.id.lblName)
        private val lblClass: TextView = itemView.findViewById(R.id.lblClass)
        private val lblAvatar: TextView = itemView.findViewById(R.id.lblAvatar)
        private val txtFather: TextView = itemView.findViewById(R.id.txtFatherName)
        private val txtMother: TextView = itemView.findViewById(R.id.txtMotherName)
        private val lblFatherName: View = itemView.findViewById(R.id.lblFatherName)
        private val lblMotherName: View = itemView.findViewById(R.id.lblMotherName)
        private val imgProfile: ShapeableImageView = itemView.findViewById(R.id.imgProfile)
        private val imgExpand: ImageView = itemView.findViewById(R.id.imgExpand)
        private val imgExpandTouch: View = itemView.findViewById(R.id.imgExpandTouch)
        private val imgDot: ImageView = itemView.findViewById(R.id.imgDot)
        private val lblDate: TextView = itemView.findViewById(R.id.lblDate)
        private val conParentName: View = itemView.findViewById(R.id.conParentName)
        private val lblStatus: TextView = itemView.findViewById(R.id.lblStatus)
        private val imgCheckmark: ImageView = itemView.findViewById(R.id.imgCheckmark)
        private val rytStatusBanner: View = itemView.findViewById(R.id.rytStatusBanner)
        private val lblWaitingBooking: TextView = itemView.findViewById(R.id.lblWaitingBooking)
        private val cardBookedBy: View = itemView.findViewById(R.id.cardBookedBy)

        fun bind(data: BookedSlotItem) {
            // every value below comes from the booked-slots API
            lblTitle.text = data.event_name ?: ""
            lblDate.text = Constant.covertDate(data.date.toString())
            lblMode.text = data.event_mode ?: ""
            lblTime.text = "${data.from_time ?: ""} \u2013 ${data.to_time ?: ""}"
            lblDuration.visibility = if (data.meeting_duration != null) View.VISIBLE else View.GONE
            lblDuration.text = "${data.meeting_duration} ${context.getString(R.string.minutes)}"
            lblName.text = data.student_name ?: ""
            lblAvatar.text = data.student_name?.trim()?.firstOrNull()?.uppercase() ?: ""
            lblClass.text = listOfNotNull(data.class_name, data.section_name)
                .filter { it.isNotBlank() }.joinToString(" - ")

            val hasFather = !data.father_name.isNullOrBlank()
            val hasMother = !data.mother_name.isNullOrBlank()
            txtFather.text = data.father_name ?: ""
            txtMother.text = data.mother_name ?: ""
            lblFatherName.visibility = if (hasFather) View.VISIBLE else View.GONE
            txtFather.visibility = lblFatherName.visibility
            lblMotherName.visibility = if (hasMother) View.VISIBLE else View.GONE
            txtMother.visibility = lblMotherName.visibility

            // photo when the API sends one, else the initial underneath
            val url = data.profile_url
            if (!url.isNullOrBlank() && url != "null") {
                imgProfile.visibility = View.VISIBLE
                Glide.with(itemView.context).load(url).into(imgProfile)
            } else {
                Glide.with(itemView.context).clear(imgProfile)
                imgProfile.visibility = View.GONE
            }

            // the parents' names open under the "Booked by" row
            val position = bindingAdapterPosition
            val isExpanded = position == expandedPosition
            conParentName.visibility = if (isExpanded && (hasFather || hasMother)) View.VISIBLE else View.GONE
            imgExpand.rotation = if (isExpanded) 180f else 0f
            imgExpandTouch.visibility = if (hasFather || hasMother) View.VISIBLE else View.INVISIBLE
            imgExpandTouch.setOnClickListener {
                val previous = expandedPosition
                expandedPosition = if (isExpanded) -1 else position
                if (previous >= 0 && previous != position) notifyItemChanged(previous)
                notifyItemChanged(position)
            }

            // cancel / reopen only when the API allows it, not for completed slots (as before)
            imgDot.visibility =
                if (data.can_cancel == true && data.slot_status != "Completed") View.VISIBLE else View.GONE
            imgDot.setOnClickListener {
                listener.onBookedSlotCancelReOpenClickListener(data, it, bindingAdapterPosition)
            }

            // stamp + banner from is_cancelled_by_staff / slot_status
            when {
                data.is_cancelled_by_staff == true || data.slot_status == "Cancelled" -> showState(
                    R.string.cancelled, R.color.sc_pt_red, R.color.sc_pt_red_bg, R.color.sc_pt_red_line,
                    R.drawable.ic_sc_x_circle, R.string.sc_pt_slot_cancelled
                )

                data.slot_status == "Expired" -> showState(
                    R.string.expired, R.color.sc_pt_grey, R.color.sc_pt_grey_bg, R.color.sc_pt_grey_line,
                    R.drawable.ic_sc_clock, R.string.sc_pt_slot_expired
                )

                else -> showState(R.string.booked, R.color.sc_pt_green, 0, 0, R.drawable.ic_sc_pt_seal_check, 0)
            }
        }

        /** The design's stamp: a 2.2dp outer ring and a fainter 1dp inner ring, 4dp inside it. */
        private fun stamp(c: Int): LayerDrawable {
            val dp = context.resources.displayMetrics.density
            val outer = GradientDrawable().apply {
                cornerRadius = 11 * dp
                setStroke((2.2f * dp).toInt(), c)
            }
            val inner = GradientDrawable().apply {
                cornerRadius = 8 * dp
                setStroke(dp.toInt(), ColorUtils.setAlphaComponent(c, 140))
            }
            val inset = (4 * dp).toInt()
            return LayerDrawable(arrayOf(outer, inner)).apply { setLayerInset(1, inset, inset, inset, inset) }
        }

        /** [banner] 0: booked, so the green stamp and the "Booked by" panel; otherwise the stamp and a banner. */
        private fun showState(status: Int, colour: Int, bannerBg: Int, bannerLine: Int, icon: Int, banner: Int) {
            val c = ContextCompat.getColor(context, colour)
            lblStatus.setText(status)
            lblStatus.setTextColor(c)
            imgCheckmark.setImageResource(icon)
            imgCheckmark.setColorFilter(c, PorterDuff.Mode.SRC_IN)
            rytStatusBanner.background = stamp(c)
            cardBookedBy.visibility = if (banner == 0) View.VISIBLE else View.GONE
            lblWaitingBooking.visibility = if (banner == 0) View.GONE else View.VISIBLE
            if (banner != 0) {
                lblWaitingBooking.setText(banner)
                lblWaitingBooking.setTextColor(c)
                lblWaitingBooking.background = GradientDrawable().apply {
                    cornerRadius = context.resources.getDimension(R.dimen.fourteen)
                    setColor(ContextCompat.getColor(context, bannerBg))
                    setStroke(
                        context.resources.getDimensionPixelSize(R.dimen.one),
                        ContextCompat.getColor(context, bannerLine)
                    )
                }
            }
        }
    }
}
