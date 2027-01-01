package com.nova.aiassistant.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * AlarmManager schedules are cleared by Android after a device reboot.
 * Restore only the reminder schedules the user has enabled.
 */
class ReminderBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        when (intent?.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                val examPrefs = context.getSharedPreferences("laddoo_exam_prefs", Context.MODE_PRIVATE)
                if (examPrefs.getBoolean("daily_notif_enabled", true)) {
                    DailyNewsReceiver.scheduleDailyReminder(context, 7, 0)
                }

                val healthPrefs = context.getSharedPreferences("laddoo_health_prefs", Context.MODE_PRIVATE)
                if (healthPrefs.getBoolean("water_reminder_enabled", true)) {
                    HealthReminderReceiver.scheduleWaterReminders(context)
                }
                if (healthPrefs.getBoolean("period_reminder_enabled", true)) {
                    HealthReminderReceiver.schedulePeriodReminders(context)
                }
            }
        }
    }
}
