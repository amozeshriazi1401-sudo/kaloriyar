package com.example.utils

import com.example.data.ActivityLevel
import com.example.data.Gender
import com.example.data.MealType
import com.example.data.UserProfileEntity
import com.example.data.WeeklyPace
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

data class BmiResult(
    val value: Double,
    val label: String,
    val categoryIndex: Int // 0=underweight, 1=normal, 2=overweight, 3=obese
)

data class MacroGramsTarget(
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int
)

data class NutritionTargets(
    val bmr: Int,
    val tdee: Int,
    val recommendedCalories: Int,
    val effectiveBaseCalories: Int,
    val safeFloorCalories: Int,
    val isBelowSafeFloor: Boolean,
    val isFloorClampedAutomatically: Boolean,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val proteinPct: Int,
    val carbsPct: Int,
    val fatPct: Int,
    val waterGoalMl: Int,
    val waterGoalGlasses: Int,
    val bmi: BmiResult,
    val estimatedGoalDateKey: String?,
    val estimatedWeeksToGoal: Double?
)

object NutritionCalculator {

    const val SAFE_FLOOR_FEMALE = 1200
    const val SAFE_FLOOR_MALE = 1500
    const val KCAL_PER_KG = 7700.0
    const val GLASS_ML = 250

    /**
     * Mifflin-St Jeor Equation:
     * Male:   (10 * weightKg) + (6.25 * heightCm) - (5 * age) + 5
     * Female: (10 * weightKg) + (6.25 * heightCm) - (5 * age) - 161
     */
    fun calculateBmr(gender: Gender, weightKg: Double, heightCm: Double, age: Int): Int {
        val base = (10.0 * weightKg) + (6.25 * heightCm) - (5.0 * age)
        val raw = if (gender == Gender.MALE) base + 5.0 else base - 161.0
        return max(800, raw.roundToInt())
    }

    fun calculateTdee(bmr: Int, activityLevel: ActivityLevel): Int {
        return (bmr * activityLevel.multiplier).roundToInt()
    }

    fun calculateBmi(weightKg: Double, heightCm: Double): BmiResult {
        val heightM = (heightCm / 100.0).coerceAtLeast(0.5)
        val bmi = weightKg / (heightM * heightM)
        return when {
            bmi < 18.5 -> BmiResult(bmi, "کم‌وزن", 0)
            bmi < 25.0 -> BmiResult(bmi, "وزن نرمال", 1)
            bmi < 30.0 -> BmiResult(bmi, "اضافه‌وزن", 2)
            bmi < 35.0 -> BmiResult(bmi, "چاقی درجه ۱", 3)
            else -> BmiResult(bmi, "چاقی درجه ۲", 3)
        }
    }

    fun safeFloorFor(gender: Gender): Int {
        return if (gender == Gender.MALE) SAFE_FLOOR_MALE else SAFE_FLOOR_FEMALE
    }

    fun calculateMacroTargets(
        totalCalories: Int,
        proteinPct: Int,
        carbsPct: Int,
        fatPct: Int
    ): MacroGramsTarget {
        val safeCalories = totalCalories.coerceAtLeast(0)
        val pPct = proteinPct.coerceIn(10, 60)
        val cPct = carbsPct.coerceIn(10, 75)
        val fPct = fatPct.coerceIn(10, 60)
        val sumPct = (pPct + cPct + fPct).coerceAtLeast(1)

        val normP = (pPct * 100.0 / sumPct).roundToInt()
        val normC = (cPct * 100.0 / sumPct).roundToInt()
        val normF = (100 - normP - normC).coerceAtLeast(5)

        return MacroGramsTarget(
            proteinGrams = ((safeCalories * (normP / 100.0)) / 4.0).roundToInt(),
            carbsGrams = ((safeCalories * (normC / 100.0)) / 4.0).roundToInt(),
            fatGrams = ((safeCalories * (normF / 100.0)) / 9.0).roundToInt()
        )
    }

    fun calculateTargets(profile: UserProfileEntity, todayDateKey: String = JalaliCalendar.getTodayDateKey()): NutritionTargets {
        val gender = Gender.fromKey(profile.gender)
        val activity = ActivityLevel.fromKey(profile.activityLevel)
        val pace = WeeklyPace.fromKey(profile.weeklyPace)

        val bmr = calculateBmr(gender, profile.currentWeightKg, profile.heightCm, profile.age)
        val tdee = calculateTdee(bmr, activity)
        val floor = safeFloorFor(gender)

        val weightDiff = profile.targetWeightKg - profile.currentWeightKg
        val dailyDelta = when {
            pace == WeeklyPace.MAINTAIN || abs(weightDiff) < 0.1 -> 0
            weightDiff < 0 -> -((pace.kgPerWeek * KCAL_PER_KG) / 7.0).roundToInt()
            else -> ((pace.kgPerWeek * KCAL_PER_KG) / 7.0).roundToInt()
        }

        val unclampedGoal = tdee + dailyDelta
        val clampedAutomatically = unclampedGoal < floor
        val recommended = max(floor, unclampedGoal)

        val effectiveBase = profile.customCalories ?: recommended
        val isBelowFloor = effectiveBase < floor

        val pPct = profile.proteinPct.coerceIn(10, 60)
        val cPct = profile.carbsPct.coerceIn(10, 75)
        val fPct = profile.fatPct.coerceIn(10, 60)
        val sumPct = (pPct + cPct + fPct).coerceAtLeast(1)

        val normP = (pPct * 100.0 / sumPct).roundToInt()
        val normC = (cPct * 100.0 / sumPct).roundToInt()
        val normF = (100 - normP - normC).coerceAtLeast(5)

        val macroTargets = calculateMacroTargets(effectiveBase, normP, normC, normF)
        val proteinGrams = macroTargets.proteinGrams
        val carbsGrams = macroTargets.carbsGrams
        val fatGrams = macroTargets.fatGrams

        val waterMl = (profile.currentWeightKg * 35.0).roundToInt().coerceIn(1250, 5000)
        val waterGlasses = max(4, (waterMl.toDouble() / GLASS_ML).roundToInt())

        val bmi = calculateBmi(profile.currentWeightKg, profile.heightCm)

        val (estDateKey, estWeeks) = if (pace == WeeklyPace.MAINTAIN || abs(weightDiff) < 0.1) {
            Pair(null, null)
        } else {
            val effectiveDailyDeficit = abs(tdee - effectiveBase).toDouble()
            val effectiveKgPerWeek = if (effectiveDailyDeficit >= 50.0) {
                (effectiveDailyDeficit * 7.0) / KCAL_PER_KG
            } else {
                pace.kgPerWeek
            }
            val weeks = (abs(weightDiff) / effectiveKgPerWeek).coerceIn(0.2, 260.0)
            val days = (weeks * 7.0).roundToInt().coerceAtLeast(1)
            Pair(JalaliCalendar.addDays(todayDateKey, days), weeks)
        }

        return NutritionTargets(
            bmr = bmr,
            tdee = tdee,
            recommendedCalories = recommended,
            effectiveBaseCalories = effectiveBase,
            safeFloorCalories = floor,
            isBelowSafeFloor = isBelowFloor,
            isFloorClampedAutomatically = clampedAutomatically,
            proteinGrams = proteinGrams,
            carbsGrams = carbsGrams,
            fatGrams = fatGrams,
            proteinPct = normP,
            carbsPct = normC,
            fatPct = normF,
            waterGoalMl = waterMl,
            waterGoalGlasses = waterGlasses,
            bmi = bmi,
            estimatedGoalDateKey = estDateKey,
            estimatedWeeksToGoal = estWeeks
        )
    }

    /**
     * Weight- and height-personalized exercise calorie calculation:
     * Scales MET expenditure by user body weight and height-adjusted metabolic/lever factor (√(heightCm / 170)).
     */
    fun calculateActivityCalories(
        met: Double,
        weightKg: Double,
        minutes: Int,
        heightCm: Double = 170.0
    ): Int {
        if (met <= 0.0 || minutes <= 0) return 0
        val safeWeight = weightKg.coerceIn(30.0, 250.0)
        val safeHeight = heightCm.coerceIn(120.0, 220.0)
        val heightFactor = kotlin.math.sqrt(safeHeight / 170.0)
        return (met * safeWeight * heightFactor * (minutes / 60.0)).roundToInt().coerceAtLeast(0)
    }

    /**
     * Weight- and height-personalized walking step calories:
     * Uses height-derived stride length (heightM * 0.415) -> distanceKm * weightKg * 0.72 kcal/kg/km.
     */
    fun calculateStepsCalories(
        steps: Int,
        weightKg: Double,
        heightCm: Double = 170.0
    ): Int {
        if (steps <= 0) return 0
        val safeWeight = weightKg.coerceIn(30.0, 250.0)
        val safeHeightM = heightCm.coerceIn(120.0, 220.0) / 100.0
        val strideMeters = (safeHeightM * 0.415).coerceIn(0.45, 1.15)
        val distanceKm = (steps * strideMeters) / 1000.0
        return (distanceKm * safeWeight * 0.72).roundToInt().coerceAtLeast(0)
    }

    /**
     * Distributes daily calorie target across Iranian meal patterns:
     * Breakfast 25%, Lunch 35%, Dinner 25%, Snack 15% (exact remainder so sum == dailyGoalCalories).
     */
    fun calculateMealBudgets(dailyGoalCalories: Int): Map<MealType, Int> {
        val safeTotal = dailyGoalCalories.coerceAtLeast(800)
        val breakfast = (safeTotal * 0.25).roundToInt()
        val lunch = (safeTotal * 0.35).roundToInt()
        val dinner = (safeTotal * 0.25).roundToInt()
        val snack = (safeTotal - breakfast - lunch - dinner).coerceAtLeast(0)
        return mapOf(
            MealType.BREAKFAST to breakfast,
            MealType.LUNCH to lunch,
            MealType.DINNER to dinner,
            MealType.SNACK to snack
        )
    }
}
