package com.vs.schoolmessenger.Utils

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.vs.schoolmessenger.Parent.Noticeboard.Adapter.ReminderBroadcastReceiver

// Noticeboard reminders for both parent and staff screens.
// Reminders are stored so they can be scheduled again after a reboot (Android clears alarms).
object ReminderScheduler {

    private const val TAG = "ReminderScheduler"
    private const val PREFS = "noticeboard_reminders"
    private const val KEY_REMINDERS = "reminders"

    const val EXTRA_NOTICE_ID = "reminder_notice_id"
    const val EXTRA_TITLE = "reminder_title"

    data class Reminder(val noticeId: String, val title: String, val triggerTime: Long)

    fun schedule(context: Context, noticeId: String, title: String, triggerTime: Long) {
        val reminders = getReminders(context).filterNot { it.noticeId == noticeId } +
                Reminder(noticeId, title, triggerTime)
        saveReminders(context, reminders)
        setAlarm(context, Reminder(noticeId, title, triggerTime))
    }

    // Called by ReminderBroadcastReceiver once the reminder is shown
    fun remove(context: Context, noticeId: String) {
        saveReminders(context, getReminders(context).filterNot { it.noticeId == noticeId })
    }

    // Called after reboot / app update; reminders whose time passed while the phone was off fire now
    fun rescheduleAll(context: Context) {
        getReminders(context).forEach { setAlarm(context, it) }
    }

    private fun setAlarm(context: Context, reminder: Reminder) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderBroadcastReceiver::class.java).apply {
            putExtra(EXTRA_NOTICE_ID, reminder.noticeId)
            putExtra(EXTRA_TITLE, reminder.title)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminder.noticeId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val triggerTime = maxOf(reminder.triggerTime, System.currentTimeMillis())

        try {
            // Android 12+ needs the exact alarm permission (off by default on 13+);
            // without it use an inexact alarm, which can be a few minutes late in Doze
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent
                )
            }
        } catch (e: SecurityException) {
            Log.e(TAG, "Exact alarm not allowed, using inexact alarm", e)
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerTime, pendingIntent)
        }
    }

    private fun getReminders(context: Context): List<Reminder> {
        val json = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_REMINDERS, null) ?: return emptyList()
        return try {
            Gson().fromJson(json, object : TypeToken<List<Reminder>>() {}.type)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to read reminders", e)
            emptyList()
        }
    }

    private fun saveReminders(context: Context, reminders: List<Reminder>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_REMINDERS, Gson().toJson(reminders))
            .apply()
    }
}
