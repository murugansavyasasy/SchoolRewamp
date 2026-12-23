package com.vs.schoolmessenger.CommonScreens.SchoolList

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.bumptech.glide.Glide
import com.vs.schoolmessenger.Auth.MobilePasswordSignIn.StaffDetails
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.Utils.ShimmerUtil

class SchoolListAdapter(
    private var isMultipleSchool: Boolean,
    private val selectedIds: MutableList<String>,
    private var itemList: List<StaffDetails>?,
    private var listener: SchoolListClickListener,
    private var context: Context,
    private var isLoading: Boolean,
    // Schools shown in the sheet (item_school_sheet): tap picks the school, or ticks it when isMultipleSchool
    // (Notice board); onSelectionChanged then lets SchoolList update the "Selected" footer.
    private val sheetRow: Boolean = false,
    private val onSelectionChanged: (() -> Unit)? = null
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val rowLayout get() = if (sheetRow) R.layout.item_school_sheet else R.layout.schools_list_item

    private val TYPE_SHIMMER = 0
    private val TYPE_DATA = 1

    override fun getItemViewType(position: Int): Int {
        return if (isLoading) TYPE_SHIMMER else TYPE_DATA
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_SHIMMER) {
            val shimmerView = ShimmerUtil.wrapWithShimmer(parent, rowLayout)
            ShimmerViewHolder(shimmerView)
        } else {
            val view =
                LayoutInflater.from(parent.context)
                    .inflate(rowLayout, parent, false)
            DataViewHolder(view, context) // Pass context to DataViewHolder
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is DataViewHolder) {
            if (sheetRow) {
                holder.bindSheet(itemList!![position], position == itemCount - 1)
                if (isMultipleSchool) holder.bindTick(itemList!![position], selectedIds, onSelectionChanged)
                else holder.rlaHeader.setOnClickListener { listener.onItemClick(itemList!![position]) }
            } else holder.bind(itemList!![position], position, listener, isMultipleSchool, selectedIds)
        } else if (holder is ShimmerViewHolder) {
            holder.startShimmer()
        }
    }

    override fun getItemCount(): Int {
        return if (isLoading) 20 // Show shimmer items while loading
        else itemList?.size ?: 0
    }

    class DataViewHolder(itemView: View, private val context: Context) :
        RecyclerView.ViewHolder(itemView) {
        val imgSchoolLogo: ImageView = itemView.findViewById(R.id.imgSchoolLogo)
        val lblSchoolName: TextView = itemView.findViewById(R.id.lblSchoolName)
        val lblSchoolAddress: TextView = itemView.findViewById(R.id.lblSchoolAddress)
        val lblSchoolRegionalName: TextView = itemView.findViewById(R.id.lblSchoolRegionalName)
        val rlaHeader: View = itemView.findViewById(R.id.rlaHeader)
        val chMultipleSchool: CheckBox = itemView.findViewById(R.id.chMultipleSchool)
        val imgSingleSchoolArrow: ImageView = itemView.findViewById(R.id.imgSingleSchoolArrow)

        fun bind(
            data: StaffDetails,
            position: Int,
            listener: SchoolListClickListener,
            isMultipleSchool: Boolean,
            selectedIds: MutableList<String>
        ) {

            if (isMultipleSchool) {
                chMultipleSchool.visibility = View.VISIBLE
                imgSingleSchoolArrow.visibility = View.GONE
            } else {
                chMultipleSchool.visibility = View.GONE
                imgSingleSchoolArrow.visibility = View.VISIBLE
            }

            lblSchoolName.text = data.school_name
            if (data.school_name_regional != "") {
                lblSchoolRegionalName.visibility = View.GONE
                lblSchoolRegionalName.text = data!!.school_name_regional
            } else {
                lblSchoolRegionalName.visibility = View.GONE
            }
            lblSchoolAddress.text = data.school_address?.trim()

            if (data.school_logo != "") {
                Glide.with(context)
                    .load(data.school_logo)
                    .error(R.drawable.school_sample)
                    .into(imgSchoolLogo)
            }

            rlaHeader.setOnClickListener {
                if (!isMultipleSchool) {
                    listener.onItemClick(data)
                }
            }

            chMultipleSchool.setOnClickListener {
                val schoolId = data.school_id.toInt()
                if (chMultipleSchool.isChecked) {
                    selectedIds.add(schoolId.toString())
                } else {
                    selectedIds.remove(schoolId.toString())
                }
            }

        }

        /** Sheet row: logo (placeholder when the API sends none), name, address (hidden when blank), divider between rows. */
        fun bindSheet(data: StaffDetails, isLast: Boolean) {
            lblSchoolName.text = data.school_name
            lblSchoolRegionalName.visibility = View.GONE
            lblSchoolAddress.text = data.school_address?.trim()
            (lblSchoolAddress.parent as? View)?.visibility =
                if (data.school_address.isNullOrBlank()) View.GONE else View.VISIBLE
            if (!data.school_logo.isNullOrBlank()) {
                Glide.with(context).load(data.school_logo).error(R.drawable.school_sample).into(imgSchoolLogo)
            } else {
                imgSchoolLogo.setImageResource(R.drawable.school_sample)
            }
            chMultipleSchool.visibility = View.GONE
            imgSingleSchoolArrow.visibility = View.VISIBLE
            itemView.findViewById<View>(R.id.vwSchoolDivider).visibility = if (isLast) View.GONE else View.VISIBLE
        }

        /** Notice board: the checkbox follows selectedIds (school_id as Int string, as bind() stores it). */
        fun bindTick(
            data: StaffDetails,
            selectedIds: MutableList<String>,
            onSelectionChanged: (() -> Unit)?
        ) {
            chMultipleSchool.visibility = View.VISIBLE
            imgSingleSchoolArrow.visibility = View.GONE
            val schoolId = data.school_id.toIntOrNull()?.toString() ?: data.school_id
            chMultipleSchool.setOnCheckedChangeListener(null)
            chMultipleSchool.isChecked = selectedIds.contains(schoolId)
            chMultipleSchool.contentDescription = data.school_name
            chMultipleSchool.setOnClickListener {
                if (chMultipleSchool.isChecked) {
                    if (!selectedIds.contains(schoolId)) selectedIds.add(schoolId)
                } else {
                    selectedIds.remove(schoolId)
                }
                onSelectionChanged?.invoke()
            }
            rlaHeader.setOnClickListener { chMultipleSchool.performClick() }
        }
    }

    class ShimmerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun startShimmer() {
            ShimmerUtil.startShimmer(itemView)
        }
    }
}