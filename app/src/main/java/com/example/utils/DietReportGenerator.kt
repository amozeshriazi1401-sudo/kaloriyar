package com.example.utils

import com.example.data.ActivityLevel
import com.example.data.Gender
import com.example.data.MealType
import com.example.data.UserProfileEntity
import com.example.data.WeeklyPace
import com.example.viewmodel.DailySummary
import com.example.viewmodel.KaloriYarUiState
import kotlin.math.abs
import kotlin.math.roundToInt

enum class ReportPeriod(
    val days: Int,
    val shortLabel: String,
    val fullLabel: String
) {
    DAY_1(1, "۱ روزه (امروز)", "امروز (از شروع روز تا این لحظه)"),
    DAYS_7(7, "۷ روزه", "۷ روز گذشته"),
    DAYS_10(10, "۱۰ روزه", "۱۰ روز گذشته"),
    MONTH_1(30, "۱ ماهه", "۱ ماه گذشته (۳۰ روز)"),
    MONTH_2(60, "۲ ماهه", "۲ ماه گذشته (۶۰ روز)"),
    MONTH_3(90, "۳ ماهه", "۳ ماه گذشته (۹۰ روز)"),
    MONTH_4(120, "۴ ماهه", "۴ ماه گذشته (۱۲۰ روز)"),
    MONTH_5(150, "۵ ماهه", "۵ ماه گذشته (۱۵۰ روز)"),
    MONTH_6(180, "۶ ماهه", "۶ ماه گذشته (۱۸۰ روز)")
}

data class DietReportSummary(
    val period: ReportPeriod,
    val startDateKey: String,
    val endDateKey: String,
    val generatedAtMillis: Long = System.currentTimeMillis(),
    val loggedDaysCount: Int,
    val avgCalories: Int,
    val remainingCaloriesToday: Int = 0,
    val avgProteinGrams: Double,
    val avgCarbsGrams: Double,
    val avgFatGrams: Double,
    val avgWaterGlasses: Double,
    val avgBurnedCalories: Int,
    val adherencePercent: Int,
    val periodWeightChangeKg: Double?,
    val dailyNeedsFulfillment: DailyNeedsFulfillmentSummary = DailyNeedsFulfillmentSummary(
        avgFulfillmentPercent = 0,
        metTargetCount = 0,
        totalEssentialCount = 23,
        saltRatio = 0.0,
        sodiumRatio = 0.0,
        hasData = false
    ),
    val formattedText: String
)

/**
 * Generates a comprehensive, structured Persian text report covering diet, macros,
 * meal timing, hydration, exercise, and weight trajectory so the user can copy-paste it
 * into any AI assistant or nutritionist for detailed feedback.
 */
object DietReportGenerator {

    fun generate(
        uiState: KaloriYarUiState,
        period: ReportPeriod,
        endDateKey: String = JalaliCalendar.getTodayDateKey(),
        weighInSchedule: BiweeklyWeighInSchedule? = null,
        generatedAtMillis: Long = System.currentTimeMillis(),
        todayDateKey: String = endDateKey
    ): DietReportSummary {
        val dateKeys = JalaliCalendar.getLastNDaysKeys(period.days, endDateKey)
        val startDateKey = dateKeys.first()
        val summaries = dateKeys.map { uiState.summaryForDate(it) }
        val loggedFoodDays = summaries.filter { it.consumedCalories > 0 }

        val profile = uiState.profile ?: UserProfileEntity()
        val targets = uiState.targets
        val mealBudgets = NutritionCalculator.calculateMealBudgets(targets.effectiveBaseCalories)

        val gender = Gender.fromKey(profile.gender)
        val activity = ActivityLevel.fromKey(profile.activityLevel)
        val pace = WeeklyPace.fromKey(profile.weeklyPace)

        // Calorie & Adherence metrics
        val loggedCount = loggedFoodDays.size
        val avgCalories = if (loggedCount > 0) {
            loggedFoodDays.map { it.consumedCalories }.average().roundToInt()
        } else 0
        val avgEffectiveGoal = if (loggedCount > 0) {
            loggedFoodDays.map { it.effectiveGoalCalories }.average().roundToInt()
        } else targets.effectiveBaseCalories
        val avgBurnedOnFoodDays = if (loggedCount > 0) {
            loggedFoodDays.map { it.burnedCalories }.average().roundToInt()
        } else 0
        val avgNetCalories = (avgCalories - avgBurnedOnFoodDays).coerceAtLeast(0)

        var onTargetDays = 0
        var nearLimitDays = 0
        var overLimitDays = 0
        var underFloorDays = 0
        loggedFoodDays.forEach { day ->
            val ratio = day.consumedCalories.toDouble() / day.effectiveGoalCalories.coerceAtLeast(1)
            when {
                day.consumedCalories < targets.safeFloorCalories -> {
                    underFloorDays++
                    onTargetDays++
                }
                ratio > 1.05 -> overLimitDays++
                ratio >= 0.90 -> {
                    nearLimitDays++
                    onTargetDays++
                }
                else -> onTargetDays++
            }
        }
        val adherencePct = if (loggedCount > 0) {
            ((onTargetDays.toDouble() / loggedCount) * 100.0).roundToInt().coerceIn(0, 100)
        } else 0

        val minCalDay = loggedFoodDays.minByOrNull { it.consumedCalories }
        val maxCalDay = loggedFoodDays.maxByOrNull { it.consumedCalories }

        // Macros & label micronutrients
        val avgProtein = if (loggedCount > 0) loggedFoodDays.map { it.proteinGrams }.average() else 0.0
        val avgCarbs = if (loggedCount > 0) loggedFoodDays.map { it.carbsGrams }.average() else 0.0
        val avgFat = if (loggedCount > 0) loggedFoodDays.map { it.fatGrams }.average() else 0.0

        val totalMacroKcal = (avgProtein * 4.0 + avgCarbs * 4.0 + avgFat * 9.0).coerceAtLeast(1.0)
        val actualProteinCalPct = ((avgProtein * 4.0 / totalMacroKcal) * 100.0).roundToInt()
        val actualCarbsCalPct = ((avgCarbs * 4.0 / totalMacroKcal) * 100.0).roundToInt()
        val actualFatCalPct = ((avgFat * 9.0 / totalMacroKcal) * 100.0).roundToInt()

        val periodFoodLogs = loggedFoodDays.flatMap { it.foodLogs }
        val avgSugar = if (loggedCount > 0) periodFoodLogs.sumOf { it.sugar } / loggedCount else 0.0
        val avgSalt = if (loggedCount > 0) periodFoodLogs.sumOf { it.salt } / loggedCount else 0.0
        val avgTransFat = if (loggedCount > 0) periodFoodLogs.sumOf { it.transFat } / loggedCount else 0.0
        val loggedDayMicronutrients = loggedFoodDays.map { it.micronutrients }
        val avgMicronutrients = if (loggedCount > 0) {
            loggedDayMicronutrients.fold(com.example.data.MicronutrientTotals()) { acc, item -> acc + item } / loggedCount.toDouble()
        } else {
            com.example.data.MicronutrientTotals()
        }
        val reportMicronutrients = if (period == ReportPeriod.DAY_1) summaries.last().micronutrients else avgMicronutrients
        val dailyNeedsFulfillment = MicronutrientHelper.summarizeFulfillment(
            totals = reportMicronutrients,
            gender = gender,
            age = profile.age
        )

        // Meal distribution across logged food days
        val mealStats = MealType.entries.associateWith { meal ->
            var totalCal = 0
            var daysWithMeal = 0
            loggedFoodDays.forEach { day ->
                val mealCal = day.foodLogs.filter { it.mealType == meal.key }.sumOf { it.calories }
                if (mealCal > 0) {
                    totalCal += mealCal
                    daysWithMeal++
                }
            }
            val avgAllLoggedDays = if (loggedCount > 0) (totalCal.toDouble() / loggedCount).roundToInt() else 0
            Triple(avgAllLoggedDays, daysWithMeal, mealBudgets[meal] ?: 0)
        }

        // Top frequent foods
        val topFoods = periodFoodLogs
            .groupBy { it.foodName }
            .map { (name, logs) -> Triple(name, logs.size, logs.sumOf { it.calories }) }
            .sortedWith(compareByDescending<Triple<String, Int, Int>> { it.second }.thenByDescending { it.third })
            .take(10)

        // Hydration stats
        val waterTrackedDays = summaries.filter { it.waterGlasses > 0 || it.consumedCalories > 0 }
        val avgWaterGlasses = if (waterTrackedDays.isNotEmpty()) {
            waterTrackedDays.map { it.waterGlasses }.average()
        } else 0.0
        val avgWaterMl = (avgWaterGlasses * NutritionCalculator.GLASS_ML).roundToInt()
        val waterGoalMetDays = summaries.count { it.waterGlasses >= targets.waterGoalGlasses }
        val waterGoalPct = if (targets.waterGoalGlasses > 0) {
            ((avgWaterGlasses / targets.waterGoalGlasses) * 100.0).roundToInt().coerceAtLeast(0)
        } else 0

        // Exercise & Steps stats
        val periodActivities = summaries.flatMap { it.activityLogs }
        val activeDaysCount = summaries.count { it.burnedCalories > 0 }
        val totalBurnedAll = periodActivities.sumOf { it.caloriesBurned }
        val totalMinutesAll = periodActivities.sumOf { it.minutes }
        val totalStepsAll = periodActivities.sumOf { it.steps }
        val avgDailyBurnedAllPeriod = (totalBurnedAll.toDouble() / period.days).roundToInt()
        val topActivities = periodActivities
            .groupBy { it.name }
            .map { (name, logs) -> Triple(name, logs.size, logs.sumOf { it.caloriesBurned }) }
            .sortedByDescending { it.third }
            .take(5)

        // Weight trajectory & 7-day forecast
        val allWeightsSorted = uiState.weightEntries.sortedBy { it.dateKey }
        val periodWeights = allWeightsSorted.filter { it.dateKey in startDateKey..endDateKey }
        val firstPeriodWeight = periodWeights.firstOrNull()?.weightKg
        val lastPeriodWeight = periodWeights.lastOrNull()?.weightKg
        val periodWeightChange = if (periodWeights.size >= 2 && firstPeriodWeight != null && lastPeriodWeight != null) {
            lastPeriodWeight - firstPeriodWeight
        } else null
        val latestWeight = allWeightsSorted.lastOrNull()?.weightKg ?: profile.currentWeightKg
        val weightForecast = WeightForecaster.forecast(allWeightsSorted, profile.targetWeightKg)

        val todaySummary = summaries.last()

        // Build formatted Persian AI-ready report text
        val text = if (period == ReportPeriod.DAY_1) {
            buildSingleDayReportText(
                dateKey = endDateKey,
                todayDateKey = todayDateKey,
                generatedAtMillis = generatedAtMillis,
                daySummary = todaySummary,
                profile = profile,
                gender = gender,
                activity = activity,
                pace = pace,
                targets = targets,
                mealBudgets = mealBudgets,
                latestWeight = latestWeight,
                allWeightsSorted = allWeightsSorted,
                weightForecast = weightForecast,
                weighInSchedule = weighInSchedule
            )
        } else {
            buildReportText(
                period = period,
                startDateKey = startDateKey,
                endDateKey = endDateKey,
                profile = profile,
                gender = gender,
                activity = activity,
                pace = pace,
                targets = targets,
                latestWeight = latestWeight,
                summaries = summaries,
                loggedCount = loggedCount,
                avgCalories = avgCalories,
                avgEffectiveGoal = avgEffectiveGoal,
                avgBurnedOnFoodDays = avgBurnedOnFoodDays,
                avgNetCalories = avgNetCalories,
                onTargetDays = onTargetDays,
                nearLimitDays = nearLimitDays,
                overLimitDays = overLimitDays,
                underFloorDays = underFloorDays,
                adherencePct = adherencePct,
                minCalDay = minCalDay,
                maxCalDay = maxCalDay,
                avgProtein = avgProtein,
                avgCarbs = avgCarbs,
                avgFat = avgFat,
                actualProteinCalPct = actualProteinCalPct,
                actualCarbsCalPct = actualCarbsCalPct,
                actualFatCalPct = actualFatCalPct,
                avgSugar = avgSugar,
                avgSalt = avgSalt,
                avgTransFat = avgTransFat,
                avgMicronutrients = avgMicronutrients,
                loggedDayMicronutrients = loggedDayMicronutrients,
                mealStats = mealStats,
                topFoods = topFoods,
                waterTrackedDaysCount = waterTrackedDays.size,
                avgWaterGlasses = avgWaterGlasses,
                avgWaterMl = avgWaterMl,
                waterGoalMetDays = waterGoalMetDays,
                waterGoalPct = waterGoalPct,
                periodActivitiesCount = periodActivities.size,
                activeDaysCount = activeDaysCount,
                totalBurnedAll = totalBurnedAll,
                totalMinutesAll = totalMinutesAll,
                totalStepsAll = totalStepsAll,
                avgDailyBurnedAllPeriod = avgDailyBurnedAllPeriod,
                topActivities = topActivities,
                allWeightsSorted = allWeightsSorted,
                periodWeights = periodWeights,
                periodWeightChange = periodWeightChange,
                weightForecast = weightForecast,
                weighInSchedule = weighInSchedule
            )
        }

        return DietReportSummary(
            period = period,
            startDateKey = startDateKey,
            endDateKey = endDateKey,
            generatedAtMillis = generatedAtMillis,
            loggedDaysCount = loggedCount,
            avgCalories = if (period == ReportPeriod.DAY_1) todaySummary.consumedCalories else avgCalories,
            remainingCaloriesToday = todaySummary.remainingCalories,
            avgProteinGrams = if (period == ReportPeriod.DAY_1) todaySummary.proteinGrams else avgProtein,
            avgCarbsGrams = if (period == ReportPeriod.DAY_1) todaySummary.carbsGrams else avgCarbs,
            avgFatGrams = if (period == ReportPeriod.DAY_1) todaySummary.fatGrams else avgFat,
            avgWaterGlasses = if (period == ReportPeriod.DAY_1) todaySummary.waterGlasses.toDouble() else avgWaterGlasses,
            avgBurnedCalories = if (period == ReportPeriod.DAY_1) todaySummary.burnedCalories else avgDailyBurnedAllPeriod,
            adherencePercent = adherencePct,
            periodWeightChangeKg = periodWeightChange,
            dailyNeedsFulfillment = dailyNeedsFulfillment,
            formattedText = text
        )
    }

    @Suppress("LongParameterList")
    private fun buildSingleDayReportText(
        dateKey: String,
        todayDateKey: String,
        generatedAtMillis: Long,
        daySummary: DailySummary,
        profile: UserProfileEntity,
        gender: Gender,
        activity: ActivityLevel,
        pace: WeeklyPace,
        targets: NutritionTargets,
        mealBudgets: Map<MealType, Int>,
        latestWeight: Double,
        allWeightsSorted: List<com.example.data.WeightEntryEntity>,
        weightForecast: WeightForecast,
        weighInSchedule: BiweeklyWeighInSchedule?
    ): String {
        val sb = StringBuilder()
        val fmtInt = PersianTextUtils::formatInt
        val fmtDec = { v: Double -> PersianTextUtils.formatDecimal(v, 1) }
        val nowClock = MovementAnalyzer.formatClockTime(generatedAtMillis, AppLanguage.FA)
        val fullDate = JalaliCalendar.formatFullPersianDate(dateKey)
        val isToday = dateKey == todayDateKey
        val isYesterday = dateKey == JalaliCalendar.addDays(todayDateKey, -1)
        val dayLabel = when {
            isToday -> "امروز"
            isYesterday -> "دیروز"
            else -> "روز $fullDate"
        }

        if (isToday) {
            sb.appendLine("سلام! لطفاً به‌عنوان متخصص تغذیه و رژیم‌درمانی، گزارش لحظه‌ای امروز من در «کالری‌یار» را (از ابتدای روز تا این لحظه) بررسی کن و دقیق بگو تا الان وضعیتم چطور بوده و برای باقیمانده امروز چه بخورم یا چه تغییری بدهم.")
            sb.appendLine()
            sb.appendLine("══════════════════════════════")
            sb.appendLine("📊 گزارش لحظه‌ای امروز (۱ روزه — از شروع روز تا ساعت $nowClock)")
            sb.appendLine("تاریخ: $fullDate")
            sb.appendLine("بازه زمانی: از ساعت ۰۰:۰۰ تا ساعت $nowClock")
            sb.appendLine("══════════════════════════════")
        } else {
            val headerTag = if (isYesterday) "دیروز" else "روز انتخاب‌شده"
            sb.appendLine("سلام! لطفاً به‌عنوان متخصص تغذیه و رژیم‌درمانی، گزارش کامل $dayLabel من در «کالری‌یار» را بررسی کن و دقیق بگو عملکرد آن روزم چطور بوده، چه کمبودها یا اضافه‌مصرف‌هایی داشته و برای روزهای بعد چه اصلاحی انجام بدهم.")
            sb.appendLine()
            sb.appendLine("══════════════════════════════")
            sb.appendLine("📊 گزارش کامل ۱ روزه ($headerTag — $fullDate)")
            sb.appendLine("تاریخ: $fullDate")
            sb.appendLine("بازه زمانی: کل روز (۰۰:۰۰ تا ۲۴:۰۰)")
            sb.appendLine("══════════════════════════════")
        }
        sb.appendLine()

        // 1. Profile & Daily Targets
        sb.appendLine("۱) مشخصات فردی و اهداف روزانه:")
        if (profile.name.isNotBlank()) {
            sb.appendLine("- نام: ${profile.name}")
        }
        sb.appendLine("- جنسیت: ${gender.label} | سن: ${fmtInt(profile.age)} سال | قد: ${fmtDec(profile.heightCm)} سانتی‌متر")
        sb.appendLine("- وزن فعلی: ${fmtDec(latestWeight)} ک‌گ | وزن هدف: ${fmtDec(profile.targetWeightKg)} ک‌گ | BMI: ${fmtDec(targets.bmi.value)} (${targets.bmi.label})")
        sb.appendLine("- سطح فعالیت: ${activity.label} | سرعت هدف: ${pace.label}")
        val dayProteinGoal = daySummary.proteinGoalGrams.takeIf { it > 0 } ?: targets.proteinGrams
        val dayCarbsGoal = daySummary.carbsGoalGrams.takeIf { it > 0 } ?: targets.carbsGrams
        val dayFatGoal = daySummary.fatGoalGrams.takeIf { it > 0 } ?: targets.fatGrams
        sb.appendLine("- هدف کالری پایه روزانه: ${fmtInt(daySummary.baseGoalCalories)} کالری | هدف موثر با ورزش: ${fmtInt(daySummary.effectiveGoalCalories)} کالری (کف ایمن: ${fmtInt(targets.safeFloorCalories)} کالری)")
        sb.appendLine("- هدف ماکروهای روزانه: پروتئین ${fmtInt(dayProteinGoal)} گرم | کربوهیدرات ${fmtInt(dayCarbsGoal)} گرم | چربی ${fmtInt(dayFatGoal)} گرم")
        sb.appendLine("- هدف آب روزانه: ${fmtInt(targets.waterGoalGlasses)} لیوان (${fmtInt(targets.waterGoalMl)} میلی‌لیتر)")
        sb.appendLine()

        // 2. Calorie Balance
        if (isToday) {
            sb.appendLine("۲) تراز کالری امروز تا ساعت $nowClock:")
        } else {
            sb.appendLine("۲) تراز کالری $dayLabel:")
        }
        val effectiveGoal = daySummary.effectiveGoalCalories.coerceAtLeast(1)
        val consumedPct = ((daySummary.consumedCalories.toDouble() / effectiveGoal) * 100.0).roundToInt()
        val netCalories = (daySummary.consumedCalories - daySummary.burnedCalories).coerceAtLeast(0)
        val remaining = daySummary.remainingCalories
        val statusText = when {
            daySummary.consumedCalories == 0 -> if (isToday) "هنوز وعده غذایی ثبت نشده است" else "در این روز وعده غذایی ثبت نشده است"
            remaining < 0 -> "عبور از سقف مجاز (${fmtInt(abs(remaining))} کالری مازاد)"
            consumedPct >= 90 -> "نزدیک به سقف مجاز روزانه"
            daySummary.consumedCalories < targets.safeFloorCalories -> if (isToday) {
                "در جریان روز (هنوز کمتر از کف ایمن — تا پایان روز زمان باقی است)"
            } else {
                "کمتر از حداقل ایمن روزانه (${fmtInt(targets.safeFloorCalories)} کالری)"
            }
            else -> "در محدوده سالم هدف"
        }
        val consumedLabel = if (isToday) "کالری مصرف‌شده تا این لحظه" else "کل کالری مصرف‌شده"
        val netLabel = if (isToday) "کالری خالص تا این لحظه" else "کالری خالص روز"
        sb.appendLine("- $consumedLabel: ${fmtInt(daySummary.consumedCalories)} کالری (${fmtInt(consumedPct)}٪ از هدف موثر ${fmtInt(daySummary.effectiveGoalCalories)})")
        sb.appendLine("- کالری سوزانده‌شده از ورزش و قدم‌ها: ${fmtInt(daySummary.burnedCalories)} کالری")
        sb.appendLine("- $netLabel: ${fmtInt(netCalories)} کالری")
        if (remaining >= 0) {
            if (isToday) {
                sb.appendLine("- کالری باقیمانده تا پایان امروز: ${fmtInt(remaining)} کالری")
            } else {
                sb.appendLine("- کالری مصرف‌نشده نسبت به سقف روزانه: ${fmtInt(remaining)} کالری")
            }
        } else {
            sb.appendLine("- مازاد کالری نسبت به سقف روزانه: +${fmtInt(abs(remaining))} کالری")
        }
        sb.appendLine("- وضعیت: $statusText")
        sb.appendLine()

        // 3. Macros + Remaining Grams
        if (isToday) {
            sb.appendLine("۳) وضعیت درشت‌مغذی‌ها تا این لحظه (پروتئین، کربوهیدرات، چربی):")
        } else {
            sb.appendLine("۳) وضعیت درشت‌مغذی‌های $dayLabel (پروتئین، کربوهیدرات، چربی):")
        }
        val pGoal = (daySummary.proteinGoalGrams.takeIf { it > 0 } ?: targets.proteinGrams).coerceAtLeast(1)
        val cGoal = (daySummary.carbsGoalGrams.takeIf { it > 0 } ?: targets.carbsGrams).coerceAtLeast(1)
        val fGoal = (daySummary.fatGoalGrams.takeIf { it > 0 } ?: targets.fatGrams).coerceAtLeast(1)
        val pPct = ((daySummary.proteinGrams / pGoal) * 100.0).roundToInt()
        val cPct = ((daySummary.carbsGrams / cGoal) * 100.0).roundToInt()
        val fPct = ((daySummary.fatGrams / fGoal) * 100.0).roundToInt()
        val pRem = (pGoal - daySummary.proteinGrams).coerceAtLeast(0.0)
        val cRem = (cGoal - daySummary.carbsGrams).coerceAtLeast(0.0)
        val fRem = (fGoal - daySummary.fatGrams).coerceAtLeast(0.0)
        val macroRemLabel = if (isToday) "باقیمانده" else "کسری نسبت به هدف"

        sb.appendLine("- پروتئین: ${fmtDec(daySummary.proteinGrams)} از ${fmtInt(pGoal)} گرم (${fmtInt(pPct)}٪) | $macroRemLabel: ${fmtDec(pRem)} گرم")
        sb.appendLine("- کربوهیدرات: ${fmtDec(daySummary.carbsGrams)} از ${fmtInt(cGoal)} گرم (${fmtInt(cPct)}٪) | $macroRemLabel: ${fmtDec(cRem)} گرم")
        sb.appendLine("- چربی: ${fmtDec(daySummary.fatGrams)} از ${fmtInt(fGoal)} گرم (${fmtInt(fPct)}٪) | $macroRemLabel: ${fmtDec(fRem)} گرم")

        val daySugar = daySummary.foodLogs.sumOf { it.sugar }
        val daySalt = daySummary.foodLogs.sumOf { it.salt }
        val dayTrans = daySummary.foodLogs.sumOf { it.transFat }
        if (daySugar > 0.05 || daySalt > 0.05 || dayTrans > 0.01) {
            sb.appendLine("- موارد بسته‌بندی $dayLabel: قند ${fmtDec(daySugar)} گرم | نمک ${PersianTextUtils.formatDecimal(daySalt, 2)} گرم | چربی ترانس ${PersianTextUtils.formatDecimal(dayTrans, 2)} گرم")
        }
        sb.appendLine()
        appendMicronutrientsSection(
            sb = sb,
            title = if (isToday) "۳-ب) نیاز روزانه (نمک، مواد معدنی و ویتامین‌ها تا این لحظه):" else "۳-ب) نیاز روزانه (نمک، مواد معدنی و ویتامین‌های $dayLabel):",
            totals = daySummary.micronutrients,
            gender = gender,
            age = profile.age,
            isAverage = false
        )
        sb.appendLine()

        // 4. Exact Meal-by-Meal Food Breakdown
        if (isToday) {
            sb.appendLine("۴) ریز وعده‌ها و غذاهای مصرف‌شده امروز (از ساعت ۰۰:۰۰ تا $nowClock):")
        } else {
            sb.appendLine("۴) ریز وعده‌ها و غذاهای مصرف‌شده در $dayLabel:")
        }
        if (daySummary.foodLogs.isEmpty()) {
            sb.appendLine(if (isToday) "- تا این لحظه هیچ وعده‌ای ثبت نشده است." else "- در این روز هیچ وعده‌ای ثبت نشده است.")
        } else {
            MealType.entries.forEach { meal ->
                val items = daySummary.foodLogs
                    .filter { it.mealType == meal.key }
                    .sortedBy { it.timestamp }
                val mealCal = items.sumOf { it.calories }
                val budget = mealBudgets[meal] ?: 0
                if (items.isEmpty()) {
                    sb.appendLine("- ${meal.label}: ثبت نشده (سهم پیشنهادی: ${fmtInt(budget)} کالری)")
                } else {
                    sb.appendLine("- ${meal.label}: ${fmtInt(mealCal)} از ${fmtInt(budget)} کالری پیشنهادی")
                    items.forEach { log ->
                        val timeStr = if (log.timestamp > 0L) {
                            " [ساعت ${MovementAnalyzer.formatClockTime(log.timestamp, AppLanguage.FA)}]"
                        } else ""
                        val qtyStr = if (log.isQuickAdd) {
                            "ثبت سریع"
                        } else {
                            "${fmtDec(log.quantity)} ${log.unitLabel}"
                        }
                        sb.appendLine("  • ${log.foodName} ($qtyStr) — ${fmtInt(log.calories)} کالری | پ:${fmtDec(log.protein)} ک:${fmtDec(log.carbs)} چ:${fmtDec(log.fat)} گرم$timeStr")
                    }
                }
            }
        }
        sb.appendLine()

        // 5. Hydration
        val waterMl = daySummary.waterGlasses * NutritionCalculator.GLASS_ML
        val waterPct = if (targets.waterGoalGlasses > 0) {
            ((daySummary.waterGlasses.toDouble() / targets.waterGoalGlasses) * 100.0).roundToInt()
        } else 0
        val waterRem = (targets.waterGoalGlasses - daySummary.waterGlasses).coerceAtLeast(0)
        if (isToday) {
            sb.appendLine("۵) وضعیت آب مصرفی امروز تا ساعت $nowClock:")
        } else {
            sb.appendLine("۵) وضعیت آب مصرفی $dayLabel:")
        }
        sb.appendLine("- مصرف‌شده: ${fmtInt(daySummary.waterGlasses)} از ${fmtInt(targets.waterGoalGlasses)} لیوان (${fmtInt(waterMl)} از ${fmtInt(targets.waterGoalMl)} میلی‌لیتر — ${fmtInt(waterPct)}٪)")
        if (isToday) {
            sb.appendLine("- باقیمانده تا تکمیل هدف آب امروز: ${fmtInt(waterRem)} لیوان")
        } else {
            sb.appendLine("- فاصله تا هدف آب روزانه: ${fmtInt(waterRem)} لیوان")
        }
        sb.appendLine()

        // 6. Activities & Steps
        if (isToday) {
            sb.appendLine("۶) فعالیت‌های ورزشی و قدم‌های امروز تا ساعت $nowClock:")
        } else {
            sb.appendLine("۶) فعالیت‌های ورزشی و قدم‌های $dayLabel:")
        }
        if (daySummary.activityLogs.isEmpty()) {
            sb.appendLine(if (isToday) "- تا این لحظه فعالیت یا قدمی برای امروز ثبت نشده است." else "- در این روز فعالیت یا قدمی ثبت نشده است.")
        } else {
            val totalMins = daySummary.activityLogs.sumOf { it.minutes }
            val totalSteps = daySummary.activityLogs.sumOf { it.steps }
            sb.appendLine("- مجموع کالری سوزانده‌شده $dayLabel: ${fmtInt(daySummary.burnedCalories)} کالری | زمان کل: ${fmtInt(totalMins)} دقیقه | قدم‌ها: ${fmtInt(totalSteps)} قدم")
            daySummary.activityLogs.sortedBy { it.timestamp }.forEach { act ->
                val timeStr = if (act.timestamp > 0L) {
                    " [ساعت ${MovementAnalyzer.formatClockTime(act.timestamp, AppLanguage.FA)}]"
                } else ""
                val details = buildList {
                    if (act.minutes > 0) add("${fmtInt(act.minutes)} دقیقه")
                    if (act.steps > 0) add("${fmtInt(act.steps)} قدم")
                }.joinToString(" • ")
                val detailSuffix = if (details.isNotEmpty()) " ($details)" else ""
                sb.appendLine("  • ${act.name}$detailSuffix — +${fmtInt(act.caloriesBurned)} کالری$timeStr")
            }
        }
        sb.appendLine()

        // 7. Weight Context
        sb.appendLine("۷) وضعیت وزن و روند اخیر:")
        val dayWeightEntry = allWeightsSorted.lastOrNull { it.dateKey == dateKey }
        if (dayWeightEntry != null) {
            val notePart = if (dayWeightEntry.note.isNotBlank()) " (${dayWeightEntry.note})" else ""
            sb.appendLine("- وزن ثبت‌شده در $dayLabel: ${fmtDec(dayWeightEntry.weightKg)} ک‌گ$notePart")
        }
        val totalSinceStart = latestWeight - profile.startWeightKg
        sb.appendLine("- تغییر کل از شروع رژیم: ${PersianTextUtils.formatSignedWeightDelta(totalSinceStart)} (از ${fmtDec(profile.startWeightKg)} به ${fmtDec(latestWeight)} ک‌گ)")
        if (weightForecast.status == ForecastStatus.ON_TRACK) {
            sb.appendLine("- نرخ ۷ روز اخیر: ${PersianTextUtils.formatSignedWeightDelta(weightForecast.weeklyRateKg)} در هفته")
        }
        if (weighInSchedule != null && weighInSchedule.enabled && weighInSchedule.nextDueDateKey.isNotBlank()) {
            sb.appendLine("- موعد بعدی وزن‌کشی دوهفتگی: ${JalaliCalendar.formatFullPersianDate(weighInSchedule.nextDueDateKey)} (${weighInSchedule.persianWeekdayName})")
        }

        sb.appendLine()
        sb.appendLine("══════════════════════════════")
        if (isToday) {
            sb.appendLine("لطفاً بر اساس عملکرد امروزم تا ساعت $nowClock به من بگو:")
            sb.appendLine("۱. تا این لحظه وضعیت کالری، پروتئین، کربوهیدرات، چربی، آب و تحرکم چطور بوده است؟")
            sb.appendLine("۲. برای باقیمانده امروز دقیقاً چه وعده یا میان‌وعده ایرانی (با مقدار مشخص) بخورم تا کمبود پروتئین/کالری جبران شود و از سقف مجاز عبور نکنم؟")
            sb.appendLine("۳. اگر امروز اشتباه تغذیه‌ای داشته‌ام، چطور تا پایان شب آن را متعادل کنم؟")
        } else {
            sb.appendLine("لطفاً بر اساس عملکرد $dayLabel من به من بگو:")
            sb.appendLine("۱. وضعیت کالری، پروتئین، کربوهیدرات، چربی، آب و تحرکم در این روز چطور بوده است؟")
            sb.appendLine("۲. مهم‌ترین ایراد یا نقطه قوت تغذیه‌ای این روز چه بوده و اگر کمبود یا اضافه‌مصرف داشته‌ام چطور در روزهای بعد جبرانش کنم؟")
            sb.appendLine("۳. برای بهتر شدن وعده‌های مشابه در روزهای آینده چه جایگزین ایرانی و کاربردی پیشنهاد می‌دهی؟")
        }

        return sb.toString().trimEnd()
    }

    @Suppress("LongParameterList")
    private fun buildReportText(
        period: ReportPeriod,
        startDateKey: String,
        endDateKey: String,
        profile: UserProfileEntity,
        gender: Gender,
        activity: ActivityLevel,
        pace: WeeklyPace,
        targets: NutritionTargets,
        latestWeight: Double,
        summaries: List<DailySummary>,
        loggedCount: Int,
        avgCalories: Int,
        avgEffectiveGoal: Int,
        avgBurnedOnFoodDays: Int,
        avgNetCalories: Int,
        onTargetDays: Int,
        nearLimitDays: Int,
        overLimitDays: Int,
        underFloorDays: Int,
        adherencePct: Int,
        minCalDay: DailySummary?,
        maxCalDay: DailySummary?,
        avgProtein: Double,
        avgCarbs: Double,
        avgFat: Double,
        actualProteinCalPct: Int,
        actualCarbsCalPct: Int,
        actualFatCalPct: Int,
        avgSugar: Double,
        avgSalt: Double,
        avgTransFat: Double,
        avgMicronutrients: com.example.data.MicronutrientTotals,
        loggedDayMicronutrients: List<com.example.data.MicronutrientTotals>,
        mealStats: Map<MealType, Triple<Int, Int, Int>>,
        topFoods: List<Triple<String, Int, Int>>,
        waterTrackedDaysCount: Int,
        avgWaterGlasses: Double,
        avgWaterMl: Int,
        waterGoalMetDays: Int,
        waterGoalPct: Int,
        periodActivitiesCount: Int,
        activeDaysCount: Int,
        totalBurnedAll: Int,
        totalMinutesAll: Int,
        totalStepsAll: Int,
        avgDailyBurnedAllPeriod: Int,
        topActivities: List<Triple<String, Int, Int>>,
        allWeightsSorted: List<com.example.data.WeightEntryEntity>,
        periodWeights: List<com.example.data.WeightEntryEntity>,
        periodWeightChange: Double?,
        weightForecast: WeightForecast,
        weighInSchedule: BiweeklyWeighInSchedule?
    ): String {
        val sb = StringBuilder()
        val fmtInt = PersianTextUtils::formatInt
        val fmtDec = { v: Double -> PersianTextUtils.formatDecimal(v, 1) }

        sb.appendLine("سلام! لطفاً به‌عنوان متخصص تغذیه و رژیم‌درمانی، گزارش کامل عملکرد رژیم غذایی من در «کالری‌یار» را بررسی کن و دقیق بگو مشکل رژیمم چیست، چه کمبودها یا اضافه‌مصرف‌هایی دارم و برای رسیدن سریع‌تر و سالم‌تر به هدفم چه تغییراتی بدهم.")
        sb.appendLine()
        sb.appendLine("══════════════════════════════")
        sb.appendLine("📊 گزارش جامع تغذیه و تناسب اندام (${period.fullLabel})")
        sb.appendLine("بازه زمانی: ${JalaliCalendar.formatFullPersianDate(startDateKey)} تا ${JalaliCalendar.formatFullPersianDate(endDateKey)}")
        sb.appendLine("══════════════════════════════")
        sb.appendLine()

        // 1. User Profile & Goals
        sb.appendLine("۱) مشخصات فردی و اهداف رژیم:")
        if (profile.name.isNotBlank()) {
            sb.appendLine("- نام: ${profile.name}")
        }
        sb.appendLine("- جنسیت: ${gender.label} | سن: ${fmtInt(profile.age)} سال | قد: ${fmtDec(profile.heightCm)} سانتی‌متر")
        sb.appendLine("- وزن شروع: ${fmtDec(profile.startWeightKg)} ک‌گ | وزن فعلی: ${fmtDec(latestWeight)} ک‌گ | وزن هدف: ${fmtDec(profile.targetWeightKg)} ک‌گ")
        val distToGoal = latestWeight - profile.targetWeightKg
        val distLabel = when {
            abs(distToGoal) < 0.1 -> "رسیده به وزن هدف"
            distToGoal > 0 -> "${fmtDec(distToGoal)} کیلوگرم تا کاهش به هدف"
            else -> "${fmtDec(abs(distToGoal))} کیلوگرم تا افزایش به هدف"
        }
        sb.appendLine("- فاصله باقیمانده تا هدف: $distLabel")
        sb.appendLine("- شاخص توده بدنی (BMI): ${fmtDec(targets.bmi.value)} (${targets.bmi.label})")
        sb.appendLine("- سوخت‌وساز پایه (BMR): ${fmtInt(targets.bmr)} کالری | مصرف کل روزانه (TDEE): ${fmtInt(targets.tdee)} کالری")
        sb.appendLine("- سطح فعالیت پایه: ${activity.label} | سرعت انتخابی: ${pace.label} (${pace.subtitle})")
        sb.appendLine("- هدف کالری روزانه پایه: ${fmtInt(targets.effectiveBaseCalories)} کالری (حداقل ایمن: ${fmtInt(targets.safeFloorCalories)} کالری)")
        sb.appendLine("- سهم هدف ماکروها: پروتئین ${fmtInt(targets.proteinGrams)} گرم (${fmtInt(targets.proteinPct)}٪) | کربوهیدرات ${fmtInt(targets.carbsGrams)} گرم (${fmtInt(targets.carbsPct)}٪) | چربی ${fmtInt(targets.fatGrams)} گرم (${fmtInt(targets.fatPct)}٪)")
        sb.appendLine("- هدف آب روزانه: ${fmtInt(targets.waterGoalGlasses)} لیوان (${fmtInt(targets.waterGoalMl)} میلی‌لیتر)")
        sb.appendLine()

        // 2. Calorie Summary & Adherence
        sb.appendLine("۲) خلاصه کالری و پایبندی به برنامه:")
        sb.appendLine("- روزهای دارای ثبت غذا: ${fmtInt(loggedCount)} روز از ${fmtInt(period.days)} روز")
        if (loggedCount == 0) {
            sb.appendLine("- در این بازه زمانی هنوز غذایی ثبت نشده است.")
        } else {
            val diffFromGoal = avgCalories - avgEffectiveGoal
            val diffStr = if (diffFromGoal >= 0) "+${fmtInt(diffFromGoal)}" else "-${fmtInt(abs(diffFromGoal))}"
            sb.appendLine("- میانگین کالری مصرفی روزانه: ${fmtInt(avgCalories)} کالری (تفاوت با میانگین هدف موثر ${fmtInt(avgEffectiveGoal)}: $diffStr کالری)")
            sb.appendLine("- میانگین کالری خالص روزانه (مصرفی منهای ورزش): ${fmtInt(avgNetCalories)} کالری")
            sb.appendLine("- درصد پایبندی به سقف کالری: ${fmtInt(adherencePct)}٪")
            sb.appendLine("- تفکیک روزها: ${fmtInt(onTargetDays)} روز در محدوده هدف (شامل ${fmtInt(nearLimitDays)} روز نزدیک سقف) | ${fmtInt(overLimitDays)} روز بالاتر از هدف")
            if (underFloorDays > 0) {
                sb.appendLine("- هشدار کم‌خوری: ${fmtInt(underFloorDays)} روز مصرف کمتر از حداقل ایمن (${fmtInt(targets.safeFloorCalories)} کالری)")
            }
            if (minCalDay != null && maxCalDay != null) {
                sb.appendLine("- کمترین مصرف: ${fmtInt(minCalDay.consumedCalories)} کالری (${JalaliCalendar.formatShortPersianDate(minCalDay.dateKey)}) | بیشترین مصرف: ${fmtInt(maxCalDay.consumedCalories)} کالری (${JalaliCalendar.formatShortPersianDate(maxCalDay.dateKey)})")
            }
        }
        sb.appendLine()

        // 3. Macros Breakdown
        sb.appendLine("۳) تحلیل درشت‌مغذی‌ها (پروتئین، کربوهیدرات، چربی):")
        if (loggedCount == 0) {
            sb.appendLine("- داده‌ای برای محاسبه ماکروها در این بازه ثبت نشده است.")
        } else {
            val effectiveMacroGoals = NutritionCalculator.calculateMacroTargets(
                totalCalories = avgEffectiveGoal,
                proteinPct = targets.proteinPct,
                carbsPct = targets.carbsPct,
                fatPct = targets.fatPct
            )
            val pGoalPeriod = effectiveMacroGoals.proteinGrams.coerceAtLeast(1)
            val cGoalPeriod = effectiveMacroGoals.carbsGrams.coerceAtLeast(1)
            val fGoalPeriod = effectiveMacroGoals.fatGrams.coerceAtLeast(1)
            val pGoalPct = ((avgProtein / pGoalPeriod) * 100.0).roundToInt()
            val cGoalPct = ((avgCarbs / cGoalPeriod) * 100.0).roundToInt()
            val fGoalPct = ((avgFat / fGoalPeriod) * 100.0).roundToInt()
            val proteinPerKg = avgProtein / latestWeight.coerceAtLeast(30.0)

            sb.appendLine("- پروتئین: میانگین ${fmtDec(avgProtein)} گرم/روز (${fmtInt(pGoalPct)}٪ از هدف ${fmtInt(pGoalPeriod)} گرم | ${fmtInt(actualProteinCalPct)}٪ از کل کالری | ${PersianTextUtils.formatDecimal(proteinPerKg, 2)} گرم به ازای هر کیلو وزن)")
            sb.appendLine("- کربوهیدرات: میانگین ${fmtDec(avgCarbs)} گرم/روز (${fmtInt(cGoalPct)}٪ از هدف ${fmtInt(cGoalPeriod)} گرم | ${fmtInt(actualCarbsCalPct)}٪ از کل کالری)")
            sb.appendLine("- چربی: میانگین ${fmtDec(avgFat)} گرم/روز (${fmtInt(fGoalPct)}٪ از هدف ${fmtInt(fGoalPeriod)} گرم | ${fmtInt(actualFatCalPct)}٪ از کل کالری)")
            if (avgSugar > 0.05 || avgSalt > 0.05 || avgTransFat > 0.01) {
                sb.appendLine("- موارد ثبت‌شده از غذاهای بسته‌بندی (میانگین روزانه): قند ${fmtDec(avgSugar)} گرم | نمک ${PersianTextUtils.formatDecimal(avgSalt, 2)} گرم | چربی ترانس ${PersianTextUtils.formatDecimal(avgTransFat, 2)} گرم")
            }
            sb.appendLine()
            appendMicronutrientsSection(
                sb = sb,
                title = "۳-ب) نیاز روزانه در این بازه (میانگین دریافت روزانه نمک، مواد معدنی و ویتامین‌ها در ${fmtInt(loggedCount)} روز ثبت‌شده):",
                totals = avgMicronutrients,
                gender = gender,
                age = profile.age,
                isAverage = true,
                dayTotalsList = loggedDayMicronutrients
            )
        }
        sb.appendLine()

        // 4. Meal Distribution
        sb.appendLine("۴) توزیع کالری در وعده‌های غذایی (میانگین در روزهای ثبت‌شده):")
        MealType.entries.forEach { meal ->
            val (avgMealCal, daysWithMeal, budget) = mealStats[meal] ?: Triple(0, 0, 0)
            sb.appendLine("- ${meal.label}: میانگین ${fmtInt(avgMealCal)} کالری (سهم پیشنهادی: ${fmtInt(budget)} کالری | ثبت‌شده در ${fmtInt(daysWithMeal)} از ${fmtInt(loggedCount)} روز)")
        }
        sb.appendLine()

        // 5. Top Frequent Foods
        sb.appendLine("۵) پرتکرارترین غذاهای مصرف‌شده در این بازه:")
        if (topFoods.isEmpty()) {
            sb.appendLine("- موردی ثبت نشده است.")
        } else {
            topFoods.forEachIndexed { idx, (name, count, totalKcal) ->
                sb.appendLine("${fmtInt(idx + 1)}. $name — ${fmtInt(count)} بار (مجموع ${fmtInt(totalKcal)} کالری)")
            }
        }
        sb.appendLine()

        // 6. Hydration
        sb.appendLine("۶) وضعیت مصرف آب:")
        sb.appendLine("- میانگین مصرف آب: ${fmtDec(avgWaterGlasses)} لیوان (${fmtInt(avgWaterMl)} میلی‌لیتر در روز) — معادل ${fmtInt(waterGoalPct)}٪ از هدف روزانه")
        sb.appendLine("- تعداد روزهای رسیدن به هدف آب: ${fmtInt(waterGoalMetDays)} روز (از ${fmtInt(waterTrackedDaysCount)} روز فعال)")
        sb.appendLine()

        // 7. Exercise & Movement
        sb.appendLine("۷) ورزش، تحرک و کالری‌سوزی:")
        sb.appendLine("- روزهای دارای فعالیت ورزشی: ${fmtInt(activeDaysCount)} روز از ${fmtInt(period.days)} روز (${fmtInt(periodActivitiesCount)} جلسه ثبت‌شده)")
        sb.appendLine("- مجموع کالری سوزانده‌شده: ${fmtInt(totalBurnedAll)} کالری (میانگین ${fmtInt(avgDailyBurnedAllPeriod)} کالری در کل بازه)")
        if (totalMinutesAll > 0 || totalStepsAll > 0) {
            sb.appendLine("- مجموع زمان ورزش: ${fmtInt(totalMinutesAll)} دقیقه | مجموع قدم‌های ثبت‌شده: ${fmtInt(totalStepsAll)} قدم")
        }
        if (topActivities.isNotEmpty()) {
            val actsText = topActivities.joinToString("، ") { "${it.first} (${fmtInt(it.second)} بار)" }
            sb.appendLine("- بیشترین فعالیت‌ها: $actsText")
        }
        sb.appendLine()

        // 8. Weight Trajectory, Biweekly Weigh-In Schedule & Detailed Weight History
        sb.appendLine("۸) روند تغییر وزن، برنامه وزن‌کشی و پیش‌بینی رسیدن به هدف:")
        if (weighInSchedule != null && weighInSchedule.enabled) {
            val nextDueStr = if (weighInSchedule.nextDueDateKey.isNotBlank()) {
                JalaliCalendar.formatFullPersianDate(weighInSchedule.nextDueDateKey)
            } else "-"
            sb.appendLine("- برنامه وزن‌کشی دوهفتگی (الزامی): هر دو هفته یک‌بار روز ${weighInSchedule.persianWeekdayName} | موعد بعدی: $nextDueStr")
        }
        val totalSinceStart = latestWeight - profile.startWeightKg
        sb.appendLine("- تغییر وزن کل از شروع رژیم: ${PersianTextUtils.formatSignedWeightDelta(totalSinceStart)} (از ${fmtDec(profile.startWeightKg)} به ${fmtDec(latestWeight)} ک‌گ)")
        sb.appendLine("- تعداد ثبت وزن در این بازه: ${fmtInt(periodWeights.size)} بار (کل ثبت‌های تاریخچه: ${fmtInt(allWeightsSorted.size)} بار)")
        if (periodWeightChange != null) {
            sb.appendLine("- تغییر وزن در این بازه: ${PersianTextUtils.formatSignedWeightDelta(periodWeightChange)} (از ${fmtDec(periodWeights.first().weightKg)} به ${fmtDec(periodWeights.last().weightKg)} ک‌گ)")
        }
        if (periodWeights.size >= 2) {
            val minW = periodWeights.minBy { it.weightKg }
            val maxW = periodWeights.maxBy { it.weightKg }
            sb.appendLine("- کمترین و بیشترین وزن در بازه: کمترین ${fmtDec(minW.weightKg)} ک‌گ (${JalaliCalendar.formatShortPersianDate(minW.dateKey)}) | بیشترین ${fmtDec(maxW.weightKg)} ک‌گ (${JalaliCalendar.formatShortPersianDate(maxW.dateKey)})")
        }
        when (weightForecast.status) {
            ForecastStatus.ON_TRACK -> {
                val eta = weightForecast.estimatedArrivalDateKey?.let { JalaliCalendar.formatFullPersianDate(it) } ?: "-"
                sb.appendLine("- نرخ تغییر ۷ روز اخیر: ${PersianTextUtils.formatSignedWeightDelta(weightForecast.weeklyRateKg)} در هفته | تاریخ تخمینی رسیدن به هدف: $eta")
            }
            ForecastStatus.GOAL_REACHED -> sb.appendLine("- وضعیت هدف وزن: به وزن هدف رسیده‌اید.")
            ForecastStatus.MOVING_AWAY -> sb.appendLine("- هشدار روند وزن: نرخ ۷ روز اخیر (${PersianTextUtils.formatSignedWeightDelta(weightForecast.weeklyRateKg)} در هفته) خلاف جهت وزن هدف است.")
            ForecastStatus.STABLE_NO_TREND -> sb.appendLine("- روند وزن ۷ روز اخیر: تقریباً ثابت (استپ وزنی).")
            ForecastStatus.INSUFFICIENT_DATA -> sb.appendLine("- روند ۷ روز اخیر: داده کافی برای محاسبه نرخ تغییر وجود ندارد.")
        }
        val historyForReport = if (periodWeights.size >= 2) periodWeights.takeLast(14) else allWeightsSorted.takeLast(14)
        if (historyForReport.isNotEmpty()) {
            val headerNote = if (periodWeights.size >= 2) "جدول تاریخچه وزن‌های ثبت‌شده در بازه:" else "جدول آخرین وزن‌های ثبت‌شده:"
            sb.appendLine("- $headerNote")
            historyForReport.forEachIndexed { idx, entry ->
                val deltaStr = if (idx > 0) {
                    " (${PersianTextUtils.formatSignedWeightDelta(entry.weightKg - historyForReport[idx - 1].weightKg)})"
                } else ""
                val noteStr = if (entry.note.isNotBlank()) " — ${entry.note}" else ""
                sb.appendLine("  • ${JalaliCalendar.formatFullPersianDate(entry.dateKey)}: ${fmtDec(entry.weightKg)} ک‌گ$deltaStr$noteStr")
            }
        }
        sb.appendLine()

        // 9. Chronological Log / Monthly Breakdown
        if (period.days <= 30) {
            sb.appendLine("۹) خلاصه روزبه‌روز (روزهای دارای ثبت):")
            val activeSummaries = summaries.filter { it.consumedCalories > 0 || it.burnedCalories > 0 || it.waterGlasses > 0 }
            if (activeSummaries.isEmpty()) {
                sb.appendLine("- رکورد روزانه‌ای در این بازه ثبت نشده است.")
            } else {
                activeSummaries.forEach { d ->
                    sb.appendLine(formatCompactDayLine(d))
                }
            }
        } else {
            sb.appendLine("۹) روند ماهانه در بازه ${period.shortLabel}:")
            val chunkSize = 30
            summaries.chunked(chunkSize).forEachIndexed { idx, chunk ->
                val chunkFoodDays = chunk.filter { it.consumedCalories > 0 }
                val cStart = JalaliCalendar.formatShortPersianDate(chunk.first().dateKey)
                val cEnd = JalaliCalendar.formatShortPersianDate(chunk.last().dateKey)
                if (chunkFoodDays.isEmpty()) {
                    sb.appendLine("- دوره ${fmtInt(idx + 1)} ($cStart تا $cEnd): بدون ثبت غذا")
                } else {
                    val cCal = chunkFoodDays.map { it.consumedCalories }.average().roundToInt()
                    val cPro = chunkFoodDays.map { it.proteinGrams }.average()
                    val cCarb = chunkFoodDays.map { it.carbsGrams }.average()
                    val cFat = chunkFoodDays.map { it.fatGrams }.average()
                    val cWater = chunk.filter { it.waterGlasses > 0 || it.consumedCalories > 0 }.map { it.waterGlasses }.let {
                        if (it.isNotEmpty()) it.average() else 0.0
                    }
                    val cBurn = chunk.sumOf { it.burnedCalories }
                    sb.appendLine("- دوره ${fmtInt(idx + 1)} ($cStart تا $cEnd | ${fmtInt(chunkFoodDays.size)} روز ثبت): میانگین ${fmtInt(cCal)} کالری | پ:${fmtDec(cPro)} ک:${fmtDec(cCarb)} چ:${fmtDec(cFat)} گرم | آب:${fmtDec(cWater)} لیوان | کل ورزش:${fmtInt(cBurn)} کالری")
                }
            }
            val recentActive = summaries.takeLast(7).filter { it.consumedCalories > 0 || it.burnedCalories > 0 || it.waterGlasses > 0 }
            if (recentActive.isNotEmpty()) {
                sb.appendLine()
                sb.appendLine("جزئیات ۷ روز اخیر:")
                recentActive.forEach { d -> sb.appendLine(formatCompactDayLine(d)) }
            }
        }

        sb.appendLine()
        sb.appendLine("══════════════════════════════")
        sb.appendLine("لطفاً بر اساس اعداد بالا به من بگو:")
        sb.appendLine("۱. مهم‌ترین ایرادها و نقاط ضعف رژیم فعلی من چیست؟ (کالری، نسبت پروتئین/کربوهیدرات/چربی، نیاز روزانه نمک/مواد معدنی/ویتامین‌ها، وعده‌ها و غذاهای پرتکرار)")
        sb.appendLine("۲. آیا بین کالری مصرفی، فعالیت بدنی و تغییر وزن من تناقض یا نشانه استپ وزنی وجود دارد؟")
        sb.appendLine("۳. ۵ اقدام مشخص، کاربردی و متناسب با سفره ایرانی برای بهبود عملکردم در هفته آینده پیشنهاد بده.")

        return sb.toString().trimEnd()
    }

    private fun formatCompactDayLine(d: DailySummary): String {
        val dateStr = JalaliCalendar.formatShortPersianDate(d.dateKey)
        val calStr = "${PersianTextUtils.formatInt(d.consumedCalories)}/${PersianTextUtils.formatInt(d.effectiveGoalCalories)}"
        val p = PersianTextUtils.formatDecimal(d.proteinGrams, 0)
        val c = PersianTextUtils.formatDecimal(d.carbsGrams, 0)
        val f = PersianTextUtils.formatDecimal(d.fatGrams, 0)
        val burn = PersianTextUtils.formatInt(d.burnedCalories)
        val water = PersianTextUtils.formatInt(d.waterGlasses)
        return "• $dateStr: کالری $calStr | پروتئین ${p}گ، کربو ${c}گ، چربی ${f}گ | ورزش $burn | آب $water لیوان"
    }

    private fun appendMicronutrientsSection(
        sb: StringBuilder,
        title: String,
        totals: com.example.data.MicronutrientTotals,
        gender: Gender,
        age: Int,
        isAverage: Boolean,
        dayTotalsList: List<com.example.data.MicronutrientTotals> = emptyList()
    ) {
        val targets = MicronutrientHelper.dailyTargets(gender, age)
        val fmtInt = PersianTextUtils::formatInt
        val prefix = if (isAverage) "میانگین " else ""
        sb.appendLine(title)
        if (!totals.hasAnyMicronutrients() && totals.saltG <= 0.0) {
            sb.appendLine("- اطلاعات ریزمغذی برای غذاهای این بازه ثبت نشده است.")
            return
        }

        val summary = MicronutrientHelper.summarizeFulfillment(totals, gender, age)
        sb.appendLine("- خلاصه تأمین نیاز روزانه (${fmtInt(summary.totalEssentialCount)} ماده معدنی و ویتامین اصلی): میانگین ${fmtInt(summary.avgFulfillmentPercent)}٪ | تأمین مناسب (≥۸۰٪) در ${fmtInt(summary.metTargetCount)} از ${fmtInt(summary.totalEssentialCount)} مورد")

        fun formatTargetLine(t: MicronutrientTarget): String {
            val valNum = t.selector(totals)
            val valStr = PersianTextUtils.formatDecimal(valNum, t.decimals)
            val needDec = if (t.dailyNeed % 1.0 == 0.0) 0 else t.decimals
            val needStr = PersianTextUtils.formatDecimal(t.dailyNeed, needDec)
            val pct = ((valNum / t.dailyNeed.coerceAtLeast(0.001)) * 100.0).roundToInt()
            val limitLabel = if (t.isUpperLimit) "سقف مجاز " else "نیاز "
            val warn = if (t.isUpperLimit && pct > 100) " [هشدار: بالاتر از حد مجاز!]" else ""
            val daysPart = if (isAverage && dayTotalsList.isNotEmpty()) {
                val totalDays = dayTotalsList.size
                if (t.isUpperLimit) {
                    val overDays = dayTotalsList.count { d ->
                        t.dailyNeed > 0.0 && (t.selector(d) / t.dailyNeed) > 1.0
                    }
                    if (overDays > 0) " | بالاتر از سقف در ${fmtInt(overDays)} از ${fmtInt(totalDays)} روز"
                    else " | در محدوده مجاز در همه ${fmtInt(totalDays)} روز"
                } else {
                    val metDays = dayTotalsList.count { d ->
                        t.dailyNeed > 0.0 && (t.selector(d) / t.dailyNeed) >= 0.80
                    }
                    " | تأمین ≥۸۰٪ در ${fmtInt(metDays)} از ${fmtInt(totalDays)} روز"
                }
            } else ""
            return "  • ${t.labelFa}: $prefix$valStr از $limitLabel$needStr ${t.unitFa} (${fmtInt(pct)}٪)$daysPart$warn"
        }

        targets.filter { it.group == NutrientGroup.SALT }.forEach { sb.appendLine(formatTargetLine(it)) }
        sb.appendLine("- مواد معدنی (۱۱ مورد):")
        targets.filter { it.group == NutrientGroup.MINERAL }.forEach { sb.appendLine(formatTargetLine(it)) }
        sb.appendLine("- ویتامین‌ها (۱۳ مورد):")
        targets.filter { it.group == NutrientGroup.VITAMIN }.forEach { sb.appendLine(formatTargetLine(it)) }
    }
}
