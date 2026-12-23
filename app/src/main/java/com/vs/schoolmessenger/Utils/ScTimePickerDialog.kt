package com.vs.schoolmessenger.Utils

import android.content.Context
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.vs.schoolmessenger.R
import java.util.Locale

/**
 * The app's time picker: a school wall clock, 12-hour with AM / PM. Used like Android's TimePickerDialog; hours go
 * in and out as 0..23.
 */
class ScTimePickerDialog(
    context: Context,
    private val onTimeSet: (picker: Any?, hour: Int, minute: Int) -> Unit,
    hour: Int, minute: Int
) : ScPickerSheet(context) {

    // mod: some screens open it on "from time + 40 minutes", which can pass midnight
    private var pm = hour.mod(24) >= 12
    private val clock: ScClockFace
    private val lblHour: TextView
    private val lblMinute: TextView
    private val lblAm: TextView
    private val lblPm: TextView

    init {
        hideHeading()
        val body = layoutInflater.inflate(R.layout.sc_time_picker, null)
        setBody(body)
        clock = body.findViewById(R.id.clkFace)
        lblHour = body.findViewById(R.id.lblClockHour)
        lblMinute = body.findViewById(R.id.lblClockMinute)
        lblAm = body.findViewById(R.id.lblClockAm)
        lblPm = body.findViewById(R.id.lblClockPm)

        clock.hour = hour.mod(12)
        clock.minute = minute.mod(60)
        clock.onChange = { render() }
        lblHour.setOnClickListener { clock.settingHour = true }
        lblMinute.setOnClickListener { clock.settingHour = false }
        lblAm.setOnClickListener { pm = false; render() }
        lblPm.setOnClickListener { pm = true; render() }
        render()
    }

    private fun render() {
        lblHour.text = String.format(Locale.ENGLISH, "%d", if (clock.hour == 0) 12 else clock.hour)
        lblMinute.text = String.format(Locale.ENGLISH, "%02d", clock.minute)
        lblHour.contentDescription = "${context.getString(R.string.sc_picker_hour)} ${lblHour.text}"
        lblMinute.contentDescription = "${context.getString(R.string.sc_picker_minute)} ${lblMinute.text}"
        box(lblHour, clock.settingHour)
        box(lblMinute, !clock.settingHour)
        half(lblAm, !pm)
        half(lblPm, pm)
    }

    private fun box(view: TextView, on: Boolean) {
        view.isSelected = on
        view.setBackgroundResource(if (on) R.drawable.sc_picker_box_on else R.drawable.sc_picker_box)
        view.setTextColor(ContextCompat.getColor(context, if (on) R.color.sc_primary_strong else R.color.sc_ink))
    }

    private fun half(view: TextView, on: Boolean) {
        view.isSelected = on
        view.setBackgroundResource(if (on) R.drawable.sc_picker_on else 0)
        view.setTextColor(ContextCompat.getColor(context, if (on) R.color.white else R.color.sc_ink_secondary))
    }

    override fun onOk() = onTimeSet(null, clock.hour + if (pm) 12 else 0, clock.minute)
}
