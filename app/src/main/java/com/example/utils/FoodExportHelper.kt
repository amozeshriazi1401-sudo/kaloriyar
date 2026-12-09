package com.example.utils

import com.example.data.FoodItem
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

/**
 * Flat, human-readable JSON representation of a food item's complete nutritional profile.
 * Matches the exact schema accepted by [SmartFoodAiHelper.parseAiFoodOutput] so exported
 * files can be shared, inspected, or re-imported directly back into the app.
 */
@JsonClass(generateAdapter = true)
data class ExportableFoodItem(
    val name: String,
    val category: String,
    val caloriesPer100g: Double,
    val proteinPer100g: Double,
    val carbsPer100g: Double,
    val fatPer100g: Double,
    val sugarPer100g: Double,
    val saltPer100g: Double,
    val transFatPer100g: Double,
    val unitLabel: String,
    val unitGrams: Double
)

object FoodExportHelper {

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val listType by lazy {
        Types.newParameterizedType(List::class.java, ExportableFoodItem::class.java)
    }

    fun toExportable(food: FoodItem): ExportableFoodItem {
        val preferredUnit = food.units.firstOrNull { it.label == food.defaultUnit }
            ?: food.units.firstOrNull()
        val unitLabel = preferredUnit?.label?.takeIf { it.isNotBlank() }
            ?: food.defaultUnit.takeIf { it.isNotBlank() }
            ?: "گرم"
        val unitGrams = preferredUnit?.grams?.takeIf { it > 0.0 } ?: 100.0
        return ExportableFoodItem(
            name = food.name,
            category = food.category,
            caloriesPer100g = food.per100g.calories,
            proteinPer100g = food.per100g.protein,
            carbsPer100g = food.per100g.carbs,
            fatPer100g = food.per100g.fat,
            sugarPer100g = food.per100g.sugar,
            saltPer100g = food.per100g.salt,
            transFatPer100g = food.per100g.transFat,
            unitLabel = unitLabel,
            unitGrams = unitGrams
        )
    }

    fun exportFoodsToJson(foods: List<FoodItem>): String {
        val exportables = foods.map { toExportable(it) }
        val adapter = moshi.adapter<List<ExportableFoodItem>>(listType).indent("  ")
        return adapter.toJson(exportables)
    }

    fun buildExportFilename(
        onlyCustom: Boolean,
        todayDateKey: String = JalaliCalendar.getTodayDateKey()
    ): String {
        val j = JalaliCalendar.dateKeyToJalali(todayDateKey)
        val m = j.month.toString().padStart(2, '0')
        val d = j.day.toString().padStart(2, '0')
        val prefix = if (onlyCustom) "kaloriyar_my_foods" else "kaloriyar_all_foods"
        return "${prefix}_${j.year}-${m}-${d}.json"
    }
}
