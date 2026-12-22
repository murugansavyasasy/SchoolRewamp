package com.vs.schoolmessenger.CommonScreens.SpecificStudent

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.CheckBox
import android.widget.RelativeLayout
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.facebook.shimmer.ShimmerFrameLayout
import com.vs.schoolmessenger.CommonScreens.RecipientDataClasses.NameAndIds
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.Assignment.Utils.TpPalette
import com.vs.schoolmessenger.School.Communication.Adapter.VoiceHistoryAdapter
import com.vs.schoolmessenger.Utils.ShimmerUtil

class SpecificStudentAdapter(
    private var itemList: List<NameAndIds>?,
    private var listener: SpecificStudentSelectClickListener,
    private var context: Context,
    private var isLoading: Boolean,
    // Tasks & Projects only: 2-column tiles; returns the student's avatar palette slot (index in the API list).
    private val tileSlotOf: ((NameAndIds) -> Int)? = null
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val itemLayout =
        if (tileSlotOf != null) R.layout.specific_student_tile else R.layout.specific_student_item

    private val TYPE_SHIMMER = 0
    private val TYPE_DATA = 1
    private var selectAll = false
    private val selectedIds = mutableSetOf<String>()
    private var fullItemList: List<NameAndIds>? = null

    private var expandedPosition: Int = RecyclerView.NO_POSITION

    override fun getItemViewType(position: Int): Int {
        return if (isLoading) TYPE_SHIMMER else TYPE_DATA
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_SHIMMER) {
            val shimmerView = ShimmerUtil.wrapWithShimmer(parent, itemLayout)
            VoiceHistoryAdapter.ShimmerViewHolder(
                shimmerView
            )
        } else {
            val view = LayoutInflater.from(parent.context)
                .inflate(itemLayout, parent, false)
            DataViewHolder(view, context, tileSlotOf)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is DataViewHolder && itemList != null) {
            holder.bind(
                itemList!![position],
                position,
                position == expandedPosition,
                listener,
                selectedIds
            )
        }
    }

    override fun getItemCount(): Int {
        return if (isLoading) 20 else itemList?.size ?: 0
    }

    fun selectAll(select: Boolean) {
        selectAll = select
        if (select) {
            itemList?.forEach { selectedIds.add(it.id.toString()) }
        } else {
            selectedIds.clear()
        }
        notifyDataSetChanged()
    }

    fun getSelectedItems(): List<NameAndIds> {
        return itemList?.filter { selectedIds.contains(it.id.toString()) } ?: emptyList()
    }

    fun updateList(newList: List<NameAndIds>) {
        this.itemList = newList
        notifyDataSetChanged()
    }

    class DataViewHolder(
        itemView: View,
        private val context: Context,
        private val tileSlotOf: ((NameAndIds) -> Int)? = null
    ) :
        RecyclerView.ViewHolder(itemView) {

        private val lblName: TextView = itemView.findViewById(R.id.lblName)
        private val lblRegNo: TextView = itemView.findViewById(R.id.lblRegNo)
        private val lblFirstLetter: TextView = itemView.findViewById(R.id.lblFirstLetter)
        private val fytFirstLetter: RelativeLayout = itemView.findViewById(R.id.fytFirstLetter)
        val cbSelect: CheckBox = itemView.findViewById(R.id.cbSelect)
        private val lytName: View? = itemView.findViewById(R.id.lytName)

        @SuppressLint("UseCompatLoadingForDrawables")
        fun bind(
            data: NameAndIds,
            position: Int,
            isExpanded: Boolean,
            listener: SpecificStudentSelectClickListener,
            selectedIds: MutableSet<String>
        ) {
            lblName.text = data.name
            lblRegNo.text = data.admission_no
            lblFirstLetter.text = data.name.firstOrNull()?.uppercase() ?: "?"

            val backgrounds = arrayOf(
                R.drawable.bg_circle_1,
                R.drawable.bg_circle_2,
                R.drawable.bg_circle_3,
                R.drawable.bg_circle_4,
                R.drawable.bg_circle_5,
                R.drawable.bg_circle_6,
                R.drawable.bg_circle_7,
                R.drawable.bg_circle_8
            )
            val tile = tileSlotOf != null
            if (tile) {
                val (fg, bg) = TpPalette.avatarAt(context, tileSlotOf!!(data))
                fytFirstLetter.background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(bg)
                }
                lblFirstLetter.setTextColor(fg)
            } else {
                fytFirstLetter.setBackgroundResource(backgrounds[position % backgrounds.size])
            }

            cbSelect.setOnCheckedChangeListener(null) // Avoid unwanted callbacks
            cbSelect.isChecked = selectedIds.contains(data.id.toString())
            // tile: the whole tile toggles; "activated" draws the selected ring + filled check
            if (tile) {
                lytName?.isActivated = cbSelect.isChecked
                lytName?.setOnClickListener { cbSelect.toggle() }
            }
            cbSelect.setOnCheckedChangeListener { _, isChecked ->
                if (tile) lytName?.isActivated = isChecked
                if (isChecked) {
                    selectedIds.add(data.id.toString())
                    listener.onIdCheck(data)
                } else {
                    selectedIds.remove(data.id.toString())
                    listener.onIdUnchecked(data)
                }
            }
        }
    }

    class ShimmerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val shimmerLayout: ShimmerFrameLayout =
            itemView.findViewById(R.id.shimmer_view_container)

        init {
            shimmerLayout?.startShimmer()
        }
    }
}


