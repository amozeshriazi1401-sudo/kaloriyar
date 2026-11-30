package com.example.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AutoStepState(
    val hasHardwareSensor: Boolean = false,
    val sensorTypeName: String = "",
    val hasPermission: Boolean = false,
    val isEnabled: Boolean = true,
    val isListening: Boolean = false,
    val todaySteps: Int = 0,
    val dateKey: String = JalaliCalendar.getTodayDateKey()
)

/**
 * Real Android hardware step counter backed by Sensor.TYPE_STEP_COUNTER (primary, low-power,
 * persists across screen-off like Samsung Health) with automatic fallback to Sensor.TYPE_STEP_DETECTOR.
 * Handles midnight date rollover and mid-day device reboot seamlessly via SharedPreferences.
 */
class AutoStepCounterManager(
    private val context: Context,
    private val onTodayStepsUpdated: (dateKey: String, steps: Int) -> Unit
) : SensorEventListener {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val stepCounterSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val stepDetectorSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
    private val activeSensor: Sensor? = stepCounterSensor ?: stepDetectorSensor

    private var registered = false

    private val _state = MutableStateFlow(readInitialState())
    val state: StateFlow<AutoStepState> = _state.asStateFlow()

    private fun readInitialState(): AutoStepState {
        val todayKey = JalaliCalendar.getTodayDateKey()
        val storedDate = prefs.getString(KEY_STEP_DATE, null)
        val savedSteps = if (storedDate == todayKey) prefs.getInt(KEY_TODAY_STEPS, 0) else 0
        if (storedDate != todayKey) {
            prefs.edit()
                .putString(KEY_STEP_DATE, todayKey)
                .putInt(KEY_TODAY_STEPS, 0)
                .putInt(KEY_PRE_REBOOT_STEPS, 0)
                .remove(KEY_BASELINE_RAW)
                .apply()
        }
        val sensorLabel = when {
            stepCounterSensor != null -> stepCounterSensor.name ?: "Hardware Step Counter"
            stepDetectorSensor != null -> stepDetectorSensor.name ?: "Hardware Step Detector"
            else -> ""
        }
        return AutoStepState(
            hasHardwareSensor = activeSensor != null,
            sensorTypeName = sensorLabel,
            hasPermission = isPermissionGranted(),
            isEnabled = prefs.getBoolean(KEY_AUTO_ENABLED, true),
            isListening = false,
            todaySteps = savedSteps,
            dateKey = todayKey
        )
    }

    fun needsRuntimePermission(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

    fun isPermissionGranted(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACTIVITY_RECOGNITION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun refreshPermissionAndStart() {
        val granted = isPermissionGranted()
        _state.value = _state.value.copy(hasPermission = granted)
        if (granted && _state.value.isEnabled && activeSensor != null) {
            startListening()
        } else {
            stopListening()
        }
    }

    fun setEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_ENABLED, enabled).apply()
        _state.value = _state.value.copy(isEnabled = enabled)
        if (enabled && isPermissionGranted() && activeSensor != null) {
            startListening()
        } else {
            stopListening()
        }
    }

    fun startListening() {
        if (registered || activeSensor == null || !isPermissionGranted() || !_state.value.isEnabled) return
        val ok = sensorManager?.registerListener(this, activeSensor, SensorManager.SENSOR_DELAY_UI) == true
        registered = ok
        _state.value = _state.value.copy(isListening = ok, hasPermission = true)
    }

    fun stopListening() {
        if (registered) {
            sensorManager?.unregisterListener(this)
            registered = false
        }
        _state.value = _state.value.copy(isListening = false)
    }

    fun resetStoredCounters() {
        val todayKey = JalaliCalendar.getTodayDateKey()
        prefs.edit()
            .putString(KEY_STEP_DATE, todayKey)
            .putInt(KEY_TODAY_STEPS, 0)
            .putInt(KEY_PRE_REBOOT_STEPS, 0)
            .remove(KEY_BASELINE_RAW)
            .apply()
        _state.value = _state.value.copy(todaySteps = 0, dateKey = todayKey)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        val todayKey = JalaliCalendar.getTodayDateKey()
        val storedDate = prefs.getString(KEY_STEP_DATE, null)

        val newTodaySteps: Int = when (event.sensor.type) {
            Sensor.TYPE_STEP_COUNTER -> {
                val raw = event.values.firstOrNull()?.toInt() ?: return
                if (storedDate != todayKey || !prefs.contains(KEY_BASELINE_RAW)) {
                    // New day or very first hardware reading: set baseline to current cumulative count
                    prefs.edit()
                        .putString(KEY_STEP_DATE, todayKey)
                        .putInt(KEY_BASELINE_RAW, raw)
                        .putInt(KEY_PRE_REBOOT_STEPS, 0)
                        .putInt(KEY_TODAY_STEPS, 0)
                        .apply()
                    0
                } else {
                    var baseline = prefs.getInt(KEY_BASELINE_RAW, raw)
                    var preReboot = prefs.getInt(KEY_PRE_REBOOT_STEPS, 0)
                    val prevToday = prefs.getInt(KEY_TODAY_STEPS, 0)
                    if (raw < baseline) {
                        // Phone rebooted mid-day; preserve steps counted before reboot
                        preReboot = prevToday
                        baseline = raw
                        prefs.edit()
                            .putInt(KEY_PRE_REBOOT_STEPS, preReboot)
                            .putInt(KEY_BASELINE_RAW, baseline)
                            .apply()
                    }
                    val total = (preReboot + (raw - baseline).coerceAtLeast(0)).coerceAtLeast(0)
                    prefs.edit().putInt(KEY_TODAY_STEPS, total).apply()
                    total
                }
            }

            Sensor.TYPE_STEP_DETECTOR -> {
                val baseToday = if (storedDate == todayKey) prefs.getInt(KEY_TODAY_STEPS, 0) else 0
                val total = baseToday + event.values.size.coerceAtLeast(1)
                prefs.edit()
                    .putString(KEY_STEP_DATE, todayKey)
                    .putInt(KEY_TODAY_STEPS, total)
                    .apply()
                total
            }

            else -> return
        }

        val prev = _state.value
        _state.value = prev.copy(todaySteps = newTodaySteps, dateKey = todayKey)
        if (newTodaySteps != prev.todaySteps || todayKey != prev.dateKey) {
            onTodayStepsUpdated(todayKey, newTodaySteps)
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not required for step counting
    }

    companion object {
        private const val PREFS_NAME = "kaloriyar_prefs"
        private const val KEY_STEP_DATE = "auto_step_date_key"
        private const val KEY_BASELINE_RAW = "auto_step_baseline_raw"
        private const val KEY_PRE_REBOOT_STEPS = "auto_step_pre_reboot"
        private const val KEY_TODAY_STEPS = "auto_step_today_total"
        private const val KEY_AUTO_ENABLED = "auto_step_enabled"
    }
}
