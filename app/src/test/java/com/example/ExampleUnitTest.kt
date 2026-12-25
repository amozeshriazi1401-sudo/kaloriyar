package com.example

import com.example.data.ActivityLevel
import com.example.data.Gender
import com.example.data.UserProfileEntity
import com.example.data.WeeklyPace
import com.example.utils.JalaliCalendar
import com.example.utils.NutritionCalculator
import com.example.utils.PersianTextUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun jalaliRoundTripAndKnownDatesAreExact() {
        // 2026-11-27 is 1405-09-06 (6 Azar 1405)
        val j = JalaliCalendar.gregorianToJalali(2026, 11, 27)
        assertEquals(1405, j.year)
        assertEquals(9, j.month)
        assertEquals(6, j.day)

        val g = JalaliCalendar.jalaliToGregorian(1405, 9, 6)
        assertEquals(2026, g.year)
        assertEquals(11, g.month)
        assertEquals(27, g.day)
    }

    @Test
    fun persianDigitsAndNormalizationWork() {
        assertEquals("72.5", PersianTextUtils.sanitizeNumericInput("۷۲٫۵", allowDecimal = true))
        assertEquals("1405", PersianTextUtils.toEnglishDigits("١٤٠٥"))
        assertEquals("قورمهسبزی", PersianTextUtils.normalizePersian("قورمه‌سبزي"))
        assertEquals("کباب کوبیده", PersianTextUtils.normalizePersian("كباب كوبيده"))
    }

    @Test
    fun mifflinStJeorAndSafeFloorWork() {
        val maleBmr = NutritionCalculator.calculateBmr(Gender.MALE, 80.0, 180.0, 30)
        // 800 + 1125 - 150 + 5 = 1780
        assertEquals(1780, maleBmr)

        val femaleProfile = UserProfileEntity(
            gender = Gender.FEMALE.key,
            age = 30,
            heightCm = 155.0,
            currentWeightKg = 50.0,
            targetWeightKg = 45.0,
            weeklyPace = WeeklyPace.FAST.key,
            activityLevel = ActivityLevel.SEDENTARY.key
        )
        val targets = NutritionCalculator.calculateTargets(femaleProfile)
        assertTrue(targets.recommendedCalories >= NutritionCalculator.SAFE_FLOOR_FEMALE)
        assertEquals(NutritionCalculator.SAFE_FLOOR_FEMALE, targets.recommendedCalories)
    }

    @Test
    fun bundledJsonDatabasesParseCleanly() {
        val moshi = com.squareup.moshi.Moshi.Builder()
            .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()

        val foodsFile = java.io.File("src/main/assets/foods.json")
        val foodsType = com.squareup.moshi.Types.newParameterizedType(List::class.java, com.example.data.FoodItem::class.java)
        val foods = moshi.adapter<List<com.example.data.FoodItem>>(foodsType).fromJson(foodsFile.readText())
        assertTrue((foods?.size ?: 0) >= 90)
        assertTrue(foods!!.all { it.units.isNotEmpty() && it.name.isNotBlank() })

        val actsFile = java.io.File("src/main/assets/activities.json")
        val actsType = com.squareup.moshi.Types.newParameterizedType(List::class.java, com.example.data.ActivityCatalogItem::class.java)
        val acts = moshi.adapter<List<com.example.data.ActivityCatalogItem>>(actsType).fromJson(actsFile.readText())
        assertTrue((acts?.size ?: 0) >= 20)
        assertTrue(acts!!.all { it.met > 0.0 && it.name.isNotBlank() })
    }

    @Test
    fun mealSuggesterRespectsRemainingCaloriesBudget() {
        val moshi = com.squareup.moshi.Moshi.Builder()
            .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()
        val foodsFile = java.io.File("src/main/assets/foods.json")
        val foodsType = com.squareup.moshi.Types.newParameterizedType(List::class.java, com.example.data.FoodItem::class.java)
        val foods = moshi.adapter<List<com.example.data.FoodItem>>(foodsType).fromJson(foodsFile.readText())!!

        val lunchBudget = 450
        val lunchSuggestions = com.example.utils.MealSuggester.suggestMeals(
            foods = foods,
            remainingCalories = lunchBudget,
            mealType = com.example.data.MealType.LUNCH,
            remainingProteinGrams = 30.0
        )
        assertTrue(lunchSuggestions.isNotEmpty())
        assertTrue(lunchSuggestions.all { it.calories in 1..lunchBudget })

        val smallSnackBudget = 120
        val snackSuggestions = com.example.utils.MealSuggester.suggestMeals(
            foods = foods,
            remainingCalories = smallSnackBudget,
            mealType = com.example.data.MealType.SNACK
        )
        assertTrue(snackSuggestions.isNotEmpty())
        assertTrue(snackSuggestions.all { it.calories in 1..smallSnackBudget })

        val ultraLight = com.example.utils.MealSuggester.suggestUltraLightPicks(foods)
        assertTrue(ultraLight.isNotEmpty())
        assertTrue(ultraLight.all { it.calories <= 65 })
    }

    @Test
    fun weeklyReportAnalyzerCalculatesAverageAndAdherence() {
        val keys = JalaliCalendar.getLastNDaysKeys(7, "2026-11-28")
        val summaries = keys.mapIndexed { idx, key ->
            val consumed = if (idx < 6) 1750 else 0 // 6 days logged right on target
            com.example.viewmodel.DailySummary(
                dateKey = key,
                consumedCalories = consumed,
                burnedCalories = 0,
                baseGoalCalories = 1800,
                effectiveGoalCalories = 1800,
                remainingCalories = 1800 - consumed,
                proteinGrams = 90.0,
                carbsGrams = 180.0,
                fatGrams = 55.0,
                waterGlasses = 8,
                foodLogs = emptyList(),
                activityLogs = emptyList()
            )
        }
        val report = com.example.utils.WeeklyReportAnalyzer.analyze(summaries, 1800)
        assertEquals(6, report.loggedDaysCount)
        assertEquals(6, report.onTargetDaysCount)
        assertEquals(1750, report.averageCalories)
        assertTrue(report.adherencePercent >= 80)
        assertEquals(3, report.tier)
        assertTrue(report.motivationalMessage.isNotBlank())
    }

    @Test
    fun mealBudgetsSumToDailyGoal() {
        val budgets = NutritionCalculator.calculateMealBudgets(1800)
        assertEquals(1800, budgets.values.sum())
        assertEquals(450, budgets[com.example.data.MealType.BREAKFAST])
        assertEquals(630, budgets[com.example.data.MealType.LUNCH])
        assertEquals(450, budgets[com.example.data.MealType.DINNER])
        assertEquals(270, budgets[com.example.data.MealType.SNACK])
    }

    @Test
    fun weightForecasterEstimatesArrivalFromSevenDayTrend() {
        assertEquals(7, JalaliCalendar.daysBetween("2026-11-21", "2026-11-28"))

        // Steady loss of 0.7 kg over 7 days (-0.1 kg/day). Latest is 79.3 kg, target is 75.3 kg -> 40 days
        val logs = listOf(
            com.example.data.WeightEntryEntity(id = 1, dateKey = "2026-11-01", weightKg = 82.0), // outside 7d window
            com.example.data.WeightEntryEntity(id = 2, dateKey = "2026-11-21", weightKg = 80.0),
            com.example.data.WeightEntryEntity(id = 3, dateKey = "2026-11-24", weightKg = 79.7),
            com.example.data.WeightEntryEntity(id = 4, dateKey = "2026-11-28", weightKg = 79.3)
        )
        val forecast = com.example.utils.WeightForecaster.forecast(logs, targetWeightKg = 75.3)
        assertEquals(com.example.utils.ForecastStatus.ON_TRACK, forecast.status)
        assertTrue(forecast.usedExact7DayWindow)
        assertEquals(3, forecast.windowEntriesCount)
        assertEquals(-0.7, forecast.weeklyRateKg, 0.02)
        assertEquals(40, forecast.estimatedDaysToGoal)
        assertEquals(JalaliCalendar.addDays("2026-11-28", 40), forecast.estimatedArrivalDateKey)
        assertTrue(forecast.forecastPoints.isNotEmpty())
        assertTrue(forecast.forecastPoints.last().isGoalPoint)
        assertEquals(75.3, forecast.forecastPoints.last().weightKg, 0.01)

        // Moving away from target
        val awayLogs = listOf(
            com.example.data.WeightEntryEntity(id = 1, dateKey = "2026-11-21", weightKg = 78.0),
            com.example.data.WeightEntryEntity(id = 2, dateKey = "2026-11-28", weightKg = 79.0)
        )
        val awayForecast = com.example.utils.WeightForecaster.forecast(awayLogs, targetWeightKg = 70.0)
        assertEquals(com.example.utils.ForecastStatus.MOVING_AWAY, awayForecast.status)
        assertTrue(awayForecast.forecastPoints.isNotEmpty())
    }

    @Test
    fun foodsDatabaseIncludesIranianRiceAndBreadVarieties() {
        val moshi = com.squareup.moshi.Moshi.Builder()
            .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()
        val foodsFile = java.io.File("src/main/assets/foods.json")
        val foodsType = com.squareup.moshi.Types.newParameterizedType(List::class.java, com.example.data.FoodItem::class.java)
        val foods = moshi.adapter<List<com.example.data.FoodItem>>(foodsType).fromJson(foodsFile.readText())!!

        val ids = foods.map { it.id }.toSet()
        assertTrue(ids.contains("kateh-no-oil"))
        assertTrue(ids.contains("kateh-with-oil"))
        assertTrue(ids.contains("abkesh-no-oil"))
        assertTrue(ids.contains("abkesh-with-oil"))
        assertTrue(ids.contains("nan-sangak-sonnati"))
        assertTrue(ids.contains("nan-sangak-automatic"))
        assertTrue(ids.contains("nan-jow"))
        assertTrue(ids.contains("nan-chavdar"))
        assertTrue(ids.contains("nan-baguette"))
        assertTrue(foods.size >= 130)
    }

    @Test
    fun dietReportGeneratorProducesCompleteAiReportAcrossAllPeriods() {
        val profile = UserProfileEntity(
            name = "علی",
            gender = Gender.MALE.key,
            age = 30,
            heightCm = 178.0,
            currentWeightKg = 84.0,
            startWeightKg = 86.0,
            targetWeightKg = 76.0,
            weeklyPace = WeeklyPace.MODERATE.key,
            activityLevel = ActivityLevel.LIGHT.key,
            onboardingCompleted = true
        )
        val uiState = com.example.viewmodel.KaloriYarUiState(
            isLoading = false,
            profile = profile,
            targets = NutritionCalculator.calculateTargets(profile, "2026-11-30"),
            selectedDateKey = "2026-11-30",
            allFoodLogs = listOf(
                com.example.data.FoodLogEntity(
                    id = 1,
                    dateKey = "2026-11-29",
                    mealType = com.example.data.MealType.LUNCH.key,
                    foodId = "kateh-no-oil",
                    foodName = "برنج کته بدون روغن (ساده)",
                    unitLabel = "کفگیر",
                    quantity = 2.0,
                    gramsPerUnit = 110.0,
                    calories = 290,
                    protein = 6.2,
                    carbs = 62.9,
                    fat = 0.7
                ),
                com.example.data.FoodLogEntity(
                    id = 2,
                    dateKey = "2026-11-30",
                    mealType = com.example.data.MealType.BREAKFAST.key,
                    foodId = "nan-sangak-automatic",
                    foodName = "نان سنگک ماشینی (اتوماتیک)",
                    unitLabel = "کف دست",
                    quantity = 2.0,
                    gramsPerUnit = 28.0,
                    calories = 148,
                    protein = 4.8,
                    carbs = 30.0,
                    fat = 0.7
                )
            ),
            allWaterLogs = mapOf("2026-11-29" to 7, "2026-11-30" to 8),
            weightEntries = listOf(
                com.example.data.WeightEntryEntity(id = 1, dateKey = "2026-11-23", weightKg = 84.8),
                com.example.data.WeightEntryEntity(id = 2, dateKey = "2026-11-30", weightKg = 84.0)
            )
        )

        assertEquals(9, com.example.utils.ReportPeriod.entries.size)
        com.example.utils.ReportPeriod.entries.forEach { period ->
            val report = com.example.utils.DietReportGenerator.generate(uiState, period, "2026-11-30")
            if (period == com.example.utils.ReportPeriod.DAY_1) {
                assertEquals(1, report.loggedDaysCount)
                assertEquals(148, report.avgCalories)
                assertTrue(report.formattedText.contains("گزارش لحظه‌ای امروز"))
                assertTrue(report.formattedText.contains("از ساعت ۰۰:۰۰ تا ساعت"))
                assertTrue(report.formattedText.contains("نان سنگک ماشینی"))
                assertTrue(report.formattedText.contains("باقیمانده تا پایان امروز"))
            } else {
                assertEquals(2, report.loggedDaysCount)
                assertTrue(report.formattedText.contains("تغییر وزن"))
                assertTrue(report.formattedText.contains("برنج کته بدون روغن"))
            }
            assertTrue(report.formattedText.contains("پروتئین"))
            assertTrue(report.formattedText.contains("کربوهیدرات"))
            assertTrue(report.formattedText.contains("چربی"))
            assertTrue(report.formattedText.contains("آب"))
        }

        // Selecting yesterday (2026-11-29) on Home while today is 2026-11-30 produces Yesterday's full-day report
        val yesterdayReport = com.example.utils.DietReportGenerator.generate(
            uiState = uiState,
            period = com.example.utils.ReportPeriod.DAY_1,
            endDateKey = "2026-11-29",
            todayDateKey = "2026-11-30"
        )
        assertEquals(1, yesterdayReport.loggedDaysCount)
        assertEquals(290, yesterdayReport.avgCalories)
        assertTrue(yesterdayReport.formattedText.contains("گزارش کامل ۱ روزه (دیروز"))
        assertTrue(yesterdayReport.formattedText.contains("کل روز (۰۰:۰۰ تا ۲۴:۰۰)"))
        assertTrue(yesterdayReport.formattedText.contains("برنج کته بدون روغن"))
        assertTrue(!yesterdayReport.formattedText.contains("نان سنگک ماشینی"))
    }

    @Test
    fun foodsDatabaseIncludesKermanshahiSibPoloAndDefaultLanguageIsPersian() {
        val moshi = com.squareup.moshi.Moshi.Builder()
            .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()
        val foodsFile = java.io.File("src/main/assets/foods.json")
        val foodsType = com.squareup.moshi.Types.newParameterizedType(List::class.java, com.example.data.FoodItem::class.java)
        val foods = moshi.adapter<List<com.example.data.FoodItem>>(foodsType).fromJson(foodsFile.readText())!!

        val ids = foods.map { it.id }.toSet()
        assertTrue(ids.contains("sib-polo-kermanshahi"))
        assertTrue(ids.contains("sib-polo-kermanshahi-plain"))

        // Default language must always be Persian (RTL)
        assertEquals(com.example.utils.AppLanguage.FA, com.example.utils.AppLanguage.fromCode(null))
        assertEquals(com.example.utils.AppLanguage.FA, com.example.utils.AppLanguage.fromCode("unknown"))
        assertTrue(com.example.utils.AppLanguage.FA.isRtl)
        assertEquals(false, com.example.utils.AppLanguage.EN.isRtl)
        assertTrue(com.example.utils.AppLanguage.EN.isEnglish)
    }

    @Test
    fun biweeklyWeighInSchedulingAndAiWeightReportWork() {
        // 2026-11-28 is Saturday (Persian weekday index 0 = شنبه)
        assertEquals(0, JalaliCalendar.getPersianWeekdayIndex("2026-11-28"))

        // Exact +14 days when reference is already on the chosen weekday (Saturday)
        val nextSat = com.example.utils.BiweeklyWeightScheduler.computeNextBiweeklyDueDate(0, "2026-11-28")
        assertEquals("2026-12-12", nextSat)
        assertEquals(0, JalaliCalendar.getPersianWeekdayIndex(nextSat))

        // Weighing in 1 day late (Sunday 2026-11-29) still snaps cleanly back to Saturday 2026-12-12 (+13d)
        val snappedSat = com.example.utils.BiweeklyWeightScheduler.computeNextBiweeklyDueDate(0, "2026-11-29")
        assertEquals("2026-12-12", snappedSat)
        assertEquals(0, JalaliCalendar.getPersianWeekdayIndex(snappedSat))

        // Mandatory check-in gate logic
        val oldEntries = listOf(
            com.example.data.WeightEntryEntity(id = 1, dateKey = "2026-11-28", weightKg = 80.0, note = "وزن شروع")
        )
        assertEquals(
            false,
            com.example.utils.BiweeklyWeightScheduler.isMandatoryCheckInDue(
                enabled = true,
                nextDueDateKey = "2026-12-12",
                weightEntries = oldEntries,
                todayKey = "2026-12-11"
            )
        )
        assertEquals(
            true,
            com.example.utils.BiweeklyWeightScheduler.isMandatoryCheckInDue(
                enabled = true,
                nextDueDateKey = "2026-12-12",
                weightEntries = oldEntries,
                todayKey = "2026-12-12"
            )
        )

        // Once logged on due date, mandatory gate clears
        val updatedEntries = oldEntries + com.example.data.WeightEntryEntity(
            id = 2,
            dateKey = "2026-12-12",
            weightKg = 79.1,
            note = "ثبت وزن دوهفتگی"
        )
        assertEquals(
            false,
            com.example.utils.BiweeklyWeightScheduler.isMandatoryCheckInDue(
                enabled = true,
                nextDueDateKey = "2026-12-12",
                weightEntries = updatedEntries,
                todayKey = "2026-12-12"
            )
        )

        // Verify AI diet report contains biweekly schedule & detailed weight log history
        val profile = UserProfileEntity(
            name = "مریم",
            gender = Gender.FEMALE.key,
            age = 29,
            heightCm = 165.0,
            currentWeightKg = 79.1,
            startWeightKg = 80.0,
            targetWeightKg = 68.0,
            weeklyPace = WeeklyPace.MODERATE.key,
            activityLevel = ActivityLevel.LIGHT.key,
            onboardingCompleted = true
        )
        val uiState = com.example.viewmodel.KaloriYarUiState(
            isLoading = false,
            profile = profile,
            targets = NutritionCalculator.calculateTargets(profile, "2026-12-12"),
            selectedDateKey = "2026-12-12",
            weightEntries = updatedEntries
        )
        val schedule = com.example.utils.BiweeklyWeighInSchedule(
            enabled = true,
            weekdayIndex = 0,
            nextDueDateKey = "2026-12-26",
            isDueNow = false,
            daysUntilNext = 14
        )
        val report = com.example.utils.DietReportGenerator.generate(
            uiState = uiState,
            period = com.example.utils.ReportPeriod.MONTH_1,
            endDateKey = "2026-12-12",
            weighInSchedule = schedule
        )
        assertTrue(report.formattedText.contains("برنامه وزن‌کشی دوهفتگی"))
        assertTrue(report.formattedText.contains("شنبه"))
        assertTrue(report.formattedText.contains("جدول تاریخچه وزن‌های ثبت‌شده"))
        assertTrue(report.formattedText.contains("ثبت وزن دوهفتگی"))
    }

    @Test
    fun movementAnalyzerDetectsWalkingVsRunningAndCalculatesCalories() {
        val walk = com.example.utils.MovementAnalyzer.analyzeFromSteps(
            steps = 5000,
            durationMinutes = 55,
            weightKg = 70.0,
            heightCm = 170.0
        )
        assertEquals(com.example.utils.MovementType.WALKING, walk.type)
        assertTrue(walk.distanceKm > 3.0)
        assertTrue(walk.caloriesBurned > 100)

        val brisk = com.example.utils.MovementAnalyzer.analyzeFromSteps(
            steps = 5000,
            durationMinutes = 40,
            weightKg = 70.0,
            heightCm = 170.0
        )
        assertEquals(com.example.utils.MovementType.BRISK_WALKING, brisk.type)

        val run = com.example.utils.MovementAnalyzer.analyzeFromSteps(
            steps = 5000,
            durationMinutes = 32,
            weightKg = 70.0,
            heightCm = 170.0
        )
        assertEquals(com.example.utils.MovementType.RUNNING, run.type)
        assertTrue(run.caloriesBurned > walk.caloriesBurned)

        val walkByDist = com.example.utils.MovementAnalyzer.analyzeFromDistance(
            distanceKm = 5.0,
            durationMinutes = 60,
            weightKg = 70.0,
            heightCm = 170.0
        )
        assertEquals(com.example.utils.MovementType.WALKING, walkByDist.type)
        assertTrue(walkByDist.steps > 5000)

        val runByDist = com.example.utils.MovementAnalyzer.analyzeFromDistance(
            distanceKm = 5.0,
            durationMinutes = 30,
            weightKg = 70.0,
            heightCm = 170.0
        )
        assertEquals(com.example.utils.MovementType.RUNNING, runByDist.type)
        assertTrue(runByDist.estimatedMet > walkByDist.estimatedMet)
        assertTrue(runByDist.caloriesBurned > walkByDist.caloriesBurned)

        assertEquals(
            com.example.utils.MovementType.RUNNING,
            com.example.utils.MovementAnalyzer.classifyLiveCadence(stepsDelta = 30, elapsedSeconds = 12.0)
        )
        assertEquals(
            com.example.utils.MovementType.WALKING,
            com.example.utils.MovementAnalyzer.classifyLiveCadence(stepsDelta = 20, elapsedSeconds = 12.0)
        )

        val autoWalkOnly = com.example.utils.MovementAnalyzer.calculateAutoStepsTotalCalories(
            walkingSteps = 3000,
            walkingDurationSeconds = 1800,
            runningSteps = 0,
            runningDurationSeconds = 0,
            weightKg = 70.0,
            heightCm = 170.0
        )
        val autoRunOnly = com.example.utils.MovementAnalyzer.calculateAutoStepsTotalCalories(
            walkingSteps = 0,
            walkingDurationSeconds = 0,
            runningSteps = 3000,
            runningDurationSeconds = 1200,
            weightKg = 70.0,
            heightCm = 170.0
        )
        assertTrue(autoWalkOnly > 0)
        assertTrue(autoRunOnly > autoWalkOnly)

        val durationFa = com.example.utils.MovementAnalyzer.formatDurationReadable(
            totalSeconds = 4500,
            lang = com.example.utils.AppLanguage.FA
        )
        assertTrue(durationFa.contains("ساعت"))
        assertTrue(durationFa.contains("دقیقه"))
    }

    @Test
    fun smartFoodAiHelperExtractsUrlHintBuildsPromptAndParsesFormats() {
        val pistachioUrl = "https://fitamin.ir/mag/foods/calories/%D9%BE%D8%B3%D8%AA%D9%87-%D8%AA%D8%A7%D8%B2%D9%87/"
        assertEquals("پسته تازه", com.example.utils.SmartFoodAiHelper.extractFoodNameHintFromUrl(pistachioUrl))

        val prompt = com.example.utils.SmartFoodAiHelper.buildExtractionPrompt(pistachioUrl)
        assertTrue(prompt.contains(pistachioUrl))
        assertTrue(prompt.contains("پسته تازه"))
        assertTrue(prompt.contains("caloriesPer100g"))
        assertTrue(prompt.contains("unitLabel"))
        val requiredMicroKeys = listOf(
            "calciumMgPer100g", "ironMgPer100g", "magnesiumMgPer100g", "phosphorusMgPer100g",
            "potassiumMgPer100g", "sodiumMgPer100g", "zincMgPer100g", "copperMgPer100g",
            "manganeseMgPer100g", "seleniumMcgPer100g", "iodineMcgPer100g",
            "vitaminAMcgPer100g", "vitaminCMgPer100g", "vitaminDMcgPer100g", "vitaminEMgPer100g",
            "vitaminKMcgPer100g", "vitaminB1MgPer100g", "vitaminB2MgPer100g", "vitaminB3MgPer100g",
            "vitaminB5MgPer100g", "vitaminB6MgPer100g", "vitaminB7McgPer100g", "vitaminB9McgPer100g",
            "vitaminB12McgPer100g"
        )
        requiredMicroKeys.forEach { key ->
            assertTrue("Prompt missing micronutrient key: $key", prompt.contains(key))
        }

        // Verify nested micronutrients & snake_case/alias parsing
        val nestedJson = """
            {
              "name": "سالمون کبابی",
              "calories_per_100g": 208,
              "protein": 20,
              "carbs": 0,
              "fat": 13,
              "minerals": { "calcium_mg": 12, "iron": 0.8, "potassium": 363 },
              "vitamins": { "vitamin_d_mcg": 11.1, "vitamin_b12": 3.2, "folate": 25 }
            }
        """.trimIndent()
        val parsedNested = com.example.utils.SmartFoodAiHelper.parseAiFoodOutput(nestedJson)
        assertTrue(parsedNested is com.example.utils.SmartFoodParseResult.Success)
        val salmon = (parsedNested as com.example.utils.SmartFoodParseResult.Success).foods.single()
        assertEquals(12.0, salmon.calciumMgPer100g, 0.01)
        assertEquals(0.8, salmon.ironMgPer100g, 0.01)
        assertEquals(363.0, salmon.potassiumMgPer100g, 0.01)
        assertEquals(11.1, salmon.vitaminDMcgPer100g, 0.01)
        assertEquals(3.2, salmon.vitaminB12McgPer100g, 0.01)
        assertEquals(25.0, salmon.vitaminB9McgPer100g, 0.01)

        // 1. Markdown fenced JSON with Persian digits & Persian decimal mark
        val fencedJson = """
            این هم اطلاعات ارزش غذایی پسته تازه:
            ```json
            {
              "name": "پسته تازه",
              "category": "میوه و تنقلات",
              "caloriesPer100g": ۵۶۲,
              "proteinPer100g": ۲۰٫۲,
              "carbsPer100g": ۲۷٫۲,
              "fatPer100g": ۴۵٫۳,
              "sugarPer100g": ۷٫۷,
              "saltPer100g": ۰,
              "transFatPer100g": ۰,
              "unitLabel": "عدد",
              "unitGrams": ۱٫۵
            }
            ```
        """.trimIndent()
        val parsedSingle = com.example.utils.SmartFoodAiHelper.parseAiFoodOutput(fencedJson)
        assertTrue(parsedSingle is com.example.utils.SmartFoodParseResult.Success)
        val food = (parsedSingle as com.example.utils.SmartFoodParseResult.Success).foods.single()
        assertEquals("پسته تازه", food.name)
        assertEquals("میوه و تنقلات", food.category)
        assertEquals(562.0, food.caloriesPer100g, 0.01)
        assertEquals(20.2, food.proteinPer100g, 0.01)
        assertEquals(27.2, food.carbsPer100g, 0.01)
        assertEquals(45.3, food.fatPer100g, 0.01)
        assertEquals("عدد", food.customUnitLabel)
        assertEquals(1.5, food.customUnitGrams, 0.01)

        // 2. JSON array with multiple foods
        val jsonArray = """
            [
              {"name": "پسته خام", "caloriesPer100g": 560, "proteinPer100g": 20.0, "carbsPer100g": 27.0, "fatPer100g": 45.0},
              {"name": "پسته بوداده", "caloriesPer100g": 569, "proteinPer100g": 21.0, "carbsPer100g": 28.0, "fatPer100g": 46.0}
            ]
        """.trimIndent()
        val parsedArray = com.example.utils.SmartFoodAiHelper.parseAiFoodOutput(jsonArray)
        assertTrue(parsedArray is com.example.utils.SmartFoodParseResult.Success)
        assertEquals(2, (parsedArray as com.example.utils.SmartFoodParseResult.Success).foods.size)

        // 3. Fallback Persian key-value lines
        val plainKv = """
            - نام: بادام درختی خام
            - کالری: ۵۷۹ کیلوکالری
            - پروتئین: ۲۱٫۲ گرم
            - کربوهیدرات: ۲۱٫۶ گرم
            - چربی: ۴۹٫۹ گرم
            - واحد: عدد
            - وزن واحد: ۱٫۲ گرم
        """.trimIndent()
        val parsedKv = com.example.utils.SmartFoodAiHelper.parseAiFoodOutput(plainKv)
        assertTrue(parsedKv is com.example.utils.SmartFoodParseResult.Success)
        val almond = (parsedKv as com.example.utils.SmartFoodParseResult.Success).foods.single()
        assertEquals("بادام درختی خام", almond.name)
        assertEquals(579.0, almond.caloriesPer100g, 0.01)
        assertEquals(21.2, almond.proteinPer100g, 0.01)
        assertEquals("عدد", almond.customUnitLabel)
        assertEquals(1.2, almond.customUnitGrams, 0.01)

        // 4. Empty input returns Error
        val emptyResult = com.example.utils.SmartFoodAiHelper.parseAiFoodOutput("   ")
        assertTrue(emptyResult is com.example.utils.SmartFoodParseResult.Error)
    }

    @Test
    fun backupPayloadSupportsV1BackwardCompatibilityAndV2RoundTrip() {
        val moshi = com.squareup.moshi.Moshi.Builder()
            .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()
        val adapter = moshi.adapter(com.example.data.BackupPayload::class.java).lenient()

        // Legacy v1 JSON (no appVersion, no preferences)
        val legacyV1Json = """
            {
              "version": 1,
              "exportedAt": 1700000000000,
              "profile": {
                "id": 1,
                "name": "سارا",
                "gender": "female",
                "age": 28,
                "heightCm": 165.0,
                "currentWeightKg": 64.0,
                "startWeightKg": 68.0,
                "targetWeightKg": 58.0,
                "weeklyPace": "moderate",
                "activityLevel": "light",
                "onboardingCompleted": true
              },
              "customFoods": [
                {
                  "id": "custom_1",
                  "name": "پسته تازه",
                  "category": "میوه و تنقلات",
                  "caloriesPer100g": 562.0,
                  "proteinPer100g": 20.2,
                  "carbsPer100g": 27.2,
                  "fatPer100g": 45.3,
                  "defaultUnit": "عدد",
                  "defaultUnitGrams": 1.5
                }
              ]
            }
        """.trimIndent()
        val parsedV1 = adapter.fromJson(legacyV1Json)!!
        assertEquals(1, parsedV1.version)
        assertEquals("سارا", parsedV1.profile?.name)
        assertEquals(1, parsedV1.customFoods.size)
        assertEquals("پسته تازه", parsedV1.customFoods.first().name)
        assertEquals(null, parsedV1.preferences)

        // Modern v2 round-trip with BackupPreferences
        val v2Payload = com.example.data.BackupPayload(
            version = 2,
            appVersion = "1.0",
            exportedAt = 1796200000000L,
            profile = parsedV1.profile,
            customFoods = parsedV1.customFoods,
            preferences = com.example.data.BackupPreferences(
                language = "fa",
                themeMode = "system",
                biweeklyWeighInEnabled = true,
                biweeklyWeighInWeekday = 3,
                biweeklyWeighInNextDueDate = "2026-12-16",
                guidedTourCompleted = true
            )
        )
        val jsonV2 = adapter.toJson(v2Payload)
        val restoredV2 = adapter.fromJson(jsonV2)!!
        assertEquals(2, restoredV2.version)
        assertEquals("1.0", restoredV2.appVersion)
        assertEquals("system", restoredV2.preferences?.themeMode)
        assertEquals(3, restoredV2.preferences?.biweeklyWeighInWeekday)
        assertEquals("2026-12-16", restoredV2.preferences?.biweeklyWeighInNextDueDate)
        assertEquals(true, restoredV2.preferences?.guidedTourCompleted)
    }

    @Test
    fun foodsDatabaseIncludesAll100RequestedFruits() {
        val moshi = com.squareup.moshi.Moshi.Builder()
            .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()
        val foodsFile = java.io.File("src/main/assets/foods.json")
        val foodsType = com.squareup.moshi.Types.newParameterizedType(List::class.java, com.example.data.FoodItem::class.java)
        val foods = moshi.adapter<List<com.example.data.FoodItem>>(foodsType).fromJson(foodsFile.readText())!!

        // Verify all IDs are strictly unique
        assertEquals(foods.size, foods.map { it.id }.toSet().size)

        val normalizedNames = foods.map { PersianTextUtils.normalizePersian(it.name) }
        val requested100Fruits = listOf(
            "سیب", "موز", "پرتقال", "نارنگی", "لیمو شیرین", "لیموترش", "هندوانه", "خربزه", "طالبی", "گرمک",
            "انگور", "انار", "هلو", "شلیل", "زردآلو", "آلو زرد", "آلو قرمز", "آلو سیاه", "گیلاس", "آلبالو",
            "گلابی", "به", "کیوی", "توت فرنگی", "تمشک", "شاه‌توت", "توت سفید", "توت سیاه", "انجیر", "خرما",
            "خرمالو", "نارگیل", "آناناس", "انبه", "پاپایا", "گریپ‌فروت", "نارنج", "بالنگ", "ازگیل", "زالزالک",
            "سنجد", "عناب", "زغال‌اخته", "فندق", "پسته تازه", "بادام تازه", "گردو تازه", "بادام هندی", "بادام زمینی", "شاه‌بلوط",
            "گوجه سبز", "چغاله بادام", "خیار", "گوجه فرنگی", "آووکادو", "بلوبری", "کرنبری", "انگور فرنگی", "پشن فروت", "دراگون فروت",
            "لیچی", "گواوا", "دوریان", "جک فروت", "رامبوتان", "لانگان", "پوملو", "کامکوات", "نارنگی یافا", "پرتقال خونی",
            "نارنگی کلمانتین", "لیموشیرین فلسطینی", "لیمو عمانی تازه", "انگور یاقوتی", "انگور عسگری", "انگور شانی", "انگور ریش‌بابا",
            "سیب گلاب", "سیب زرد", "سیب قرمز", "گلابی شاه‌میوه", "گلابی بیروتی", "هلو انجیری", "هلو زعفرانی", "شلیل شبرنگ",
            "زردآلو شکرپاره", "آلوچه", "آلو بخارا تازه", "انجیر سیاه", "انجیر زرد", "خرمای مضافتی", "خرمای پیارم", "خرمای کبکاب",
            "خرمای زاهدی", "خرمالو گوجه‌ای", "خرمالو موزی", "طالبی سمسوری", "هندوانه محبوبی", "خربزه مشهدی", "ملون"
        )
        assertEquals(100, requested100Fruits.size)
        requested100Fruits.forEach { fruit ->
            val needle = PersianTextUtils.normalizePersian(fruit)
            assertTrue("Missing fruit in foods.json: $fruit", normalizedNames.any { it.contains(needle) })
        }
        assertTrue(foods.size >= 220)
    }

    @Test
    fun foodsDatabaseIncludes500MergedIranianFoodsAndBatchJsonParsingWorks() {
        val moshi = com.squareup.moshi.Moshi.Builder()
            .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()
        val foodsFile = java.io.File("src/main/assets/foods.json")
        val foodsType = com.squareup.moshi.Types.newParameterizedType(List::class.java, com.example.data.FoodItem::class.java)
        val foods = moshi.adapter<List<com.example.data.FoodItem>>(foodsType).fromJson(foodsFile.readText())!!

        // Verify all 728 foods exist with strictly unique IDs and valid categories
        assertTrue("Expected at least 728 foods, got ${foods.size}", foods.size >= 728)
        assertEquals(foods.size, foods.map { it.id }.toSet().size)
        val validCategories = com.example.data.FOOD_CATEGORIES.drop(1).toSet()
        assertTrue(foods.all { it.category in validCategories })
        assertTrue(foods.all { it.units.isNotEmpty() && it.per100g.calories >= 0.0 })

        val normalizedNames = foods.map { PersianTextUtils.normalizePersian(it.name) }.toSet()
        val sampleNewlyAdded = listOf(
            "مرصع‌پلو با مرغ",
            "قیمه‌نثار قزوین",
            "کباب ترش گیلانی",
            "کباب دنده کرمانشاهی",
            "چلو ماهیچه گوسفندی",
            "اکبرجوجه با رب انار",
            "کوفته تبریزی",
            "پیتزا مارگاریتا"
        )
        sampleNewlyAdded.forEach { dish ->
            val needle = PersianTextUtils.normalizePersian(dish)
            assertTrue("Missing merged food: $dish", needle in normalizedNames)
        }

        // Verify direct batch JSON file parsing with UTF-8 BOM
        val batchFileWithBom = "\uFEFF" + """
            [
              {
                "name": "مرصع‌پلو با مرغ",
                "category": "غذاهای اصلی و پلوها",
                "caloriesPer100g": 195,
                "proteinPer100g": 10.5,
                "carbsPer100g": 25.0,
                "fatPer100g": 6.0,
                "sugarPer100g": 6.5,
                "saltPer100g": 0.9,
                "transFatPer100g": 0.0,
                "unitLabel": "قاشق غذاخوری",
                "unitGrams": 25
              },
              {
                "name": "کباب ترش گیلانی",
                "category": "غذاهای اصلی و پلوها",
                "caloriesPer100g": 268,
                "proteinPer100g": 22.0,
                "carbsPer100g": 5.5,
                "fatPer100g": 17.5,
                "sugarPer100g": 2.2,
                "saltPer100g": 1.1,
                "transFatPer100g": 0.2,
                "unitLabel": "سیخ",
                "unitGrams": 180
              }
            ]
        """.trimIndent()
        val parsed = com.example.utils.SmartFoodAiHelper.parseAiFoodOutput(batchFileWithBom)
        assertTrue(parsed is com.example.utils.SmartFoodParseResult.Success)
        val items = (parsed as com.example.utils.SmartFoodParseResult.Success).foods
        assertEquals(2, items.size)
        assertEquals("مرصع‌پلو با مرغ", items[0].name)
        assertEquals("قاشق غذاخوری", items[0].customUnitLabel)
        assertEquals(25.0, items[0].customUnitGrams, 0.01)
        assertEquals("کباب ترش گیلانی", items[1].name)
        assertEquals(180.0, items[1].customUnitGrams, 0.01)

        // Also test parsing the full 500-item uploaded JSON file directly if present in workspace
        val uploaded500 = java.io.File("../public/assets/aistudio/iranian_foods_500_fd1ab572.json")
        if (uploaded500.exists()) {
            val parsed500 = com.example.utils.SmartFoodAiHelper.parseAiFoodOutput(uploaded500.readText())
            assertTrue(parsed500 is com.example.utils.SmartFoodParseResult.Success)
            assertEquals(500, (parsed500 as com.example.utils.SmartFoodParseResult.Success).foods.size)
        }
    }

    @Test
    fun caloriesBurnedScaleWithBothWeightAndHeightAcrossPedometerAndExercises() {
        // Exercises scale with both weight AND height
        val actLightShort = NutritionCalculator.calculateActivityCalories(met = 6.0, weightKg = 60.0, minutes = 30, heightCm = 155.0)
        val actHeavyShort = NutritionCalculator.calculateActivityCalories(met = 6.0, weightKg = 90.0, minutes = 30, heightCm = 155.0)
        val actLightTall = NutritionCalculator.calculateActivityCalories(met = 6.0, weightKg = 60.0, minutes = 30, heightCm = 190.0)
        assertTrue("Heavier user must burn more calories in exercises", actHeavyShort > actLightShort)
        assertTrue("Taller user must burn more calories in exercises at same weight", actLightTall > actLightShort)

        // Steps calorie formula scales with both weight AND height (via stride length)
        val stepsLightShort = NutritionCalculator.calculateStepsCalories(steps = 5000, weightKg = 60.0, heightCm = 155.0)
        val stepsHeavyShort = NutritionCalculator.calculateStepsCalories(steps = 5000, weightKg = 90.0, minutesWeightCheck(155.0))
        val stepsLightTall = NutritionCalculator.calculateStepsCalories(steps = 5000, weightKg = 60.0, heightCm = 190.0)
        assertTrue("Heavier user must burn more calories for same steps", stepsHeavyShort > stepsLightShort)
        assertTrue("Taller user must burn more calories for same steps (longer stride)", stepsLightTall > stepsLightShort)

        // MovementAnalyzer manual steps & auto steps scale with both weight and height
        val walkShort = com.example.utils.MovementAnalyzer.analyzeFromSteps(5000, 50, weightKg = 70.0, heightCm = 155.0)
        val walkTall = com.example.utils.MovementAnalyzer.analyzeFromSteps(5000, 50, weightKg = 70.0, heightCm = 190.0)
        val walkHeavy = com.example.utils.MovementAnalyzer.analyzeFromSteps(5000, 50, weightKg = 95.0, heightCm = 155.0)
        assertTrue(walkTall.distanceKm > walkShort.distanceKm)
        assertTrue(walkTall.caloriesBurned > walkShort.caloriesBurned)
        assertTrue(walkHeavy.caloriesBurned > walkShort.caloriesBurned)

        val autoShort = com.example.utils.MovementAnalyzer.calculateAutoStepsTotalCalories(
            walkingSteps = 4000,
            walkingDurationSeconds = 2400,
            runningSteps = 1000,
            runningDurationSeconds = 400,
            weightKg = 70.0,
            heightCm = 155.0
        )
        val autoTall = com.example.utils.MovementAnalyzer.calculateAutoStepsTotalCalories(
            walkingSteps = 4000,
            walkingDurationSeconds = 2400,
            runningSteps = 1000,
            runningDurationSeconds = 400,
            weightKg = 70.0,
            heightCm = 190.0
        )
        val autoHeavy = com.example.utils.MovementAnalyzer.calculateAutoStepsTotalCalories(
            walkingSteps = 4000,
            walkingDurationSeconds = 2400,
            runningSteps = 1000,
            runningDurationSeconds = 400,
            weightKg = 95.0,
            heightCm = 155.0
        )
        assertTrue(autoTall > autoShort)
        assertTrue(autoHeavy > autoShort)
    }

    private fun minutesWeightCheck(heightCm: Double): Double = heightCm

    @Test
    fun foodExportHelperExportsCompleteNutritionalJsonAndRoundTripsCleanly() {
        val sampleFoods = listOf(
            com.example.data.FoodItem(
                id = "custom_pistachio",
                name = "پسته تازه",
                category = "میوه و تنقلات",
                per100g = com.example.data.MacroPer100g(
                    calories = 562.0,
                    protein = 20.2,
                    carbs = 27.2,
                    fat = 45.3,
                    sugar = 7.7,
                    salt = 0.05,
                    transFat = 0.0
                ),
                defaultUnit = "عدد",
                units = listOf(
                    com.example.data.FoodUnit("عدد", 1.5),
                    com.example.data.FoodUnit("گرم", 1.0)
                ),
                isCustom = true
            ),
            com.example.data.FoodItem(
                id = "ghormeh",
                name = "خورشت قورمه‌سبزی",
                category = "خورشت‌ها",
                per100g = com.example.data.MacroPer100g(
                    calories = 155.0,
                    protein = 8.4,
                    carbs = 7.2,
                    fat = 10.5,
                    sugar = 1.2,
                    salt = 0.85,
                    transFat = 0.1
                ),
                defaultUnit = "کاسه",
                units = listOf(com.example.data.FoodUnit("کاسه", 250.0)),
                isCustom = false
            )
        )

        val json = com.example.utils.FoodExportHelper.exportFoodsToJson(sampleFoods)
        assertTrue(json.contains("پسته تازه"))
        assertTrue(json.contains("caloriesPer100g"))
        assertTrue(json.contains("proteinPer100g"))
        assertTrue(json.contains("unitLabel"))
        assertTrue(json.contains("unitGrams"))

        val parsed = com.example.utils.SmartFoodAiHelper.parseAiFoodOutput(json)
        assertTrue(parsed is com.example.utils.SmartFoodParseResult.Success)
        val restored = (parsed as com.example.utils.SmartFoodParseResult.Success).foods
        assertEquals(2, restored.size)
        assertEquals("پسته تازه", restored[0].name)
        assertEquals(562.0, restored[0].caloriesPer100g, 0.01)
        assertEquals(20.2, restored[0].proteinPer100g, 0.01)
        assertEquals(45.3, restored[0].fatPer100g, 0.01)
        assertEquals("عدد", restored[0].customUnitLabel)
        assertEquals(1.5, restored[0].customUnitGrams, 0.01)
        assertEquals("کاسه", restored[1].customUnitLabel)
        assertEquals(250.0, restored[1].customUnitGrams, 0.01)

        val allName = com.example.utils.FoodExportHelper.buildExportFilename(onlyCustom = false, todayDateKey = "2026-11-27")
        val myName = com.example.utils.FoodExportHelper.buildExportFilename(onlyCustom = true, todayDateKey = "2026-11-27")
        assertEquals("kaloriyar_all_foods_1405-09-06.json", allName)
        assertEquals("kaloriyar_my_foods_1405-09-06.json", myName)
    }

    @Test
    fun singleFoodJsonEditAndBuiltInOverrideMergeWorkCleanly() {
        val builtInRice = com.example.data.FoodItem(
            id = "kateh-no-oil",
            name = "برنج کته بدون روغن (ساده)",
            category = "غذاهای اصلی و پلوها",
            per100g = com.example.data.MacroPer100g(calories = 132.0, protein = 2.8, carbs = 28.6, fat = 0.3),
            defaultUnit = "کفگیر",
            units = listOf(
                com.example.data.FoodUnit("کفگیر", 110.0),
                com.example.data.FoodUnit("قاشق غذاخوری", 25.0),
                com.example.data.FoodUnit("گرم", 1.0)
            ),
            isCustom = false
        )

        // 1. Export single food JSON & edit/replace completely
        val exportedJson = com.example.utils.FoodExportHelper.exportSingleFoodToJson(builtInRice)
        assertTrue(exportedJson.trim().startsWith("{"))
        assertTrue(exportedJson.contains("برنج کته بدون روغن (ساده)"))

        val replacedJson = """
            {
              "name": "برنج کته خانگی من",
              "category": "غذاهای اصلی و پلوها",
              "caloriesPer100g": 145,
              "proteinPer100g": 3.1,
              "carbsPer100g": 30.0,
              "fatPer100g": 1.2,
              "sugarPer100g": 0.1,
              "saltPer100g": 0.4,
              "transFatPer100g": 0.0,
              "unitLabel": "کفگیر",
              "unitGrams": 120
            }
        """.trimIndent()
        val parsed = com.example.utils.FoodExportHelper.parseSingleFoodJson(replacedJson)
        assertTrue(parsed is com.example.utils.SmartFoodParseResult.Success)
        val editedInput = (parsed as com.example.utils.SmartFoodParseResult.Success).foods.single()
        assertEquals("برنج کته خانگی من", editedInput.name)
        assertEquals(145.0, editedInput.caloriesPer100g, 0.01)
        assertEquals(120.0, editedInput.customUnitGrams, 0.01)

        // Broken JSON must fail strict validation
        val broken = com.example.utils.FoodExportHelper.parseSingleFoodJson("{ \"name\": \"تست\", caloriesPer100g: ")
        assertTrue(broken is com.example.utils.SmartFoodParseResult.Error)

        // 2. Merging override into built-in catalog keeps unique IDs, updates values, preserves secondary units
        val overrideEntity = com.example.data.CustomFoodEntity(
            id = "kateh-no-oil",
            name = editedInput.name,
            category = editedInput.category,
            caloriesPer100g = editedInput.caloriesPer100g,
            proteinPer100g = editedInput.proteinPer100g,
            carbsPer100g = editedInput.carbsPer100g,
            fatPer100g = editedInput.fatPer100g,
            defaultUnit = editedInput.customUnitLabel,
            defaultUnitGrams = editedInput.customUnitGrams
        )
        val pureCustomEntity = com.example.data.CustomFoodEntity(
            id = "custom-123",
            name = "اسموتی اختصاصی من",
            category = "نوشیدنی",
            caloriesPer100g = 95.0,
            defaultUnit = "لیوان",
            defaultUnitGrams = 250.0
        )

        val merged = com.example.data.KaloriYarRepository.mergeBuiltInAndCustomFoods(
            builtInFoods = listOf(builtInRice),
            customEntities = listOf(overrideEntity, pureCustomEntity)
        )
        assertEquals(2, merged.allFoods.size)
        assertEquals(1, merged.customFoods.size)
        assertEquals("custom-123", merged.customFoods.single().id)
        assertEquals(setOf("kateh-no-oil"), merged.editedBuiltInFoodIds)

        val updatedBuiltIn = merged.builtInFoods.single()
        assertEquals("برنج کته خانگی من", updatedBuiltIn.name)
        assertEquals(145.0, updatedBuiltIn.per100g.calories, 0.01)
        assertEquals(false, updatedBuiltIn.isCustom)
        assertEquals(120.0, updatedBuiltIn.units.first { it.label == "کفگیر" }.grams, 0.01)
        assertTrue(updatedBuiltIn.units.any { it.label == "قاشق غذاخوری" })
        assertTrue(updatedBuiltIn.units.any { it.label == "گرم" })

        // 3. Form-to-JSON live sync helper round-trips back to identical CustomFoodInput
        val formSyncedJson = com.example.utils.FoodExportHelper.exportCustomFoodInputToJson(editedInput)
        val reparsedFromFormJson = com.example.utils.FoodExportHelper.parseSingleFoodJson(formSyncedJson)
        assertTrue(reparsedFromFormJson is com.example.utils.SmartFoodParseResult.Success)
        val reparsedItem = (reparsedFromFormJson as com.example.utils.SmartFoodParseResult.Success).foods.single()
        assertEquals(editedInput.name, reparsedItem.name)
        assertEquals(editedInput.caloriesPer100g, reparsedItem.caloriesPer100g, 0.01)
        assertEquals(editedInput.customUnitLabel, reparsedItem.customUnitLabel)
        assertEquals(editedInput.customUnitGrams, reparsedItem.customUnitGrams, 0.01)
    }

    @Test
    fun exerciseMacroGoalsScaleWithBurnedCalories() {
        val profile = UserProfileEntity(
            gender = Gender.MALE.key,
            age = 30,
            heightCm = 178.0,
            currentWeightKg = 80.0,
            targetWeightKg = 75.0,
            weeklyPace = WeeklyPace.MODERATE.key,
            activityLevel = ActivityLevel.LIGHT.key,
            addExerciseToGoal = true,
            customCalories = 2000,
            proteinPct = 30,
            carbsPct = 45,
            fatPct = 25,
            onboardingCompleted = true
        )
        val targets = NutritionCalculator.calculateTargets(profile, "2026-12-17")
        val uiState = com.example.viewmodel.KaloriYarUiState(
            isLoading = false,
            profile = profile,
            targets = targets,
            selectedDateKey = "2026-12-17",
            allActivityLogs = listOf(
                com.example.data.ActivityLogEntity(
                    id = 1,
                    dateKey = "2026-12-17",
                    activityId = "running",
                    name = "دویدن",
                    minutes = 40,
                    met = 8.5,
                    caloriesBurned = 500
                )
            )
        )

        val activeDay = uiState.summaryForDate("2026-12-17")
        val restDay = uiState.summaryForDate("2026-12-16")

        assertEquals(2000, restDay.effectiveGoalCalories)
        assertEquals(2500, activeDay.effectiveGoalCalories)
        assertEquals(targets.proteinGrams, restDay.proteinGoalGrams)
        assertEquals(targets.carbsGrams, restDay.carbsGoalGrams)
        assertEquals(targets.fatGrams, restDay.fatGoalGrams)

        // With +500 kcal exercise added (total 2500 kcal at 30/45/25):
        // Protein = 2500 * 0.30 / 4 = 188g (vs 150g), Carbs = 281g (vs 225g), Fat = 69g (vs 56g)
        assertTrue("Protein goal must increase when exercise calories are added", activeDay.proteinGoalGrams > restDay.proteinGoalGrams)
        assertTrue("Carbs goal must increase when exercise calories are added", activeDay.carbsGoalGrams > restDay.carbsGoalGrams)
        assertTrue("Fat goal must increase when exercise calories are added", activeDay.fatGoalGrams > restDay.fatGoalGrams)
        assertEquals(188, activeDay.proteinGoalGrams)
        assertEquals(281, activeDay.carbsGoalGrams)
        assertEquals(69, activeDay.fatGoalGrams)

        // When addExerciseToGoal = false, goals stay at base
        val fixedUiState = uiState.copy(profile = profile.copy(addExerciseToGoal = false))
        val fixedDay = fixedUiState.summaryForDate("2026-12-17")
        assertEquals(2000, fixedDay.effectiveGoalCalories)
        assertEquals(targets.proteinGrams, fixedDay.proteinGoalGrams)
        assertEquals(targets.carbsGrams, fixedDay.carbsGoalGrams)
        assertEquals(targets.fatGrams, fixedDay.fatGoalGrams)

        // Single-day report reflects updated macro goals on exercise day
        val dayReport = com.example.utils.DietReportGenerator.generate(
            uiState = uiState,
            period = com.example.utils.ReportPeriod.DAY_1,
            endDateKey = "2026-12-17",
            todayDateKey = "2026-12-17"
        )
        assertTrue(dayReport.formattedText.contains("پروتئین ۱۸۸ گرم"))
        assertTrue(dayReport.formattedText.contains("کربوهیدرات ۲۸۱ گرم"))
        assertTrue(dayReport.formattedText.contains("چربی ۶۹ گرم"))
    }

    @Test
    fun editedFoodRecalculatesLoggedMealsAcrossAllDays() {
        val editedFood = com.example.data.FoodItem(
            id = "kateh-no-oil",
            name = "برنج کته جدید",
            category = "غذاهای اصلی و پلوها",
            per100g = com.example.data.MacroPer100g(
                calories = 200.0,
                protein = 4.0,
                carbs = 40.0,
                fat = 2.0,
                sugar = 0.5,
                salt = 0.6,
                transFat = 0.05
            ),
            defaultUnit = "پیمانه",
            units = listOf(
                com.example.data.FoodUnit("پیمانه", 150.0),
                com.example.data.FoodUnit("گرم", 1.0)
            ),
            isCustom = false
        )

        // Log from yesterday using old default unit "کفگیر" (renamed to "پیمانه" = 150g)
        val yesterdayLunch = com.example.data.FoodLogEntity(
            id = 10,
            dateKey = "2026-12-16",
            mealType = com.example.data.MealType.LUNCH.key,
            foodId = "kateh-no-oil",
            foodName = "برنج کته قدیمی",
            unitLabel = "کفگیر",
            quantity = 2.0,
            gramsPerUnit = 110.0,
            calories = 290,
            protein = 6.0,
            carbs = 62.0,
            fat = 0.6
        )
        val updatedYesterday = com.example.data.KaloriYarRepository.recalculateFoodLogEntry(
            log = yesterdayLunch,
            updatedFood = editedFood,
            previousDefaultUnitLabel = "کفگیر"
        )
        // 2 * 150g = 300g => factor 3.0 => 600 kcal, P=12, C=120, F=6
        assertEquals("برنج کته جدید", updatedYesterday.foodName)
        assertEquals("پیمانه", updatedYesterday.unitLabel)
        assertEquals(150.0, updatedYesterday.gramsPerUnit, 0.01)
        assertEquals(600, updatedYesterday.calories)
        assertEquals(12.0, updatedYesterday.protein, 0.01)
        assertEquals(120.0, updatedYesterday.carbs, 0.01)
        assertEquals(6.0, updatedYesterday.fat, 0.01)
        assertEquals(1.5, updatedYesterday.sugar, 0.01)
        assertEquals(1.8, updatedYesterday.salt, 0.01)
        assertEquals(0.15, updatedYesterday.transFat, 0.001)

        // Log from today in grams stays in grams and updates nutrition
        val todayDinnerGrams = com.example.data.FoodLogEntity(
            id = 11,
            dateKey = "2026-12-17",
            mealType = com.example.data.MealType.DINNER.key,
            foodId = "kateh-no-oil",
            foodName = "برنج کته قدیمی",
            unitLabel = "گرم",
            quantity = 150.0,
            gramsPerUnit = 1.0,
            calories = 198,
            protein = 4.2,
            carbs = 42.9,
            fat = 0.4
        )
        val updatedToday = com.example.data.KaloriYarRepository.recalculateFoodLogEntry(
            log = todayDinnerGrams,
            updatedFood = editedFood,
            previousDefaultUnitLabel = "کفگیر"
        )
        assertEquals("برنج کته جدید", updatedToday.foodName)
        assertEquals("گرم", updatedToday.unitLabel)
        assertEquals(1.0, updatedToday.gramsPerUnit, 0.01)
        assertEquals(300, updatedToday.calories)
        assertEquals(6.0, updatedToday.protein, 0.01)

        // Quick-add or other food IDs stay untouched
        val quickAddLog = todayDinnerGrams.copy(id = 12, isQuickAdd = true, calories = 123)
        assertEquals(
            quickAddLog,
            com.example.data.KaloriYarRepository.recalculateFoodLogEntry(quickAddLog, editedFood, "کفگیر")
        )
    }

    @Test
    fun micronutrientsMergedDatasetBackfillReportAndDefaultFoodDeletionWork() {
        val moshi = com.squareup.moshi.Moshi.Builder()
            .addLast(com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory())
            .build()
        val foodsFile = java.io.File("src/main/assets/foods.json")
        val foodsType = com.squareup.moshi.Types.newParameterizedType(List::class.java, com.example.data.FoodItem::class.java)
        val foods = moshi.adapter<List<com.example.data.FoodItem>>(foodsType).fromJson(foodsFile.readText())!!

        // 1. All 769 foods parsed with unique IDs and enriched micronutrients
        assertTrue("Expected >= 769 foods after merge, got ${foods.size}", foods.size >= 769)
        assertEquals(foods.size, foods.map { it.id }.toSet().size)
        val withCalcium = foods.count { it.per100g.calciumMg > 0.0 }
        assertTrue("Expected majority of foods to have calciumMg > 0, got $withCalcium", withCalcium >= 750)
        val pizzaHome = foods.firstOrNull { it.name.contains("پیتزای خانگی با سوسیس") }
        assertTrue("Expected newly merged food from attached file", pizzaHome != null)
        assertTrue((pizzaHome!!.per100g.calciumMg) > 100.0)
        assertTrue((pizzaHome.per100g.salt) > 0.5)

        // 2. Daily micronutrient targets (salt + 11 minerals + 13 vitamins = 25)
        val maleTargets = com.example.utils.MicronutrientHelper.dailyTargets(Gender.MALE, 30)
        val femaleTargets = com.example.utils.MicronutrientHelper.dailyTargets(Gender.FEMALE, 30)
        assertEquals(25, maleTargets.size)
        assertEquals(1, maleTargets.count { it.group == com.example.utils.NutrientGroup.SALT })
        assertEquals(11, maleTargets.count { it.group == com.example.utils.NutrientGroup.MINERAL })
        assertEquals(13, maleTargets.count { it.group == com.example.utils.NutrientGroup.VITAMIN })
        val maleIron = maleTargets.first { it.key == "iron" }.dailyNeed
        val femaleIron = femaleTargets.first { it.key == "iron" }.dailyNeed
        assertTrue("Adult female iron RDA should exceed male RDA", femaleIron > maleIron)

        // 3. Export & SmartFoodAiHelper round-trip preserves micronutrients
        val exportedSingle = com.example.utils.FoodExportHelper.exportSingleFoodToJson(pizzaHome)
        val parsedSingle = com.example.utils.FoodExportHelper.parseSingleFoodJson(exportedSingle)
        assertTrue(parsedSingle is com.example.utils.SmartFoodParseResult.Success)
        val roundTripped = (parsedSingle as com.example.utils.SmartFoodParseResult.Success).foods.single()
        assertEquals(pizzaHome.per100g.calciumMg, roundTripped.calciumMgPer100g, 0.05)
        assertEquals(pizzaHome.per100g.vitaminCMg, roundTripped.vitaminCMgPer100g, 0.05)
        assertEquals(pizzaHome.per100g.vitaminB12Mcg, roundTripped.vitaminB12McgPer100g, 0.05)

        // 4. Legacy food logs get backfilled by ID and normalized Persian name (quick-add untouched)
        val legacyById = com.example.data.FoodLogEntity(
            id = 1,
            dateKey = "2026-12-01",
            mealType = com.example.data.MealType.LUNCH.key,
            foodId = pizzaHome.id,
            foodName = "پیتزا قدیمی",
            unitLabel = "گرم",
            quantity = 200.0,
            gramsPerUnit = 1.0,
            calories = 530,
            protein = 25.0,
            carbs = 56.0,
            fat = 23.0
        )
        val legacyQuickAdd = legacyById.copy(id = 2, isQuickAdd = true, foodId = "quick-1", foodName = "سریع")
        val backfilled = com.example.utils.MicronutrientHelper.computeBackfilledLogs(
            logs = listOf(legacyById, legacyQuickAdd),
            allFoods = foods
        )
        assertEquals(1, backfilled.size)
        assertEquals(pizzaHome.per100g.calciumMg * 2.0, backfilled.first().calciumMg, 0.2)
        assertTrue(backfilled.first().salt > 0.0)

        // 5. AI Diet Report includes salt, minerals, and vitamins in 1-day and multi-day reports
        val profile = UserProfileEntity(
            name = "مریم",
            gender = Gender.FEMALE.key,
            age = 28,
            heightCm = 165.0,
            currentWeightKg = 62.0,
            startWeightKg = 64.0,
            targetWeightKg = 58.0,
            weeklyPace = WeeklyPace.MODERATE.key,
            activityLevel = ActivityLevel.LIGHT.key,
            onboardingCompleted = true
        )
        val uiState = com.example.viewmodel.KaloriYarUiState(
            isLoading = false,
            profile = profile,
            targets = NutritionCalculator.calculateTargets(profile, "2026-12-01"),
            selectedDateKey = "2026-12-01",
            allFoods = foods,
            allFoodLogs = listOf(legacyById) // Even before DB write, summaryForDate resolves fallback!
        )
        val oneDayReport = com.example.utils.DietReportGenerator.generate(
            uiState = uiState,
            period = com.example.utils.ReportPeriod.DAY_1,
            endDateKey = "2026-12-01",
            todayDateKey = "2026-12-01"
        )
        assertTrue(oneDayReport.formattedText.contains("نمک"))
        assertTrue(oneDayReport.formattedText.contains("کلسیم"))
        assertTrue(oneDayReport.formattedText.contains("ویتامین C"))
        assertTrue(oneDayReport.formattedText.contains("ویتامین B12"))

        val multiDayUiState = uiState.copy(
            allFoodLogs = listOf(
                legacyById,
                legacyById.copy(id = 3, dateKey = "2026-11-30", quantity = 150.0)
            )
        )
        val sevenDayReport = com.example.utils.DietReportGenerator.generate(
            uiState = multiDayUiState,
            period = com.example.utils.ReportPeriod.DAYS_7,
            endDateKey = "2026-12-01",
            todayDateKey = "2026-12-01"
        )
        assertTrue(sevenDayReport.formattedText.contains("نیاز روزانه در این بازه"))
        assertTrue(sevenDayReport.formattedText.contains("خلاصه تأمین نیاز روزانه"))
        assertTrue(sevenDayReport.formattedText.contains("از ۲ روز"))
        assertTrue(sevenDayReport.formattedText.contains("آهن"))
        assertTrue(sevenDayReport.formattedText.contains("فولات (B9)"))
        assertTrue(sevenDayReport.dailyNeedsFulfillment.hasData)
        assertTrue(sevenDayReport.dailyNeedsFulfillment.avgFulfillmentPercent > 0)

        // 6. Deleting a built-in default food hides it from merged catalog without losing custom foods
        val customOnly = com.example.data.CustomFoodEntity(
            id = "custom-keep",
            name = "خوراک من",
            category = "غذاهای اصلی و پلوها",
            caloriesPer100g = 120.0
        )
        val mergedAfterDelete = com.example.data.KaloriYarRepository.mergeBuiltInAndCustomFoods(
            builtInFoods = foods.take(3),
            customEntities = listOf(customOnly),
            deletedBuiltInFoodIds = setOf(foods[0].id)
        )
        assertEquals(2, mergedAfterDelete.builtInFoods.size)
        assertTrue(mergedAfterDelete.allFoods.none { it.id == foods[0].id })
        assertTrue(mergedAfterDelete.allFoods.any { it.id == "custom-keep" })
    }
}
