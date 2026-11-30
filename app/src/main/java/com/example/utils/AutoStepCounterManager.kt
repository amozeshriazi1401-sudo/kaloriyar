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
import kotlin.math.roundToInt

data class AutoStepSession(
    val startMillis: Long,
    val endMillis: Long,
    val steps: Int,
    val durationSeconds: Int,
    val movementType: MovementType
)

data class AutoStepState(
    val hasHardwareSensor: Boolean = false,
    val sensorTypeName: String = "",
    val hasPermission: Boolean = false,
    val isEnabled: Boolean = true,
    val isListening: Boolean = false,
    val todaySteps: Int = 0,
    val walkingSteps: Int = 0,
    val runningSteps: Int = 0,
    val activeDurationSeconds: Int = 0,
    val walkingDurationSeconds: Int = 0,
    val runningDurationSeconds: Int = 0,
    val currentMovementType: MovementType = MovementType.WALKING,
    val liveCadenceSpm: Int = 0,
    val sessions: List<AutoStepSession> = emptyList(),
    val dateKey: String = JalaliCalendar.getTodayDateKey()
) {
    val activeDurationMinutes: Int
        get() = if (activeDurationSeconds > 0) {
            (activeDurationSeconds / 60.0).roundToInt().coerceAtLeast(1)
        } else if (todaySteps > 0) {
            (todaySteps / 105.0).roundToInt().coerceAtLeast(1)
        } else 0
}

/**
 * Real Android hardware step counter backed by Sensor.TYPE_STEP_COUNTER (primary, low-power,
 * persists across screen-off like Samsung Health) with automatic fallback to Sensor.TYPE_STEP_DETECTOR.
 * Tracks active walking/running duration, live cadence-based Walk vs Run auto-detection,
 * and timed daily movement sessions persisted in SharedPreferences.
 */
class AutoStepCounterManager(
    private val context: Context,
    private val onTodayStepsUpdated: (AutoStepState) -> Unit
) : SensorEventListener {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
    private val stepCounterSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
    private val stepDetectorSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_STEP_DETECTOR)
    private val activeSensor: Sensor? = stepCounterSensor ?: stepDetectorSensor

    private var registered = false
    private var lastEventMillis: Long = 0L

    private val _state = MutableStateFlow(readInitialState())
    val state: StateFlow<AutoStepState> = _state.asStateFlow()

    private fun readInitialState(): AutoStepState {
        val todayKey = JalaliCalendar.getTodayDateKey()
        val storedDate = prefs.getString(KEY_STEP_DATE, null)
        if (storedDate != todayKey) {
            clearDailyPrefs(todayKey)
        }
        val savedSteps = if (storedDate == todayKey) prefs.getInt(KEY_TODAY_STEPS, 0) else 0
        val savedWalkSteps = if (storedDate == todayKey) prefs.getInt(KEY_WALK_STEPS, savedSteps) else 0
        val savedRunSteps = if (storedDate == todayKey) prefs.getInt(KEY_RUN_STEPS, 0) else 0
        val savedWalkSec = if (storedDate == todayKey) prefs.getInt(KEY_WALK_SECONDS, 0) else 0
        val savedRunSec = if (storedDate == todayKey) prefs.getInt(KEY_RUN_SECONDS, 0) else 0
        val savedSessions = if (storedDate == todayKey) decodeSessions(prefs.getString(KEY_SESSIONS, "")) else emptyList()
        lastEventMillis = if (storedDate == todayKey) prefs.getLong(KEY_LAST_EVENT_MS, 0L) else 0L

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
            walkingSteps = savedWalkSteps,
            runningSteps = savedRunSteps,
            activeDurationSeconds = savedWalkSec + savedRunSec,
            walkingDurationSeconds = savedWalkSec,
            runningDurationSeconds = savedRunSec,
            currentMovementType = savedSessions.lastOrNull()?.movementType ?: MovementType.WALKING,
            liveCadenceSpm = 0,
            sessions = savedSessions,
            dateKey = todayKey
        )
    }

    private fun clearDailyPrefs(todayKey: String) {
        prefs.edit()
            .putString(KEY_STEP_DATE, todayKey)
            .putInt(KEY_TODAY_STEPS, 0)
            .putInt(KEY_WALK_STEPS, 0)
            .putInt(KEY_RUN_STEPS, 0)
            .putInt(KEY_WALK_SECONDS, 0)
            .putInt(KEY_RUN_SECONDS, 0)
            .putLong(KEY_LAST_EVENT_MS, 0L)
            .putString(KEY_SESSIONS, "")
            .putInt(KEY_PRE_REBOOT_STEPS, 0)
            .remove(KEY_BASELINE_RAW)
            .apply()
        lastEventMillis = 0L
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
        clearDailyPrefs(todayKey)
        _state.value = _state.value.copy(
            todaySteps = 0,
            walkingSteps = 0,
            runningSteps = 0,
            activeDurationSeconds = 0,
            walkingDurationSeconds = 0,
            runningDurationSeconds = 0,
            currentMovementType = MovementType.WALKING,
            liveCadenceSpm = 0,
            sessions = emptyList(),
            dateKey = todayKey
        )
    }

    override fun onSensorChanged(event: SensorEvent?) {
        event ?: return
        val nowMillis = System.currentTimeMillis()
        val todayKey = JalaliCalendar.getTodayDateKey()
        val storedDate = prefs.getString(KEY_STEP_DATE, null)
        val isNewDay = storedDate != todayKey
        if (isNewDay) {
            clearDailyPrefs(todayKey)
        }

        val prevTodaySteps = if (isNewDay) 0 else prefs.getInt(KEY_TODAY_STEPS, 0)

        val newTodaySteps: Int = when (event.sensor.type) {
            Sensor.TYPE_STEP_COUNTER -> {
                val raw = event.values.firstOrNull()?.toInt() ?: return
                if (isNewDay || !prefs.contains(KEY_BASELINE_RAW)) {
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
                    if (raw < baseline) {
                        preReboot = prevTodaySteps
                        baseline = raw
                        prefs.edit()
                            .putInt(KEY_PRE_REBOOT_STEPS, preReboot)
                            .putInt(KEY_BASELINE_RAW, baseline)
                            .apply()
                    }
                    (preReboot + (raw - baseline).coerceAtLeast(0)).coerceAtLeast(0)
                }
            }

            Sensor.TYPE_STEP_DETECTOR -> {
                prevTodaySteps + event.values.size.coerceAtLeast(1)
            }

            else -> return
        }

        val deltaSteps = (newTodaySteps - prevTodaySteps).coerceAtLeast(0)
        if (deltaSteps == 0 && !isNewDay) return

        // Calculate active duration & detect Walking vs Running from real cadence
        val elapsedSec = if (lastEventMillis > 0L && nowMillis > lastEventMillis) {
            (nowMillis - lastEventMillis) / 1000.0
        } else 0.0

        val (addedSec, detectedType, liveCadence) = if (deltaSteps > 0) {
            when {
                elapsedSec in 0.25..45.0 -> {
                    val cadence = ((deltaSteps / elapsedSec) * 60.0).roundToInt().coerceIn(30, 240)
                    val type = MovementAnalyzer.classifyLiveCadence(deltaSteps, elapsedSec)
                    Triple(elapsedSec.roundToInt().coerceAtLeast(1), type, cadence)
                }
                else -> {
                    // Batched hardware steps (e.g., counted while screen off)
                    val rawCadence = if (elapsedSec > 0.5) (deltaSteps / elapsedSec) * 60.0 else 100.0
                    val isLikelyRun = elapsedSec in 45.0..1800.0 && rawCadence >= MovementAnalyzer.RUNNING_CADENCE_THRESHOLD_SPM
                    val type = if (isLikelyRun) MovementType.RUNNING else MovementType.WALKING
                    val assumedSpm = if (isLikelyRun) 150.0 else 102.0
                    val estSec = ((deltaSteps / assumedSpm) * 60.0).roundToInt().coerceAtLeast(1)
                    val boundedSec = if (elapsedSec > 1.0) minOf(estSec, elapsedSec.roundToInt()) else estSec
                    Triple(boundedSec.coerceAtLeast(1), type, assumedSpm.roundToInt())
                }
            }
        } else {
            Triple(0, MovementType.WALKING, 0)
        }

        val prevState = _state.value
        val baseWalkSteps = if (isNewDay) 0 else prevState.walkingSteps
        val baseRunSteps = if (isNewDay) 0 else prevState.runningSteps
        val baseWalkSec = if (isNewDay) 0 else prevState.walkingDurationSeconds
        val baseRunSec = if (isNewDay) 0 else prevState.runningDurationSeconds
        val baseSessions = if (isNewDay) emptyList() else prevState.sessions

        val newWalkSteps = if (detectedType.isRunning) baseWalkSteps else baseWalkSteps + deltaSteps
        val newRunSteps = if (detectedType.isRunning) baseRunSteps + deltaSteps else baseRunSteps
        val newWalkSec = if (detectedType.isRunning) baseWalkSec else baseWalkSec + addedSec
        val newRunSec = if (detectedType.isRunning) baseRunSec + addedSec else baseRunSec

        val updatedSessions = if (deltaSteps > 0) {
            appendOrMergeSession(
                existing = baseSessions,
                nowMillis = nowMillis,
                deltaSteps = deltaSteps,
                addedSeconds = addedSec,
                type = detectedType
            )
        } else baseSessions

        lastEventMillis = nowMillis
        prefs.edit()
            .putString(KEY_STEP_DATE, todayKey)
            .putInt(KEY_TODAY_STEPS, newTodaySteps)
            .putInt(KEY_WALK_STEPS, newWalkSteps)
            .putInt(KEY_RUN_STEPS, newRunSteps)
            .putInt(KEY_WALK_SECONDS, newWalkSec)
            .putInt(KEY_RUN_SECONDS, newRunSec)
            .putLong(KEY_LAST_EVENT_MS, nowMillis)
            .putString(KEY_SESSIONS, encodeSessions(updatedSessions))
            .apply()

        val updatedState = prevState.copy(
            todaySteps = newTodaySteps,
            walkingSteps = newWalkSteps,
            runningSteps = newRunSteps,
            activeDurationSeconds = newWalkSec + newRunSec,
            walkingDurationSeconds = newWalkSec,
            runningDurationSeconds = newRunSec,
            currentMovementType = detectedType,
            liveCadenceSpm = liveCadence,
            sessions = updatedSessions,
            dateKey = todayKey
        )
        _state.value = updatedState
        onTodayStepsUpdated(updatedState)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // Not required for step counting
    }

    private fun appendOrMergeSession(
        existing: List<AutoStepSession>,
        nowMillis: Long,
        deltaSteps: Int,
        addedSeconds: Int,
        type: MovementType
    ): List<AutoStepSession> {
        val list = existing.toMutableList()
        val last = list.lastOrNull()
        val gapMillis = if (last != null) (nowMillis - last.endMillis).coerceAtLeast(0L) else Long.MAX_VALUE
        val sameCategory = last != null && (last.movementType.isRunning == type.isRunning)

        if (last != null && sameCategory && gapMillis <= SESSION_MERGE_GAP_MS) {
            val upgradedType = when {
                type == MovementType.RUNNING || last.movementType == MovementType.RUNNING -> MovementType.RUNNING
                type == MovementType.BRISK_WALKING || last.movementType == MovementType.BRISK_WALKING -> MovementType.BRISK_WALKING
                else -> MovementType.WALKING
            }
            list[list.lastIndex] = last.copy(
                endMillis = nowMillis,
                steps = last.steps + deltaSteps,
                durationSeconds = last.durationSeconds + addedSeconds,
                movementType = upgradedType
            )
        } else {
            val startMillis = (nowMillis - addedSeconds * 1000L).coerceAtLeast(0L)
            list.add(
                AutoStepSession(
                    startMillis = startMillis,
                    endMillis = nowMillis,
                    steps = deltaSteps,
                    durationSeconds = addedSeconds,
                    movementType = type
                )
            )
        }
        return list.takeLast(MAX_STORED_SESSIONS)
    }

    private fun encodeSessions(sessions: List<AutoStepSession>): String {
        return sessions.joinToString(";") { s ->
            "${s.startMillis}|${s.endMillis}|${s.steps}|${s.durationSeconds}|${s.movementType.key}"
        }
    }

    private fun decodeSessions(raw: String?): List<AutoStepSession> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(";").mapNotNull { token ->
            val parts = token.split("|")
            if (parts.size != 5) return@mapNotNull null
            val start = parts[0].toLongOrNull() ?: return@mapNotNull null
            val end = parts[1].toLongOrNull() ?: return@mapNotNull null
            val steps = parts[2].toIntOrNull() ?: return@mapNotNull null
            val dur = parts[3].toIntOrNull() ?: return@mapNotNull null
            val type = MovementType.fromKey(parts[4])
            AutoStepSession(start, end, steps, dur, type)
        }
    }

    companion object {
        private const val PREFS_NAME = "kaloriyar_prefs"
        private const val KEY_STEP_DATE = "auto_step_date_key"
        private const val KEY_BASELINE_RAW = "auto_step_baseline_raw"
        private const val KEY_PRE_REBOOT_STEPS = "auto_step_pre_reboot"
        private const val KEY_TODAY_STEPS = "auto_step_today_total"
        private const val KEY_WALK_STEPS = "auto_step_walk_steps"
        private const val KEY_RUN_STEPS = "auto_step_run_steps"
        private const val KEY_WALK_SECONDS = "auto_step_walk_seconds"
        private const val KEY_RUN_SECONDS = "auto_step_run_seconds"
        private const val KEY_LAST_EVENT_MS = "auto_step_last_event_ms"
        private const val KEY_SESSIONS = "auto_step_sessions_v1"
        private const val KEY_AUTO_ENABLED = "auto_step_enabled"

        private const val SESSION_MERGE_GAP_MS = 5L * 60L * 1000L // 5 minutes
        private const val MAX_STORED_SESSIONS = 24
    }
}
