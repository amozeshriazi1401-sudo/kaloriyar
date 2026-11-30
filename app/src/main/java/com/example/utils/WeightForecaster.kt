package com.example.utils

import com.example.data.WeightEntryEntity
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

enum class ForecastStatus {
    ON_TRACK,
    GOAL_REACHED,
    MOVING_AWAY,
    STABLE_NO_TREND,
    INSUFFICIENT_DATA
}

data class ForecastPoint(
    val dateKey: String,
    val weightKg: Double,
    val isGoalPoint: Boolean = false
)

data class WeightForecast(
    val status: ForecastStatus,
    val dailySlopeKg: Double,
    val weeklyRateKg: Double,
    val usedExact7DayWindow: Boolean,
    val windowEntriesCount: Int,
    val windowSpanDays: Int,
    val latestDateKey: String?,
    val latestWeightKg: Double?,
    val targetWeightKg: Double,
    val estimatedDaysToGoal: Int?,
    val estimatedArrivalDateKey: String?,
    val isHorizonCapped: Boolean,
    val forecastPoints: List<ForecastPoint>
)

/**
 * Forecasts future weight trajectory and estimated goal arrival date using
 * ordinary least squares (OLS) linear regression on the user's past 7-day weight trend.
 */
object WeightForecaster {

    private const val WINDOW_DAYS = 7
    private const val FLAT_DAILY_SLOPE_THRESHOLD = 0.005 // ~35g/week
    private const val MAX_FORECAST_DAYS = 730 // 2-year sensible display cap

    fun forecast(
        entries: List<WeightEntryEntity>,
        targetWeightKg: Double
    ): WeightForecast {
        // Deduplicate by dateKey (keeping latest log per day) and sort chronologically
        val deduped = entries
            .groupBy { it.dateKey }
            .values
            .map { sameDay -> sameDay.maxBy { it.id } }
            .sortedBy { it.dateKey }

        if (deduped.isEmpty()) {
            return WeightForecast(
                status = ForecastStatus.INSUFFICIENT_DATA,
                dailySlopeKg = 0.0,
                weeklyRateKg = 0.0,
                usedExact7DayWindow = false,
                windowEntriesCount = 0,
                windowSpanDays = 0,
                latestDateKey = null,
                latestWeightKg = null,
                targetWeightKg = targetWeightKg,
                estimatedDaysToGoal = null,
                estimatedArrivalDateKey = null,
                isHorizonCapped = false,
                forecastPoints = emptyList()
            )
        }

        val latest = deduped.last()
        val remainingKg = targetWeightKg - latest.weightKg

        if (abs(remainingKg) < 0.1) {
            return WeightForecast(
                status = ForecastStatus.GOAL_REACHED,
                dailySlopeKg = 0.0,
                weeklyRateKg = 0.0,
                usedExact7DayWindow = false,
                windowEntriesCount = deduped.size,
                windowSpanDays = 0,
                latestDateKey = latest.dateKey,
                latestWeightKg = latest.weightKg,
                targetWeightKg = targetWeightKg,
                estimatedDaysToGoal = 0,
                estimatedArrivalDateKey = latest.dateKey,
                isHorizonCapped = false,
                forecastPoints = emptyList()
            )
        }

        if (deduped.size < 2) {
            return WeightForecast(
                status = ForecastStatus.INSUFFICIENT_DATA,
                dailySlopeKg = 0.0,
                weeklyRateKg = 0.0,
                usedExact7DayWindow = false,
                windowEntriesCount = 1,
                windowSpanDays = 0,
                latestDateKey = latest.dateKey,
                latestWeightKg = latest.weightKg,
                targetWeightKg = targetWeightKg,
                estimatedDaysToGoal = null,
                estimatedArrivalDateKey = null,
                isHorizonCapped = false,
                forecastPoints = emptyList()
            )
        }

        // Primary: all distinct-day entries within the past 7 days ending at the latest weigh-in
        val sevenDayWindow = deduped.filter { entry ->
            JalaliCalendar.daysBetween(entry.dateKey, latest.dateKey) in 0..WINDOW_DAYS
        }

        val (window, usedExact7Day) = if (sevenDayWindow.size >= 2) {
            Pair(sevenDayWindow, true)
        } else {
            Pair(deduped.takeLast(2), false)
        }

        val baseDate = window.first().dateKey
        val xs = window.map { JalaliCalendar.daysBetween(baseDate, it.dateKey).toDouble() }
        val ys = window.map { it.weightKg }
        val spanDays = JalaliCalendar.daysBetween(window.first().dateKey, window.last().dateKey).coerceAtLeast(1)

        val dailySlope = computeLinearSlope(xs, ys)
        val weeklyRate = dailySlope * 7.0

        // Flat / Plateau trend
        if (abs(dailySlope) < FLAT_DAILY_SLOPE_THRESHOLD) {
            val flatPoints = listOf(7, 14).map { d ->
                ForecastPoint(
                    dateKey = JalaliCalendar.addDays(latest.dateKey, d),
                    weightKg = latest.weightKg,
                    isGoalPoint = false
                )
            }
            return WeightForecast(
                status = ForecastStatus.STABLE_NO_TREND,
                dailySlopeKg = dailySlope,
                weeklyRateKg = weeklyRate,
                usedExact7DayWindow = usedExact7Day,
                windowEntriesCount = window.size,
                windowSpanDays = spanDays,
                latestDateKey = latest.dateKey,
                latestWeightKg = latest.weightKg,
                targetWeightKg = targetWeightKg,
                estimatedDaysToGoal = null,
                estimatedArrivalDateKey = null,
                isHorizonCapped = false,
                forecastPoints = flatPoints
            )
        }

        // Moving opposite to target direction
        val isMovingTowardGoal = (remainingKg < 0 && dailySlope < 0) || (remainingKg > 0 && dailySlope > 0)
        if (!isMovingTowardGoal) {
            val awayPoints = listOf(7, 14).map { d ->
                val projected = (latest.weightKg + dailySlope * d).coerceIn(25.0, 300.0)
                ForecastPoint(
                    dateKey = JalaliCalendar.addDays(latest.dateKey, d),
                    weightKg = projected,
                    isGoalPoint = false
                )
            }
            return WeightForecast(
                status = ForecastStatus.MOVING_AWAY,
                dailySlopeKg = dailySlope,
                weeklyRateKg = weeklyRate,
                usedExact7DayWindow = usedExact7Day,
                windowEntriesCount = window.size,
                windowSpanDays = spanDays,
                latestDateKey = latest.dateKey,
                latestWeightKg = latest.weightKg,
                targetWeightKg = targetWeightKg,
                estimatedDaysToGoal = null,
                estimatedArrivalDateKey = null,
                isHorizonCapped = false,
                forecastPoints = awayPoints
            )
        }

        // On track toward goal
        val rawDaysToGoal = ceil(remainingKg / dailySlope).toInt().coerceAtLeast(1)
        val isCapped = rawDaysToGoal > MAX_FORECAST_DAYS
        val horizonDays = rawDaysToGoal.coerceAtMost(MAX_FORECAST_DAYS)
        val arrivalDateKey = JalaliCalendar.addDays(latest.dateKey, horizonDays)

        val forecastPoints = buildOnTrackPoints(
            latestDateKey = latest.dateKey,
            latestWeightKg = latest.weightKg,
            targetWeightKg = targetWeightKg,
            dailySlope = dailySlope,
            horizonDays = horizonDays,
            isCapped = isCapped
        )

        return WeightForecast(
            status = ForecastStatus.ON_TRACK,
            dailySlopeKg = dailySlope,
            weeklyRateKg = weeklyRate,
            usedExact7DayWindow = usedExact7Day,
            windowEntriesCount = window.size,
            windowSpanDays = spanDays,
            latestDateKey = latest.dateKey,
            latestWeightKg = latest.weightKg,
            targetWeightKg = targetWeightKg,
            estimatedDaysToGoal = rawDaysToGoal,
            estimatedArrivalDateKey = arrivalDateKey,
            isHorizonCapped = isCapped,
            forecastPoints = forecastPoints
        )
    }

    private fun computeLinearSlope(xs: List<Double>, ys: List<Double>): Double {
        if (xs.size < 2) return 0.0
        val meanX = xs.average()
        val meanY = ys.average()
        var num = 0.0
        var den = 0.0
        for (i in xs.indices) {
            val dx = xs[i] - meanX
            num += dx * (ys[i] - meanY)
            den += dx * dx
        }
        return if (den == 0.0) 0.0 else num / den
    }

    private fun buildOnTrackPoints(
        latestDateKey: String,
        latestWeightKg: Double,
        targetWeightKg: Double,
        dailySlope: Double,
        horizonDays: Int,
        isCapped: Boolean
    ): List<ForecastPoint> {
        val stepDays = if (horizonDays <= 4) {
            (1..horizonDays).toList()
        } else {
            listOf(
                (horizonDays * 0.25).roundToInt().coerceAtLeast(1),
                (horizonDays * 0.50).roundToInt().coerceAtLeast(2),
                (horizonDays * 0.75).roundToInt().coerceAtLeast(3),
                horizonDays
            ).distinct().sorted()
        }

        return stepDays.mapIndexed { idx, d ->
            val isLast = idx == stepDays.lastIndex
            val projectedWeight = if (isLast && !isCapped) {
                targetWeightKg
            } else {
                val raw = latestWeightKg + dailySlope * d
                if (targetWeightKg < latestWeightKg) {
                    raw.coerceAtLeast(targetWeightKg)
                } else {
                    raw.coerceAtMost(targetWeightKg)
                }
            }
            ForecastPoint(
                dateKey = JalaliCalendar.addDays(latestDateKey, d),
                weightKg = projectedWeight,
                isGoalPoint = isLast && !isCapped
            )
        }
    }
}
