package com.vs.schoolmessenger.School.PTM.Utils

import android.animation.Keyframe
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.app.Activity
import android.app.Dialog
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.animation.DecelerateInterpolator
import android.widget.BaseAdapter
import android.widget.LinearLayout
import android.widget.PopupWindow
import android.widget.TextView
import androidx.appcompat.widget.ListPopupWindow
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R

/** One date of the confirm summary; [slots] in time order, true = will be opened. */
data class PtmDaySummary(
    val date: String, val minutes: Int, val from: String, val to: String, val slots: List<Boolean>
)

/** PTM popups (approved PTM-Confirm / PTM-Success design) and the small dropdown used on the create form. */
object PtmPopups {

    private const val MAX_DAYS = 3
    private const val MAX_DOTS = 12

    fun dialog(activity: Activity, layout: Int): Pair<Dialog, View> {
        val dialog = Dialog(activity).apply { requestWindowFeature(Window.FEATURE_NO_TITLE) }
        val view = LayoutInflater.from(activity).inflate(layout, null)
        dialog.setContentView(view)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setDimAmount(0.56f)
        }
        return dialog to view
    }

    fun confirm(
        activity: Activity, title: String, text: String,
        days: List<PtmDaySummary> = emptyList(), onYes: () -> Unit
    ) {
        val (dialog, v) = dialog(activity, R.layout.ptm_confirm_popup)
        v.findViewById<TextView>(R.id.lblConfirmTitle).text = title
        v.findViewById<TextView>(R.id.lblConfirmText).text = text
        fillDays(activity, v.findViewById(R.id.lnrSummary), days)
        v.findViewById<View>(R.id.btnConfirmNo).setOnClickListener { dialog.dismiss() }
        v.findViewById<View>(R.id.btnConfirmYes).setOnClickListener {
            dialog.dismiss()
            onYes()
        }
        dialog.show()
    }

    /** A message with OK only. */
    fun message(activity: Activity, title: String, text: String) {
        val (dialog, v) = dialog(activity, R.layout.ptm_confirm_popup)
        v.findViewById<TextView>(R.id.lblConfirmTitle).text = title
        v.findViewById<TextView>(R.id.lblConfirmText).apply {
            this.text = text
            visibility = if (text.isBlank()) View.GONE else View.VISIBLE
        }
        v.findViewById<View>(R.id.lnrSummary).visibility = View.GONE
        v.findViewById<View>(R.id.btnConfirmNo).visibility = View.GONE
        v.findViewById<TextView>(R.id.btnConfirmYes).apply {
            (layoutParams as LinearLayout.LayoutParams).marginStart = 0
            setText(R.string.sc_pt_ok)
            setOnClickListener { dialog.dismiss() }
        }
        dialog.show()
    }

    private fun fillDays(activity: Activity, box: LinearLayout, days: List<PtmDaySummary>) {
        box.visibility = if (days.isEmpty()) View.GONE else View.VISIBLE
        days.take(MAX_DAYS).forEachIndexed { i, day ->
            val row = LayoutInflater.from(activity).inflate(R.layout.ptm_confirm_day, box, false)
            if (i > 0) (row.layoutParams as LinearLayout.LayoutParams).topMargin =
                activity.resources.getDimensionPixelSize(R.dimen.sixteen)
            row.findViewById<TextView>(R.id.lblDayDate).text = day.date
            row.findViewById<TextView>(R.id.lblDayMins).text = activity.getString(R.string.sc_pt_mins, day.minutes)
            row.findViewById<TextView>(R.id.lblDayFrom).text = day.from
            row.findViewById<TextView>(R.id.lblDayTo).text = day.to
            row.findViewById<PtmSlotBar>(R.id.vwDaySlots).setSlots(day.slots)
            box.addView(row)
        }
        if (days.size > MAX_DAYS) box.addView(TextView(activity).apply {
            text = activity.resources.getString(R.string.sc_pt_more_dates, days.size - MAX_DAYS)
            setTextColor(ContextCompat.getColor(activity, R.color.sc_primary_strong))
            typeface = androidx.core.content.res.ResourcesCompat.getFont(activity, R.font.anek_latin_bold)
            textSize = 14f
            setPadding(0, resources.getDimensionPixelSize(R.dimen.ten), 0, 0)
        })
    }

    /** @param message the create API's message; [slots] = how many slots were opened (dots on the sign). */
    fun success(activity: Activity, message: String, slots: Int, onOk: () -> Unit) {
        val (dialog, v) = dialog(activity, R.layout.ptm_success_popup)
        dialog.setCancelable(false)
        v.findViewById<TextView>(R.id.lblSuccessText).text = message
        val dots = v.findViewById<LinearLayout>(R.id.lnrSignDots)
        val size = activity.resources.getDimensionPixelSize(R.dimen.five)
        repeat(minOf(slots, MAX_DOTS)) {
            dots.addView(View(activity).apply {
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    marginStart = size / 4
                    marginEnd = size / 4
                }
                setBackgroundResource(R.drawable.sc_pt_dot)
                alpha = 0.75f
            })
        }
        v.findViewById<View>(R.id.btnSuccessOk).setOnClickListener {
            dialog.dismiss()
            onOk()
        }
        dialog.show()

        // the sign swings from its pin and settles; follows the phone's animation setting
        val sign = v.findViewById<View>(R.id.lnrSign)
        sign.post {
            sign.pivotX = sign.width / 2f
            sign.pivotY = 0f
            val swing = PropertyValuesHolder.ofKeyframe(
                View.ROTATION, Keyframe.ofFloat(0f, -16f), Keyframe.ofFloat(.3f, 10f), Keyframe.ofFloat(.55f, -6f),
                Keyframe.ofFloat(.75f, 3f), Keyframe.ofFloat(.9f, -1f), Keyframe.ofFloat(1f, 0f)
            )
            ObjectAnimator.ofPropertyValuesHolder(sign, swing).apply {
                duration = 1500
                interpolator = DecelerateInterpolator(1.2f)
                start()
            }
        }
    }

    /** Opens an options menu under [anchor] with their end edges in line (needs a real width, not wrap_content). */
    fun showUnder(popup: PopupWindow, anchor: View) {
        popup.contentView.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED)
        popup.width = popup.contentView.measuredWidth
        popup.showAsDropDown(anchor, 0, 0, Gravity.END)
    }

    /** Dropdown under [anchor] with a tick on the current choice. */
    fun menu(anchor: View, items: List<String>, selected: Int, onPick: (Int) -> Unit) {
        val res = anchor.resources
        ListPopupWindow(anchor.context).apply {
            anchorView = anchor
            isModal = true
            width = maxOf(anchor.width, res.getDimensionPixelSize(R.dimen.two_hundred))
            // Lines up with the end of the field; a narrow field at the start edge lines up with its start,
            // otherwise the menu would touch the screen edge
            val at = IntArray(2).also { anchor.getLocationInWindow(it) }
            val roomToStart = if (anchor.layoutDirection == View.LAYOUT_DIRECTION_RTL) anchor.rootView.width - at[0]
            else at[0] + anchor.width
            setDropDownGravity(if (roomToStart >= width) Gravity.END else Gravity.START)
            verticalOffset = res.getDimensionPixelSize(R.dimen.six)
            setBackgroundDrawable(ContextCompat.getDrawable(anchor.context, R.drawable.sc_pt_menu))
            setAdapter(object : BaseAdapter() {
                override fun getCount() = items.size
                override fun getItem(position: Int) = items[position]
                override fun getItemId(position: Int) = position.toLong()
                override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
                    val row = convertView ?: LayoutInflater.from(parent.context)
                        .inflate(R.layout.ptm_menu_item, parent, false)
                    val on = position == selected
                    row.findViewById<TextView>(R.id.lblMenuItem).apply {
                        text = items[position]
                        setTextColor(
                            ContextCompat.getColor(context, if (on) R.color.sc_primary_strong else R.color.sc_ink)
                        )
                    }
                    row.findViewById<View>(R.id.imgMenuTick).visibility = if (on) View.VISIBLE else View.INVISIBLE
                    return row
                }
            })
            setOnItemClickListener { _, _, position, _ ->
                dismiss()
                onPick(position)
            }
            show()
        }
    }
}
