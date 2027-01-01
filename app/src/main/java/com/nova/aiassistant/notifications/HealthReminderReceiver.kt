package com.nova.aiassistant.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.nova.aiassistant.MainActivity
import com.nova.aiassistant.R
import java.util.concurrent.TimeUnit

class HealthReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val type = intent?.getStringExtra(EXTRA_TYPE) ?: TYPE_WATER
        when (type) {
            TYPE_WATER -> showNotification(
                context = context,
                id = 8001,
                title = "My Laddoo • Water Time!",
                body = "1 glass paani pee lo! Study aur health dono ke liye hydration zaroori hai."
            )
            TYPE_PERIOD -> checkAndNotifyPeriod(context)
        }
    }

    companion object {
        const val CHANNEL_ID = "my_laddoo_health_alerts"
        const val EXTRA_TYPE = "reminder_type"
        const val TYPE_WATER = "water"
        const val TYPE_PERIOD = "period"
        private const val WATER_REQ = 8101
        private const val PERIOD_REQ = 8102

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Health, Water & Period Alerts",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Smart water reminders and private period cycle alerts"
                }
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.createNotificationChannel(channel)
            }
        }

        fun showNotification(context: Context, id: Int, title: String, body: String) {
            ensureChannel(context)
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingOpen = PendingIntent.getActivity(
                context,
                id,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val notif = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(pendingOpen)
                .build()
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            runCatching { nm.notify(id, notif) }
        }

        fun checkAndNotifyPeriod(context: Context, forceTest: Boolean = false) {
            val prefs = context.getSharedPreferences("laddoo_health_prefs", Context.MODE_PRIVATE)
            if (!forceTest && !prefs.getBoolean("period_reminder_enabled", true)) return
            val lastMs = prefs.getLong("last_period_ms", 0L)
            if (lastMs == 0L) {
                if (forceTest) {
                    showNotification(context, 8002, "My Laddoo • Cycle Reminder", "Health tab mein apni last period date log karo alerts pane ke liye.")
                }
                return
            }
            val cycleLength = prefs.getInt("cycle_length", 28).coerceIn(21, 40)
            val daysPassed = TimeUnit.MILLISECONDS.toDays(System.currentTimeMillis() - lastMs).toInt().coerceAtLeast(0)
            val daysLeft = (cycleLength - (daysPassed % cycleLength)).let { if (it == 0) cycleLength else it }
            if (forceTest || daysLeft in 1..2) {
                val msg = if (daysLeft <= 2) {
                    "Estimate: Aapka next period ~$daysLeft din mein aa sakta hai. Care & prep rakhna!"
                } else {
                    "Cycle Day ${(daysPassed % cycleLength) + 1} • Next period est. $daysLeft din mein."
                }
                showNotification(
                    context,
                    8002,
                    "My Laddoo • Private Health Reminder",
                    "A private health reminder is ready. Open My Laddoo's Health tab to view details."
                )
            }
        }

        fun scheduleWaterReminders(context: Context) {
            ensureChannel(context)
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, HealthReminderReceiver::class.java).apply {
                putExtra(EXTRA_TYPE, TYPE_WATER)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                WATER_REQ,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val twoHours = 2 * 60 * 60 * 1000L
            am.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                System.currentTimeMillis() + twoHours,
                twoHours,
                pi
            )
        }

        fun cancelWaterReminders(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, HealthReminderReceiver::class.java).apply {
                putExtra(EXTRA_TYPE, TYPE_WATER)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                WATER_REQ,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.cancel(pi)
        }

        /** Independent daily check so cycle alerts do not depend on water reminders. */
        fun schedulePeriodReminders(context: Context, hour: Int = 9, minute: Int = 0) {
            ensureChannel(context)
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, HealthReminderReceiver::class.java).apply {
                putExtra(EXTRA_TYPE, TYPE_PERIOD)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                PERIOD_REQ,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val nextCheck = java.util.Calendar.getInstance().apply {
                set(java.util.Calendar.HOUR_OF_DAY, hour)
                set(java.util.Calendar.MINUTE, minute)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) add(java.util.Calendar.DAY_OF_YEAR, 1)
            }
            am.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                nextCheck.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pi
            )
        }

        fun cancelPeriodReminders(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, HealthReminderReceiver::class.java).apply {
                putExtra(EXTRA_TYPE, TYPE_PERIOD)
            }
            val pi = PendingIntent.getBroadcast(
                context,
                PERIOD_REQ,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.cancel(pi)
        }
    }
}
