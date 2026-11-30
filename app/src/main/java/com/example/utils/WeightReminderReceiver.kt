package com.example.utils

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Receives scheduled biweekly weight check-in alarms, posts a high-priority notification,
 * and schedules a gentle daily follow-up until the user records their weight.
 */
class WeightReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val manager = BiweeklyWeightReminderManager(context)
        val schedule = manager.schedule.value
        if (!schedule.enabled) return

        val todayKey = JalaliCalendar.getTodayDateKey()
        if (schedule.nextDueDateKey.isBlank() || todayKey >= schedule.nextDueDateKey) {
            manager.showReminderNotificationNow(isTest = false)
            // Keep reminding once daily at 09:00 until the user opens the app and logs weight
            manager.scheduleFollowUpTomorrow()
        } else {
            manager.rescheduleFromPrefs()
        }
    }
}

/**
 * Restores the biweekly weigh-in AlarmManager schedule after device reboot or app update.
 */
class WeightReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            BiweeklyWeightReminderManager(context).rescheduleFromPrefs()
        }
    }
}
