package com.vs.schoolmessenger.School.AbsenteesMarking.AbsenteesMarkingAdapter

import android.content.Context
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.CheckBox
import android.widget.CompoundButton
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.Switch
import android.widget.TextView
import android.widget.ImageView
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.School.AbsenteesMarking.AbsenteesMarkingModel.GetAttendanceDetails.GetAttendanceStudentListData
import com.vs.schoolmessenger.School.AbsenteesMarking.AbsenteesSelectionListener
import com.vs.schoolmessenger.School.AbsenteesMarking.ODCustomSwitch
import com.vs.schoolmessenger.Utils.Constant
import com.vs.schoolmessenger.Utils.ShimmerUtil

/**
 * Roster student cards (attendance_student_list.xml, redesign). Each row edits only the current half of
 * att_status "FN/AN" ("SH" edits part [1], else part [0]) with the values P, A, OD and P~ (late), and reports every
 * change through [selectionListener] so the activity's counts and submit body stay as before.
 * Design behaviour: tap P -> present (keeps late), tap A -> absent (clears late), On Duty on -> OD, off -> present,
 * Late toggles P <-> P~ and is shown only while present; P/A is disabled while on duty.
 */
class AbsenteesMarkAdapter(
    private var itemList: MutableList<GetAttendanceStudentListData>? = mutableListOf(),
    private var isCurrentAttendanceType: String,
    private var context: Context,
    private var isLoading: Boolean,
    private val selectionListener: AbsenteesSelectionListener,
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
    private val TYPE_SHIMMER = 0
    private val TYPE_DATA = 1

    // Leave details opened by the user (by student id), so they stay open when the row is re-bound
    private val openLeaveIds = mutableSetOf<String>()

    override fun getItemViewType(position: Int): Int {
        return if (isLoading) TYPE_SHIMMER else TYPE_DATA
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        return if (viewType == TYPE_SHIMMER) {
            val shimmerView = ShimmerUtil.wrapWithShimmer(parent, R.layout.attendance_student_list)
            ShimmerViewHolder(shimmerView)
        } else {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.attendance_student_list, parent, false)
            DataViewHolder(view)
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        if (holder is DataViewHolder) {
            holder.bind(itemList!![position])
        }
    }

    override fun getItemCount(): Int {
        return if (isLoading) 20 // Show shimmer items while loading
        else itemList?.size ?: 0
    }

    // -------- current-half helpers (same rules as before) --------
    private fun currentHalfStatus(data: GetAttendanceStudentListData): String {
        val parts = data.att_status.split("/")
        return when (isCurrentAttendanceType) {
            "SH" -> parts.getOrNull(1) ?: "P" // second half
            else -> parts.getOrNull(0) ?: "P" // first half or full day
        }
    }

    private fun setCurrentHalfStatus(data: GetAttendanceStudentListData, newValue: String) {
        val parts = data.att_status.split("/")
        val first = parts.getOrNull(0) ?: "P"
        val second = parts.getOrNull(1) ?: "P"
        data.att_status = when (isCurrentAttendanceType) {
            "SH" -> "$first/$newValue"
            else -> "$newValue/$second"
        }
    }

    /** Applies a status to one student, redraws its card and tells the activity (counts, mark-all box). */
    private fun changeStatus(data: GetAttendanceStudentListData, newValue: String) {
        setCurrentHalfStatus(data, newValue)
        val position = itemList?.indexOfFirst { it.id == data.id } ?: -1
        if (position != -1) notifyItemChanged(position)
        selectionListener.onSelectionChanged(itemList ?: emptyList())
    }

    inner class DataViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val lnrCard: LinearLayout = itemView.findViewById(R.id.lnrCard)
        private val lblInitials: TextView = itemView.findViewById(R.id.lblInitials)
        private val lblName: TextView = itemView.findViewById(R.id.lblName)
        private val lblAdmisNo: TextView = itemView.findViewById(R.id.lblAdmissionNoValue)
        private val lnrPA: LinearLayout = itemView.findViewById(R.id.lnrPA)
        private val lnrPresent: View = itemView.findViewById(R.id.lnrPresent)
        private val lnrAbsent: View = itemView.findViewById(R.id.lnrAbsent)
        private val btnPresent: TextView = itemView.findViewById(R.id.btnPresent)
        private val btnAbsent: TextView = itemView.findViewById(R.id.btnAbsent)
        private val lnrLeaveApplied: LinearLayout = itemView.findViewById(R.id.lnrLeaveApplied)
        private val imgLeaveCaret: ImageView = itemView.findViewById(R.id.imgLeaveCaret)
        private val lnrLeaveDetails: LinearLayout = itemView.findViewById(R.id.lnrLeaveDetails)
        private val lblFromCal: TextView = itemView.findViewById(R.id.lblFromCal)
        private val lblToCall: TextView = itemView.findViewById(R.id.lblToCall)
        private val lblReason: TextView = itemView.findViewById(R.id.lblReason)
        private val viewDivider: View = itemView.findViewById(R.id.viewDivider)
        private val lnrOdToggle: LinearLayout = itemView.findViewById(R.id.lnrOdToggle)
        private val switchOD: ODCustomSwitch = itemView.findViewById(R.id.switchOD)
        private val cbLaterComer: CheckBox = itemView.findViewById<CheckBox>(R.id.cbLaterComer).apply {
            // the theme tints checkbox buttons; the design drawable carries its own colours
            buttonTintList = null
        }
        private val lnrAutoCall: LinearLayout = itemView.findViewById(R.id.lnrAutoCall)

        fun bind(data: GetAttendanceStudentListData) {
            val name = data.name.orEmpty()

            // name and initials (no photo in the API)
            lblName.text = name
            lblInitials.text = initialsOf(name)

            // "Admn No:<admission_no> · Roll No:<roll_no>" (each part only when sent)
            val admission = data.admission_no.orEmpty()
            val roll = data.roll_no.orEmpty()
            lblAdmisNo.text = when {
                admission.isNotEmpty() && roll.isNotEmpty() ->
                    context.getString(R.string.sc_atr_admn_roll, admission, roll)
                admission.isNotEmpty() -> context.getString(R.string.sc_atr_admn_no, admission)
                roll.isNotEmpty() -> context.getString(R.string.sc_atr_roll_no, roll)
                else -> ""
            }
            lblAdmisNo.isVisible = lblAdmisNo.text.isNotEmpty()

            bindLeave(data)

            val status = currentHalfStatus(data)
            val isOd = status == "OD"
            val isAbsent = status == "A"
            val isPresent = !isOd && !isAbsent // P or P~ (late)
            val isLate = status == "P~"

            // card, divider and avatar colours per status
            lnrCard.setBackgroundResource(
                when {
                    isAbsent -> R.drawable.sc_atr_card_absent
                    isOd -> R.drawable.sc_atr_card_od
                    else -> R.drawable.sc_atr_card_normal
                }
            )
            viewDivider.setBackgroundColor(
                ContextCompat.getColor(
                    context, when {
                        isAbsent -> R.color.sc_atr_card_absent_line
                        isOd -> R.color.sc_atr_card_od_line
                        else -> R.color.sc_tile_stroke
                    }
                )
            )
            ViewCompat.setBackgroundTintList(
                lblInitials, when {
                    isAbsent -> ColorStateList.valueOf(ContextCompat.getColor(context, R.color.sc_atr_avatar_absent))
                    isOd -> ColorStateList.valueOf(ContextCompat.getColor(context, R.color.sc_whats_new_bg))
                    else -> ContextCompat.getColorStateList(context, R.color.sc_primary_soft)
                }
            )
            lblInitials.setTextColor(
                ContextCompat.getColor(
                    context, when {
                        isAbsent -> R.color.sc_danger
                        isOd -> R.color.sc_emergency_icon
                        else -> R.color.sc_primary_strong
                    }
                )
            )

            // P / A segmented control (disabled, 40% while on duty)
            btnPresent.setBackgroundResource(if (isPresent) R.drawable.sc_atr_seg_present_on else 0)
            btnPresent.setTextColor(
                ContextCompat.getColor(context, if (isPresent) R.color.white else R.color.sc_ink_secondary)
            )
            btnAbsent.setBackgroundResource(if (isAbsent) R.drawable.sc_atr_seg_absent_on else 0)
            btnAbsent.setTextColor(
                ContextCompat.getColor(context, if (isAbsent) R.color.white else R.color.sc_ink_secondary)
            )
            lnrPA.alpha = if (isOd) 0.4f else 1f
            lnrPresent.isEnabled = !isOd
            lnrAbsent.isEnabled = !isOd
            lnrPresent.contentDescription = context.getString(R.string.sc_atr_present_for, name)
            lnrAbsent.contentDescription = context.getString(R.string.sc_atr_absent_for, name)
            setA11yState(lnrPresent, RadioButton::class.java.name, isPresent)
            setA11yState(lnrAbsent, RadioButton::class.java.name, isAbsent)

            lnrPresent.setOnClickListener {
                // present from absent; a late (P~) student stays late
                if (currentHalfStatus(data) == "A") changeStatus(data, "P")
            }
            lnrAbsent.setOnClickListener {
                // absent clears late
                if (currentHalfStatus(data) != "A") changeStatus(data, "A")
            }

            // On Duty switch: on -> OD (clears late), off -> present
            switchOD.setChecked(isOd)
            setA11yState(lnrOdToggle, Switch::class.java.name, isOd)
            switchOD.setOnCheckedChangeListener { isChecked ->
                changeStatus(data, if (isChecked) "OD" else "P")
            }
            lnrOdToggle.setOnClickListener { switchOD.toggle() }

            // Late (only while present) or the absent call note
            cbLaterComer.setOnCheckedChangeListener(null)
            cbLaterComer.isChecked = isLate
            cbLaterComer.isVisible = isPresent
            lnrAutoCall.isVisible = isAbsent
            cbLaterComer.setOnCheckedChangeListener(CompoundButton.OnCheckedChangeListener { _, isChecked ->
                changeStatus(data, if (isChecked) "P~" else "P")
            })
        }

        private fun bindLeave(data: GetAttendanceStudentListData) {
            if (data.is_leave_approved) {
                lblReason.text = data.reason
                lblFromCal.text = Constant.convertToReadableDate1(data.leave_from ?: "")
                lblToCall.text = Constant.convertToReadableDate1(data.leave_to ?: "")
                lnrLeaveApplied.visibility = View.VISIBLE
                val open = openLeaveIds.contains(data.id)
                lnrLeaveDetails.isVisible = open
                imgLeaveCaret.rotation = if (open) 180f else 0f
                lnrLeaveApplied.setOnClickListener {
                    if (!openLeaveIds.add(data.id)) openLeaveIds.remove(data.id)
                    val nowOpen = openLeaveIds.contains(data.id)
                    lnrLeaveDetails.isVisible = nowOpen
                    imgLeaveCaret.rotation = if (nowOpen) 180f else 0f
                }
            } else {
                lnrLeaveApplied.visibility = View.GONE
                lnrLeaveDetails.visibility = View.GONE
                lnrLeaveApplied.setOnClickListener(null)
            }
        }
    }

    /** Radio / switch semantics for TalkBack on the custom P, A and On Duty controls. */
    private fun setA11yState(view: View, className: String, checked: Boolean) {
        view.accessibilityDelegate = object : View.AccessibilityDelegate() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfo) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.className = className
                info.isCheckable = true
                info.isChecked = checked
            }
        }
    }

    /** Initials from the name: first letters of the first two words, else its first two letters. */
    private fun initialsOf(name: String): String {
        val words = name.trim().split("\\s+".toRegex()).filter { it.isNotEmpty() }
        val initials = if (words.size >= 2) {
            "${words[0].first()}${words[1].first()}"
        } else {
            words.firstOrNull()?.take(2).orEmpty()
        }
        return initials.uppercase()
    }

    fun setAllAbsent(enable: Boolean, isCurrentAttendanceType: String) {
        itemList?.forEachIndexed { index, data ->
            val parts = data.att_status.split("/")
            val first = parts.getOrNull(0) ?: "P"
            val second = parts.getOrNull(1) ?: "P"

            val newValue = if (enable) "A" else "P"

            // Decide which half to update based on session type
            val updatedStatus = when (isCurrentAttendanceType) {
                "SH" -> "$first/$newValue" // Update second half
                else -> "$newValue/$second" // Update first half (FH/F)
            }

            data.att_status = updatedStatus
            itemList?.set(index, data)
        }

        notifyDataSetChanged()
        selectionListener.onSelectionChanged(itemList ?: emptyList())
    }


    fun updateData(newList: List<GetAttendanceStudentListData>) {
        itemList = newList.toMutableList()
        notifyDataSetChanged()
    }

    /**
     * Confirm sheet "Remove": the student goes back to present for the current half (absent -> present,
     * late -> present, on duty -> present), as unselectStudents did. Works on the shared student objects, so it
     * also applies when the roster is filtered by search.
     */
    fun unselectStudents(dataList: List<GetAttendanceStudentListData>) {
        dataList.forEach { student ->
            setCurrentHalfStatus(student, "P")
            val position = itemList?.indexOfFirst { it.id == student.id } ?: -1
            if (position != -1) notifyItemChanged(position)
        }
        selectionListener.onSelectionChanged(itemList ?: emptyList())
    }


    class ShimmerViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        fun startShimmer() {
            ShimmerUtil.startShimmer(itemView)
        }
    }
}
