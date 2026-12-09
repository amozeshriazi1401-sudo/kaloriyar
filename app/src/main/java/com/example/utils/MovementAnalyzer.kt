package com.example.utils

import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

enum class MovementType(
    val key: String,
    val labelFa: String,
    val labelEn: String
) {
    WALKING("walking", "پیاده‌روی", "Walking"),
    BRISK_WALKING("brisk_walking", "پیاده‌روی تند", "Brisk Walking"),
    RUNNING("running", "دویدن", "Running");

    fun label(lang: AppLanguage): String = if (lang.isEnglish) labelEn else labelFa

    val isRunning: Boolean get() = this == RUNNING

    companion object {
        fun fromKey(key: String?): MovementType =
            entries.firstOrNull { it.key == key } ?: WALKING
    }
}

data class MovementAnalysis(
    val type: MovementType,
    val steps: Int,
    val distanceKm: Double,
    val durationMinutes: Int,
    val cadenceStepsPerMin: Double,
    val speedKmH: Double,
    val estimatedMet: Double,
    val caloriesBurned: Int
)

/**
 * Pure biomechanical calculator for walking/running detection, stride-based distance/step conversion,
 * live hardware step cadence classification, and MET-based calorie burn.
 */
object MovementAnalyzer {

    const val RUNNING_CADENCE_THRESHOLD_SPM = 135.0
    const val BRISK_WALK_CADENCE_THRESHOLD_SPM = 110.0

    const val RUNNING_SPEED_THRESHOLD_KMH = 7.2
    const val BRISK_WALK_SPEED_THRESHOLD_KMH = 5.2

    fun strideMeters(heightCm: Double, type: MovementType): Double {
        val heightM = (heightCm.coerceIn(120.0, 220.0)) / 100.0
        val factor = when (type) {
            MovementType.WALKING -> 0.415
            MovementType.BRISK_WALKING -> 0.46
            MovementType.RUNNING -> 0.65
        }
        return (heightM * factor).coerceIn(0.45, 1.55)
    }

    /**
     * Classifies real-time movement from a hardware step sensor burst.
     */
    fun classifyLiveCadence(stepsDelta: Int, elapsedSeconds: Double): MovementType {
        if (stepsDelta <= 0 || elapsedSeconds <= 0.1) return MovementType.WALKING
        val cadenceSpm = (stepsDelta.toDouble() / elapsedSeconds) * 60.0
        return when {
            cadenceSpm >= RUNNING_CADENCE_THRESHOLD_SPM -> MovementType.RUNNING
            cadenceSpm >= BRISK_WALK_CADENCE_THRESHOLD_SPM -> MovementType.BRISK_WALKING
            else -> MovementType.WALKING
        }
    }

    /**
     * Analyzes a manual or tracked movement entered by STEP COUNT + DURATION.
     * Automatically detects Walking vs Brisk Walking vs Running from cadence (steps/min).
     */
    fun analyzeFromSteps(
        steps: Int,
        durationMinutes: Int,
        weightKg: Double,
        heightCm: Double = 170.0
    ): MovementAnalysis {
        val safeSteps = steps.coerceAtLeast(0)
        val safeWeight = weightKg.coerceIn(30.0, 250.0)
        if (safeSteps == 0) {
            return MovementAnalysis(
                type = MovementType.WALKING,
                steps = 0,
                distanceKm = 0.0,
                durationMinutes = durationMinutes.coerceAtLeast(0),
                cadenceStepsPerMin = 0.0,
                speedKmH = 0.0,
                estimatedMet = 3.5,
                caloriesBurned = 0
            )
        }

        val effectiveMinutes = if (durationMinutes > 0) {
            durationMinutes
        } else {
            (safeSteps / 100.0).roundToInt().coerceAtLeast(1)
        }

        val cadence = safeSteps.toDouble() / effectiveMinutes.toDouble()
        val type = when {
            cadence >= RUNNING_CADENCE_THRESHOLD_SPM -> MovementType.RUNNING
            cadence >= BRISK_WALK_CADENCE_THRESHOLD_SPM -> MovementType.BRISK_WALKING
            else -> MovementType.WALKING
        }

        val distanceKm = (safeSteps * strideMeters(heightCm, type)) / 1000.0
        val speedKmH = distanceKm / (effectiveMinutes / 60.0)
        val met = estimateMet(type, speedKmH)
        val metCals = NutritionCalculator.calculateActivityCalories(met, safeWeight, effectiveMinutes, heightCm)
        val kcalPerKgPerKm = when (type) {
            MovementType.RUNNING -> 1.03
            MovementType.BRISK_WALKING -> 0.80
            MovementType.WALKING -> 0.72
        }
        val biomechCals = (distanceKm * safeWeight * kcalPerKgPerKm).roundToInt()
        val calories = maxOf(metCals, biomechCals).coerceAtLeast(1)

        return MovementAnalysis(
            type = type,
            steps = safeSteps,
            distanceKm = distanceKm,
            durationMinutes = effectiveMinutes,
            cadenceStepsPerMin = cadence,
            speedKmH = speedKmH,
            estimatedMet = met,
            caloriesBurned = calories
        )
    }

    /**
     * Analyzes a manual movement entered by DISTANCE (km) + DURATION (minutes).
     * Automatically detects Walking vs Brisk Walking vs Running from speed (km/h).
     */
    fun analyzeFromDistance(
        distanceKm: Double,
        durationMinutes: Int,
        weightKg: Double,
        heightCm: Double = 170.0
    ): MovementAnalysis {
        val safeDist = distanceKm.coerceAtLeast(0.0)
        val safeWeight = weightKg.coerceIn(30.0, 250.0)
        if (safeDist <= 0.001) {
            return MovementAnalysis(
                type = MovementType.WALKING,
                steps = 0,
                distanceKm = 0.0,
                durationMinutes = durationMinutes.coerceAtLeast(0),
                cadenceStepsPerMin = 0.0,
                speedKmH = 0.0,
                estimatedMet = 3.5,
                caloriesBurned = 0
            )
        }

        val effectiveMinutes = if (durationMinutes > 0) {
            durationMinutes
        } else {
            // Default moderate walking pace (~4.8 km/h -> 12.5 min/km)
            (safeDist * 12.5).roundToInt().coerceAtLeast(1)
        }

        val speedKmH = safeDist / (effectiveMinutes / 60.0)
        val type = when {
            speedKmH >= RUNNING_SPEED_THRESHOLD_KMH -> MovementType.RUNNING
            speedKmH >= BRISK_WALK_SPEED_THRESHOLD_KMH -> MovementType.BRISK_WALKING
            else -> MovementType.WALKING
        }

        val strideM = strideMeters(heightCm, type)
        val estimatedSteps = ((safeDist * 1000.0) / strideM).roundToInt().coerceAtLeast(1)
        val cadence = estimatedSteps.toDouble() / effectiveMinutes.toDouble()
        val met = estimateMet(type, speedKmH)
        val metCals = NutritionCalculator.calculateActivityCalories(met, safeWeight, effectiveMinutes, heightCm)
        val kcalPerKgPerKm = when (type) {
            MovementType.RUNNING -> 1.03
            MovementType.BRISK_WALKING -> 0.80
            MovementType.WALKING -> 0.72
        }
        val biomechCals = (safeDist * safeWeight * kcalPerKgPerKm).roundToInt()
        val calories = maxOf(metCals, biomechCals).coerceAtLeast(1)

        return MovementAnalysis(
            type = type,
            steps = estimatedSteps,
            distanceKm = safeDist,
            durationMinutes = effectiveMinutes,
            cadenceStepsPerMin = cadence,
            speedKmH = speedKmH,
            estimatedMet = met,
            caloriesBurned = calories
        )
    }

    /**
     * Computes total auto-step calories combining walking and running portions accurately.
     */
    fun calculateAutoStepsTotalCalories(
        walkingSteps: Int,
        walkingDurationSeconds: Int,
        runningSteps: Int,
        runningDurationSeconds: Int,
        weightKg: Double,
        heightCm: Double = 170.0
    ): Int {
        val walkCals = if (walkingSteps > 0) {
            val walkMins = (walkingDurationSeconds / 60.0).roundToInt().coerceAtLeast(
                (walkingSteps / 105.0).roundToInt().coerceAtLeast(1)
            )
            analyzeFromSteps(walkingSteps, walkMins, weightKg, heightCm).caloriesBurned
        } else 0

        val runCals = if (runningSteps > 0) {
            val runMins = (runningDurationSeconds / 60.0).roundToInt().coerceAtLeast(
                (runningSteps / 150.0).roundToInt().coerceAtLeast(1)
            )
            val safeWeight = weightKg.coerceIn(30.0, 250.0)
            val runDistKm = (runningSteps * strideMeters(heightCm, MovementType.RUNNING)) / 1000.0
            val runSpeedKmH = runDistKm / (runMins / 60.0)
            val runMet = estimateMet(MovementType.RUNNING, runSpeedKmH)
            val metCals = NutritionCalculator.calculateActivityCalories(runMet, safeWeight, runMins, heightCm)
            val biomechCals = (runDistKm * safeWeight * 1.03).roundToInt()
            maxOf(metCals, biomechCals).coerceAtLeast(1)
        } else 0

        return walkCals + runCals
    }

    fun calculateSessionCalories(
        steps: Int,
        durationSeconds: Int,
        type: MovementType,
        weightKg: Double,
        heightCm: Double = 170.0
    ): Int {
        if (steps <= 0) return 0
        val safeWeight = weightKg.coerceIn(30.0, 250.0)
        val mins = (durationSeconds / 60.0).coerceAtLeast(steps / if (type == MovementType.RUNNING) 155.0 else 105.0)
        val distKm = (steps * strideMeters(heightCm, type)) / 1000.0
        val speedKmH = distKm / (mins / 60.0)
        val met = estimateMet(type, speedKmH)
        val metCals = NutritionCalculator.calculateActivityCalories(met, safeWeight, mins.roundToInt().coerceAtLeast(1), heightCm)
        val kcalPerKgPerKm = when (type) {
            MovementType.RUNNING -> 1.03
            MovementType.BRISK_WALKING -> 0.80
            MovementType.WALKING -> 0.72
        }
        val biomechCals = (distKm * safeWeight * kcalPerKgPerKm).roundToInt()
        return maxOf(metCals, biomechCals).coerceAtLeast(1)
    }

    fun estimateDistanceKm(
        walkingSteps: Int,
        runningSteps: Int,
        heightCm: Double = 170.0
    ): Double {
        val walkDist = (walkingSteps.coerceAtLeast(0) * strideMeters(heightCm, MovementType.WALKING)) / 1000.0
        val runDist = (runningSteps.coerceAtLeast(0) * strideMeters(heightCm, MovementType.RUNNING)) / 1000.0
        return walkDist + runDist
    }

    private fun estimateMet(type: MovementType, speedKmH: Double): Double = when (type) {
        MovementType.RUNNING -> (speedKmH * 1.02).coerceIn(8.0, 13.5)
        MovementType.BRISK_WALKING -> 4.5
        MovementType.WALKING -> (2.6 + speedKmH * 0.30).coerceIn(3.0, 4.0)
    }

    fun formatDurationReadable(totalSeconds: Int, lang: AppLanguage): String {
        val safeSec = totalSeconds.coerceAtLeast(0)
        val totalMin = (safeSec / 60.0).roundToInt()
        if (totalMin == 0 && safeSec > 0) {
            return if (lang.isEnglish) "${safeSec}s" else "${PersianTextUtils.formatInt(safeSec)} ثانیه"
        }
        val hours = totalMin / 60
        val mins = totalMin % 60
        return if (lang.isEnglish) {
            when {
                hours > 0 && mins > 0 -> "${hours}h ${mins}m"
                hours > 0 -> "${hours}h"
                else -> "${mins} min"
            }
        } else {
            when {
                hours > 0 && mins > 0 -> "${PersianTextUtils.formatInt(hours)} ساعت و ${PersianTextUtils.formatInt(mins)} دقیقه"
                hours > 0 -> "${PersianTextUtils.formatInt(hours)} ساعت"
                else -> "${PersianTextUtils.formatInt(mins)} دقیقه"
            }
        }
    }

    fun formatClockTime(timestampMillis: Long, lang: AppLanguage): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
        val hh = cal.get(Calendar.HOUR_OF_DAY)
        val mm = cal.get(Calendar.MINUTE)
        val raw = String.format(Locale.US, "%02d:%02d", hh, mm)
        return if (lang.isEnglish) raw else PersianTextUtils.toPersianDigits(raw)
    }

    fun formatClockRange(startMillis: Long, endMillis: Long, lang: AppLanguage): String {
        val s = formatClockTime(startMillis, lang)
        val e = formatClockTime(endMillis, lang)
        if (s == e) return if (lang.isEnglish) "at $s" else "ساعت $s"
        return if (lang.isEnglish) "$s – $e" else "$s تا $e"
    }
}
