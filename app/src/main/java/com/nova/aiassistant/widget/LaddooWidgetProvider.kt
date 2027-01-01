package com.nova.aiassistant.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.nova.aiassistant.MainActivity
import com.nova.aiassistant.R

class LaddooWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val examPrefs = context.getSharedPreferences("laddoo_exam_prefs", Context.MODE_PRIVATE)
        val healthPrefs = context.getSharedPreferences("laddoo_health_prefs", Context.MODE_PRIVATE)
        val streak = examPrefs.getInt("streak", 0)
        val steps = healthPrefs.getInt("steps_today", 0)
        val water = healthPrefs.getInt("water_glasses", 0)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            9001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        for (id in appWidgetIds) {
            val views = RemoteViews(context.packageName, R.layout.widget_laddoo)
            views.setTextViewText(R.id.widget_stats, "🔥 ${streak}d  •  👟 $steps  •  💧 $water/8")
            views.setOnClickPendingIntent(R.id.widget_root, pi)
            views.setOnClickPendingIntent(R.id.widget_open_btn, pi)
            appWidgetManager.updateAppWidget(id, views)
        }
    }
}
