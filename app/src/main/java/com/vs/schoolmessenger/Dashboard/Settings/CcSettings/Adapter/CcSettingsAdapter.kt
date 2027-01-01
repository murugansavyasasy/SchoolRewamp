package com.vs.schoolmessenger.Dashboard.Settings.CcSettings.Adapter

import android.content.res.ColorStateList
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Switch
import androidx.core.content.ContextCompat
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.recyclerview.widget.RecyclerView
import com.vs.schoolmessenger.Dashboard.Settings.CcSettings.Listener.CcSettingsClickListener
import com.vs.schoolmessenger.Dashboard.Settings.CcSettings.Model.CcSettingRow
import com.vs.schoolmessenger.Dashboard.Settings.CcSettings.Model.CcSettingStatus
import com.vs.schoolmessenger.R
import com.vs.schoolmessenger.databinding.ItemCcSettingBinding

class CcSettingsAdapter(
    private val rows: List<CcSettingRow>,
    private val listener: CcSettingsClickListener
) : RecyclerView.Adapter<CcSettingsAdapter.ViewHolder>() {

    class ViewHolder(val binding: ItemCcSettingBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val holder = ViewHolder(
            ItemCcSettingBinding.inflate(LayoutInflater.from(parent.context), parent, false)
        )
        holder.binding.lytCcSwitch.setOnClickListener {
            val position = holder.bindingAdapterPosition
            if (position != RecyclerView.NO_POSITION) listener.onCcSwitchClicked(rows[position])
        }
        return holder
    }

    override fun getItemCount(): Int = rows.size

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val row = rows[position]
        val b = holder.binding
        val context = b.root.context
        val saving = row.status == CcSettingStatus.SAVING

        b.viewCcRowDivider.visibility = if (position == 0) View.GONE else View.VISIBLE
        b.lblCcSchool.text = row.staff.school_name

        // Note: "name · role" / Saving… / API success or failure message
        when (row.status) {
            CcSettingStatus.SAVING -> {
                b.lblCcNote.setText(R.string.cc_saving)
                b.lblCcNote.setTextColor(ContextCompat.getColor(context, R.color.cc_text_muted))
            }

            CcSettingStatus.SUCCESS -> {
                b.lblCcNote.text = row.message
                b.lblCcNote.setTextColor(ContextCompat.getColor(context, R.color.cc_success))
            }

            CcSettingStatus.FAILED -> {
                b.lblCcNote.text = row.message
                b.lblCcNote.setTextColor(ContextCompat.getColor(context, R.color.cc_error))
            }

            CcSettingStatus.IDLE -> {
                b.lblCcNote.text = listOf(row.staff.name, row.staff.role)
                    .filter { !it.isNullOrBlank() }
                    .joinToString(" · ")
                b.lblCcNote.setTextColor(ContextCompat.getColor(context, R.color.cc_text_muted))
            }
        }
        b.lblCcNote.visibility = if (b.lblCcNote.text.isNullOrBlank()) View.GONE else View.VISIBLE

        // Switch: track colour, knob side (START / END follows RTL), dim + spinner while saving
        ViewCompat.setBackgroundTintList(
            b.lytCcTrack,
            ColorStateList.valueOf(
                ContextCompat.getColor(context, if (row.isOn) R.color.cc_track_on else R.color.cc_track_off)
            )
        )
        (b.lytCcKnob.layoutParams as FrameLayout.LayoutParams).let { params ->
            params.gravity = Gravity.CENTER_VERTICAL or (if (row.isOn) Gravity.END else Gravity.START)
            b.lytCcKnob.layoutParams = params
        }
        b.lytCcTrack.alpha = if (saving) 0.6f else 1f
        b.prgCcSaving.visibility = if (saving) View.VISIBLE else View.GONE

        // Accessibility: announce as a switch with its on / off state
        b.lytCcSwitch.contentDescription =
            context.getString(R.string.cc_switch_description, row.staff.school_name.orEmpty())
        ViewCompat.setAccessibilityDelegate(b.lytCcSwitch, object : AccessibilityDelegateCompat() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.className = Switch::class.java.name
                info.isCheckable = true
                info.isChecked = row.isOn
            }
        })
    }
}
