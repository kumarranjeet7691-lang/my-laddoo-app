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
import java.util.Calendar

class DailyNewsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        showDailyNotification(context)
        // Re-schedule for tomorrow 07:00 AM
        scheduleDailyReminder(context, 7, 0)
    }

    companion object {
        const val CHANNEL_ID = "my_laddoo_daily_updates"
        private const val NOTIF_ID = 7001
        private const val REQ_CODE = 7002

        private val messages = listOf(
            "Aaj ka The Hindu, Indian Express & PIB News ready hai + naye SSC/UPSC questions update ho gaye!",
            "Good morning! Daily Newspaper aur SSC CGL/PYQ quiz solve karne ka time ho gaya!",
            "Daily Current Affairs & fresh Govt Exam questions aa gaye hain — My Laddoo kholo aur streak banao!",
            "Har din ki tayari hi officer banati hai! Aaj ka newspaper aur 5 GK questions abhi check karo."
        )

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Daily News & SSC Updates",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "Daily morning newspaper alerts, current affairs, and updated SSC/UPSC questions"
                }
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.createNotificationChannel(channel)
            }
        }

        fun showDailyNotification(context: Context) {
            ensureChannel(context)
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingOpen = PendingIntent.getActivity(
                context,
                REQ_CODE,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val dayIdx = Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % messages.size
            val body = messages[dayIdx]

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("My Laddoo • Daily News & SSC Quiz")
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setContentIntent(pendingOpen)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()

            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            runCatching { nm.notify(NOTIF_ID, notification) }
        }

        fun scheduleDailyReminder(context: Context, hour: Int = 7, minute: Int = 0) {
            ensureChannel(context)
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, DailyNewsReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                REQ_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }

            am.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pi
            )
        }

        fun cancelDailyReminder(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val intent = Intent(context, DailyNewsReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                REQ_CODE,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.cancel(pi)
        }
    }
}
