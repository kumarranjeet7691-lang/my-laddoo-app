package com.nova.aiassistant.study

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Calculates a consecutive-day study streak using yyyy-MM-dd local date keys. */
object StudyStreakCalculator {
    fun nextStreak(previousStreak: Int, lastCompletedDate: String, todayDate: String): Int {
        val safePrevious = previousStreak.coerceAtLeast(0)
        if (lastCompletedDate == todayDate) return safePrevious.coerceAtLeast(1)

        val format = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply {
            isLenient = false
        }
        val today = runCatching { format.parse(todayDate) }.getOrNull() ?: return 1
        val yesterday = Calendar.getInstance().apply {
            time = today
            add(Calendar.DAY_OF_YEAR, -1)
        }.time
        val yesterdayKey = format.format(yesterday)

        return if (lastCompletedDate == yesterdayKey) safePrevious + 1 else 1
    }
}
