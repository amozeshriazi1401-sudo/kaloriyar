package com.example.utils

import com.example.viewmodel.DailySummary
import kotlin.math.roundToInt

enum class DayAdherenceStatus {
    NO_DATA,
    ON_TARGET,
    NEAR_LIMIT,
    OVER_LIMIT
}

data class WeeklyDayPoint(
    val dateKey: String,
    val shortWeekday: String,
    val consumedCalories: Int,
    val goalCalories: Int,
    val status: DayAdherenceStatus
)

data class WeeklyReport(
    val days: List<WeeklyDayPoint>,
    val loggedDaysCount: Int,
    val onTargetDaysCount: Int,
    val averageCalories: Int,
    val averageGoalCalories: Int,
    val adherencePercent: Int,
    val statusTitle: String,
    val motivationalMessage: String,
    val tier: Int // 0 = no data, 1 = needs focus, 2 = good progress, 3 = excellent
)

object WeeklyReportAnalyzer {

    /**
     * Analyzes the last 7 days ending at [endDateKey] and produces average calorie intake,
     * plan adherence percentage, daily status indicators, and a tailored Persian motivational note.
     */
    fun analyze(
        daySummaries: List<DailySummary>,
        fallbackGoalCalories: Int
    ): WeeklyReport {
        val points = daySummaries.map { summary ->
            val weekdayIdx = JalaliCalendar.getPersianWeekdayIndex(summary.dateKey)
            val shortWeekday = JalaliCalendar.WEEKDAY_SHORT.getOrElse(weekdayIdx) { "•" }
            val goal = summary.effectiveGoalCalories.coerceAtLeast(1)
            val status = when {
                summary.consumedCalories <= 0 -> DayAdherenceStatus.NO_DATA
                summary.consumedCalories > (goal * 1.08) -> DayAdherenceStatus.OVER_LIMIT
                summary.consumedCalories >= (goal * 0.92) -> DayAdherenceStatus.NEAR_LIMIT
                else -> DayAdherenceStatus.ON_TARGET
            }
            WeeklyDayPoint(
                dateKey = summary.dateKey,
                shortWeekday = shortWeekday,
                consumedCalories = summary.consumedCalories,
                goalCalories = goal,
                status = status
            )
        }

        val loggedDays = points.filter { it.consumedCalories > 0 }
        val loggedCount = loggedDays.size
        val avgCalories = if (loggedCount > 0) {
            (loggedDays.sumOf { it.consumedCalories }.toDouble() / loggedCount).roundToInt()
        } else {
            0
        }
        val avgGoal = if (points.isNotEmpty()) {
            (points.sumOf { it.goalCalories }.toDouble() / points.size).roundToInt()
        } else {
            fallbackGoalCalories
        }

        // A day counts as adherent if logged and within <= 108% of goal and >= 50% of goal
        val adherentDays = loggedDays.count {
            it.consumedCalories <= (it.goalCalories * 1.08) && it.consumedCalories >= (it.goalCalories * 0.50)
        }

        val adherencePct = if (loggedCount == 0) {
            0
        } else {
            // Blend consistency across the 7 days (logged ratio) and staying within target on logged days
            val targetAccuracy = adherentDays.toDouble() / loggedCount.toDouble()
            val consistencyWeight = (loggedCount.toDouble() / 7.0).coerceIn(0.35, 1.0)
            ((targetAccuracy * 0.7 + consistencyWeight * 0.3) * 100.0).roundToInt().coerceIn(0, 100)
        }

        val (tier, title, message) = when {
            loggedCount == 0 -> Triple(
                0,
                "شروع یک هفته تازه",
                "هنوز وعده‌ای در ۷ روز گذشته ثبت نشده است. با ثبت اولین وعده امروز، روند هوشمند هفته شما آغاز می‌شود!"
            )
            adherencePct >= 80 -> Triple(
                3,
                "عملکرد فوق‌العاده!",
                "آفرین! در ${PersianTextUtils.formatInt(adherentDays)} روز از ${PersianTextUtils.formatInt(loggedCount)} روز ثبت‌شده دقیقاً در مسیر هدف بودید. همین نظم شما را به وزن ایده‌آل می‌رساند."
            )
            adherencePct >= 55 -> Triple(
                2,
                "روند خوب و رو به جلو",
                "مسیرتان امیدوارکننده است! با کمی دقت بیشتر در مدیریت شام و میان‌وعده‌ها، پایبندی هفتگی‌تان به‌راحتی به بالای ۸۰٪ می‌رسد."
            )
            avgCalories > avgGoal -> Triple(
                1,
                "نیاز به تمرکز بیشتر",
                "میانگین کالری این هفته کمی بالاتر از سقف هدف بوده؛ نگران نباشید! با کاهش سهم برنج یا شیرینی در دو وعده بعدی، دوباره به تعادل برمی‌گردید."
            )
            else -> Triple(
                1,
                "ثبت منظم، کلید موفقیت",
                "تداوم در ثبت روزانه وعده‌ها بهترین ابزار کنترل وزن است. سعی کنید روزهای بیشتری از هفته را ثبت کنید تا تصویر دقیق‌تری داشته باشید."
            )
        }

        return WeeklyReport(
            days = points,
            loggedDaysCount = loggedCount,
            onTargetDaysCount = adherentDays,
            averageCalories = avgCalories,
            averageGoalCalories = avgGoal,
            adherencePercent = adherencePct,
            statusTitle = title,
            motivationalMessage = message,
            tier = tier
        )
    }
}
