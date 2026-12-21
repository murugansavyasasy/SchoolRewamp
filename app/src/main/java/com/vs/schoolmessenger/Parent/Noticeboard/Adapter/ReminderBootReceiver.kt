package com.vs.schoolmessenger.Parent.Noticeboard.Adapter

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vs.schoolmessenger.Utils.ReminderScheduler

// Android clears alarms on reboot (and some devices on app update); schedule saved reminders again
class ReminderBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> ReminderScheduler.rescheduleAll(context)
        }
    }
}
