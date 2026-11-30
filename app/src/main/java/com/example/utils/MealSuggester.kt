package com.example.utils

import com.example.data.FoodItem
import com.example.data.FoodUnit
import com.example.data.MealType
import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToInt

data class MealSuggestion(
    val food: FoodItem,
    val unit: FoodUnit,
    val quantity: Double,
    val calories: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val fitBadge: String,
    val remainingAfter: Int
)

object MealSuggester {

    /**
     * Picks the most relevant meal type based on the current hour of the day.
     */
    fun defaultMealForCurrentHour(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): MealType {
        return when (hourOfDay) {
            in 5..10 -> MealType.BREAKFAST
            in 11..15 -> MealType.LUNCH
            in 16..18 -> MealType.SNACK
            else -> MealType.DINNER
        }
    }

    private fun preferredCategoriesFor(mealType: MealType): Set<String> {
        return when (mealType) {
            MealType.BREAKFAST -> setOf("صبحانه", "نان و لبنیات", "آش و سوپ", "نوشیدنی", "میوه و تنقلات")
            MealType.LUNCH -> setOf("غذاهای اصلی و پلوها", "خورشت‌ها", "آش و سوپ", "میوه و تنقلات")
            MealType.DINNER -> setOf("غذاهای اصلی و پلوها", "خورشت‌ها", "آش و سوپ", "نان و لبنیات", "میوه و تنقلات")
            MealType.SNACK -> setOf("میوه و تنقلات", "دسر و شیرینی", "نوشیدنی", "نان و لبنیات")
        }
    }

    /**
     * Searches the provided foods catalog (loaded from foods.json + custom foods) and returns
     * ranked meal suggestions whose calories fit cleanly within [remainingCalories].
     */
    fun suggestMeals(
        foods: List<FoodItem>,
        remainingCalories: Int,
        mealType: MealType,
        remainingProteinGrams: Double = 0.0,
        onlyPreferredCategories: Boolean = true
    ): List<MealSuggestion> {
        if (foods.isEmpty() || remainingCalories <= 0) return emptyList()

        val preferredCats = preferredCategoriesFor(mealType)

        // Ideal target fraction of remaining calories for this meal
        val idealCal = when (mealType) {
            MealType.SNACK -> remainingCalories.coerceIn(60, 260)
            MealType.BREAKFAST -> (remainingCalories * 0.45).roundToInt().coerceIn(150, 480).coerceAtMost(remainingCalories)
            MealType.LUNCH -> (remainingCalories * 0.65).roundToInt().coerceIn(220, 680).coerceAtMost(remainingCalories)
            MealType.DINNER -> (remainingCalories * 0.75).roundToInt().coerceIn(180, 580).coerceAtMost(remainingCalories)
        }

        val candidates = foods.filter { food ->
            !onlyPreferredCategories || food.category in preferredCats
        }.ifEmpty { foods }

        data class ScoredSuggestion(val suggestion: MealSuggestion, val score: Double)

        val scored = mutableListOf<ScoredSuggestion>()

        for (food in candidates) {
            val defaultUnit = food.units.firstOrNull { it.label == food.defaultUnit }
                ?: food.units.firstOrNull()
                ?: continue

            val baseGrams = defaultUnit.grams.coerceAtLeast(1.0)
            val baseCals = (food.per100g.calories * baseGrams) / 100.0
            if (baseCals <= 2.0) continue // skip near-zero calorie plain tea/water from main suggestions unless tiny budget

            // Evaluate realistic Iranian serving multipliers that stay <= remainingCalories
            val qtyOptions = if (defaultUnit.label == "گرم") {
                listOf(50.0, 100.0, 150.0, 200.0)
            } else {
                listOf(1.0, 1.5, 0.5, 2.0)
            }

            val bestQty = qtyOptions
                .map { qty -> qty to ((baseCals * qty).roundToInt()) }
                .filter { (_, cal) -> cal in 15..remainingCalories }
                .minByOrNull { (qty, cal) ->
                    // Slightly prefer clean whole serving (1.0) while getting close to idealCal
                    val distancePenalty = abs(cal - idealCal).toDouble()
                    val fractionPenalty = if (qty == 1.0) 0.0 else if (qty == 2.0) 25.0 else 45.0
                    distancePenalty + fractionPenalty
                } ?: continue

            val qty = bestQty.first
            val totalGrams = baseGrams * qty
            val factor = totalGrams / 100.0
            val cals = (food.per100g.calories * factor).roundToInt().coerceAtMost(remainingCalories)
            val protein = (food.per100g.protein * factor * 10.0).roundToInt() / 10.0
            val carbs = (food.per100g.carbs * factor * 10.0).roundToInt() / 10.0
            val fat = (food.per100g.fat * factor * 10.0).roundToInt() / 10.0

            val closeness = 1.0 - (abs(cals - idealCal).toDouble() / remainingCalories.coerceAtLeast(100).toDouble()).coerceIn(0.0, 1.0)
            val proteinDensity = if (cals > 0) (protein * 4.0) / cals.toDouble() else 0.0
            val proteinBonus = if (remainingProteinGrams > 12.0) proteinDensity * 0.35 else proteinDensity * 0.15
            val wholeUnitBonus = if (qty == 1.0) 0.15 else 0.0
            val totalScore = closeness + proteinBonus + wholeUnitBonus

            val badge = when {
                protein >= 14.0 && proteinDensity >= 0.22 -> "پروتئین بالا"
                cals <= 140 -> "سبک و کم‌کالری"
                closeness >= 0.72 -> "پیشنهاد عالی"
                else -> "متناسب با سقف"
            }

            scored.add(
                ScoredSuggestion(
                    suggestion = MealSuggestion(
                        food = food,
                        unit = defaultUnit,
                        quantity = qty,
                        calories = cals,
                        protein = protein,
                        carbs = carbs,
                        fat = fat,
                        fitBadge = badge,
                        remainingAfter = remainingCalories - cals
                    ),
                    score = totalScore
                )
            )
        }

        // If preferred categories produced no matches under a very small budget, fallback to all foods
        if (scored.isEmpty() && onlyPreferredCategories) {
            return suggestMeals(
                foods = foods,
                remainingCalories = remainingCalories,
                mealType = mealType,
                remainingProteinGrams = remainingProteinGrams,
                onlyPreferredCategories = false
            )
        }

        return scored
            .sortedByDescending { it.score }
            .map { it.suggestion }
    }

    /**
     * Very low-calorie options (< 65 kcal) shown as gentle suggestions when user has reached/exceeded daily limit.
     */
    fun suggestUltraLightPicks(foods: List<FoodItem>): List<MealSuggestion> {
        return foods.mapNotNull { food ->
            val defaultUnit = food.units.firstOrNull { it.label == food.defaultUnit } ?: food.units.firstOrNull() ?: return@mapNotNull null
            val factor = defaultUnit.grams / 100.0
            val cals = (food.per100g.calories * factor).roundToInt()
            if (cals > 65) return@mapNotNull null
            MealSuggestion(
                food = food,
                unit = defaultUnit,
                quantity = 1.0,
                calories = cals,
                protein = (food.per100g.protein * factor * 10.0).roundToInt() / 10.0,
                carbs = (food.per100g.carbs * factor * 10.0).roundToInt() / 10.0,
                fat = (food.per100g.fat * factor * 10.0).roundToInt() / 10.0,
                fitBadge = "بسیار سبک",
                remainingAfter = 0
            )
        }.sortedBy { it.calories }.take(6)
    }
}
