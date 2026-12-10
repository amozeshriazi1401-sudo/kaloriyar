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

    fun exportSingleFoodToJson(food: FoodItem): String {
        val exportable = toExportable(food)
        val adapter = moshi.adapter(ExportableFoodItem::class.java).indent("  ")
        return adapter.toJson(exportable)
    }

    fun exportCustomFoodInputToJson(input: com.example.data.CustomFoodInput): String {
        val cleanUnit = input.customUnitLabel.trim()
        val hasCustomServing = cleanUnit.isNotEmpty() && cleanUnit != "گرم" && input.customUnitGrams > 0.0
        val exportable = ExportableFoodItem(
            name = input.name.trim(),
            category = input.category,
            caloriesPer100g = input.caloriesPer100g.coerceAtLeast(0.0),
            proteinPer100g = input.proteinPer100g.coerceAtLeast(0.0),
            carbsPer100g = input.carbsPer100g.coerceAtLeast(0.0),
            fatPer100g = input.fatPer100g.coerceAtLeast(0.0),
            sugarPer100g = input.sugarPer100g.coerceAtLeast(0.0),
            saltPer100g = input.saltPer100g.coerceAtLeast(0.0),
            transFatPer100g = input.transFatPer100g.coerceAtLeast(0.0),
            unitLabel = if (hasCustomServing) cleanUnit else "گرم",
            unitGrams = if (hasCustomServing) input.customUnitGrams else 1.0
        )
        val adapter = moshi.adapter(ExportableFoodItem::class.java).indent("  ")
        return adapter.toJson(exportable)
    }

    fun parseSingleFoodJson(rawJson: String): SmartFoodParseResult =
        SmartFoodAiHelper.parseSingleFoodJsonStrict(rawJson)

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
