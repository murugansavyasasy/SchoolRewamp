package com.vs.schoolmessenger.Dashboard.Combination

import com.vs.schoolmessenger.Utils.SelectPill

import android.app.Activity
import android.content.Context
import android.graphics.drawable.Drawable
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.bumptech.glide.Priority
import com.bumptech.glide.load.DataSource
import com.bumptech.glide.load.engine.DiskCacheStrategy
import com.bumptech.glide.load.engine.GlideException
import com.bumptech.glide.request.RequestListener
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.ChildDetails
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.Constant.isParentDashBoardData
import com.vs.schoolmessenger.databinding.StudentDetailsListItemNewBinding

class StudentDetailAdapter(
    private val itemList: List<ChildDetails>?, private var listener: PriorityClickListener,
    val context: Context,
    // Redesign: tapping a card selects it; Proceed on Choose your role opens the selected child
    private val onSelected: (ChildDetails) -> Unit = {}
) :
    RecyclerView.Adapter<StudentDetailAdapter.GridViewHolder>() {

    var selectedPosition = RecyclerView.NO_POSITION

    class GridViewHolder(val binding: StudentDetailsListItemNewBinding) :
        RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): GridViewHolder {
        val binding = StudentDetailsListItemNewBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return GridViewHolder(binding)
    }

    override fun onBindViewHolder(holder: GridViewHolder, position: Int) {
        val item = itemList!![position]
        // Redesign: every child card is a white card with a thin border (was a colour per child)
        holder.binding.rlaStudent.setBackgroundResource(R.drawable.sc_card)
        val pad = context.resources.getDimensionPixelSize(R.dimen.sixteen)
        holder.binding.rlaStudent.setPadding(pad, pad, pad, pad)
        // Redesign: Select / Selected pill; the tapped card is the selected one
        SelectPill.bind(holder.binding.lblSelectPill, position == selectedPosition)

        holder.binding.rlaStudent.setOnClickListener {
            if (!item.is_not_allow) {
                val previous = selectedPosition
                selectedPosition = holder.bindingAdapterPosition
                if (previous != RecyclerView.NO_POSITION) notifyItemChanged(previous)
                notifyItemChanged(selectedPosition)
                onSelected(item)
            } else {
                Constant.showDataValidationNoDashboardRedirect(
                    "Info",
                    item.display_message,
                    context as Activity
                )
            }
        }

        holder.binding.lblRegisterNumber.text =
            context.getString(R.string.Roll_No) + item.roll_number
        holder.binding.lblClassTeacher.text =
            context.getString(R.string.Class_Teacher) + item.class_teacher
        if (item.school_name_regional == "") {
            holder.binding.lblSchoolRegionalName.visibility = View.GONE
        } else {
            holder.binding.lblSchoolRegionalName.visibility = View.VISIBLE
        }
        holder.binding.lblSchoolRegionalName.text = item.school_name_regional
        holder.binding.lblName.text = item.name
        holder.binding.lblClass.text = item.standard_name + " - " + item.section_name
        holder.binding.lblSchoolName.text = item.school_name
        holder.binding.lblSchoolPlace.text = item.school_city
        holder.binding.lblacademicyear.text =
            "${context.getString(R.string.academic_year)} : ${item.academic_year_name}"

        Glide.with(context)
            .load(item.profile)
            .thumbnail(0.1f)
            .diskCacheStrategy(DiskCacheStrategy.ALL)
            .override(600, 600)
            .centerCrop()  // Crop to fit circle efficiently
            .dontAnimate()  // Skip fade-in for snappier lists
            .priority(Priority.HIGH)  // Prioritize over other loads
            .placeholder(R.drawable.default_profile_fill_icon) // Temporary image while loading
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
            .into(holder.binding.imgStudentProfile)


    }

    override fun getItemCount(): Int = itemList!!.size
}