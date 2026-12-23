package com.vs.schoolmessenger.Dashboard.Combination

import android.content.Context
import android.graphics.drawable.Drawable
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.Priority
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.CommonScreens.SelectRecipient.SchoolClickListener
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.Constant.isSchoolDashBoardData
import com.vs.schoolmessenger.databinding.SchoolDetailsListItemBinding

class StaffDetailAdapter(
    private val itemList: List<StaffDetails>?,
    val context: Context,
    private var listener: SchoolClickListener,
    private val isStaffRole: String,
    private val isSchoolList: Int
) :
    RecyclerView.Adapter<StaffDetailAdapter.GridViewHolder>() {

    class GridViewHolder(val binding: SchoolDetailsListItemBinding) :
        RecyclerView.ViewHolder(binding.root)


    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GridViewHolder {
        val binding =
            SchoolDetailsListItemBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        return GridViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GridViewHolder, position: Int) {
        val item = itemList!![position]

        // Staff tab works as before: no Select / Selected pill (staff still open a school by tapping it)
        holder.binding.selectionarrow.visibility = View.GONE
        holder.binding.lblSelectPill.visibility = View.GONE
        // Redesign: every school card is a white card with a thin border (was a colour per position)
        holder.binding.rlaStaffDetails.background =
            ContextCompat.getDrawable(context, R.drawable.sc_card)
        val pad = context.resources.getDimensionPixelSize(R.dimen.sixteen)
        holder.binding.rlaStaffDetails.setPadding(pad, pad, pad, pad)

        holder.binding.lblSchoolName.text = item.school_name
        holder.binding.lblRole.text = item.role
        holder.binding.lblStaffName.text = item.name
        // API address can end with a line break: trim so the card has no empty last line
        holder.binding.lblSchoolAddress.text = item.school_address?.trim()

        if (item.school_name_regional.equals("")) {
            holder.binding.lblSchoolRegionalName.visibility = View.GONE
        } else {
            holder.binding.lblSchoolRegionalName.visibility = View.VISIBLE
        }
        holder.binding.lblSchoolRegionalName.text = item.school_name_regional

        if (!item.city.isNullOrBlank()) {
            holder.binding.lblCity.text = item.city
            holder.binding.lblCity.visibility = View.VISIBLE
        } else {
            holder.binding.lblCity.visibility = View.GONE
        }

        holder.binding.rlaStaffDetails.setOnClickListener {
            if (isStaffRole == Constant.isStaffRole) {
                isSchoolDashBoardData = null
                listener.onItemClick(item)
            }
        }

        Glide.with(context)
            .load(item.school_logo)
            .thumbnail(0.1f)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .override(600, 600)
            .centerCrop()  // Crop to fit circle efficiently
            .dontAnimate()  // Skip fade-in for snappier lists
            .priority(Priority.HIGH)  // Prioritize over other loads
            .placeholder(R.drawable.school_sample) // Temporary image while loading
            .listener(object : RequestListener<Drawable> {
                override fun onLoadFailed(
                    e: GlideException?,
                    model: Any?,
                    target: com.bumptech.glide.request.target.Target<Drawable?>,
                    isFirstResource: Boolean
                ): Boolean {
                    // Log the error if needed
                    Log.e("GlideError", "Image load failed", e)
                    return false
                }

                override fun onResourceReady(
                    resource: Drawable,
                    model: Any,
                    target: com.bumptech.glide.request.target.Target<Drawable?>?,
                    dataSource: DataSource,
                    isFirstResource: Boolean
                ): Boolean {
                    return false
                }
            })
            .into(holder.binding.imgSchool)

    }

    override fun getItemCount(): Int = itemList!!.size
}