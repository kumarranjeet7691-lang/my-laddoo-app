package com.nova.aiassistant.health

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Tracks real daily steps using Android's hardware TYPE_STEP_COUNTER sensor.
 * Stores a daily baseline in SharedPreferences so steps persist across app restarts.
 */
class StepSensorManager(
    context: Context,
    private val onStepsUpdated: (Int) -> Unit
) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val stepSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val prefs = context.getSharedPreferences("laddoo_health_prefs", Context.MODE_PRIVATE)

    val isAvailable: Boolean
        get() = stepSensor != null

    fun start() {
        stepSensor?.let {
            sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val rawTotal = event?.values?.firstOrNull()?.toInt() ?: return
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val savedDate = prefs.getString("sensor_date", "")
        var baseline = prefs.getInt("sensor_baseline", -1)

        if (savedDate != today || baseline < 0 || rawTotal < baseline) {
            baseline = rawTotal
            prefs.edit()
                .putString("sensor_date", today)
                .putInt("sensor_baseline", baseline)
                .apply()
        }

        val todaySensorSteps = (rawTotal - baseline).coerceAtLeast(0)
        val existingManual = prefs.getInt("steps_manual_bonus", 0)
        val combined = (todaySensorSteps + existingManual).coerceAtLeast(0)
        prefs.edit().putInt("steps_today", combined).apply()
        onStepsUpdated(combined)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
}
