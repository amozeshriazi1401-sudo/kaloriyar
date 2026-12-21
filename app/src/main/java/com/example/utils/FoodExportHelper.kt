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
    val calciumMgPer100g: Double = 0.0,
    val ironMgPer100g: Double = 0.0,
    val magnesiumMgPer100g: Double = 0.0,
    val phosphorusMgPer100g: Double = 0.0,
    val potassiumMgPer100g: Double = 0.0,
    val sodiumMgPer100g: Double = 0.0,
    val zincMgPer100g: Double = 0.0,
    val copperMgPer100g: Double = 0.0,
    val manganeseMgPer100g: Double = 0.0,
    val seleniumMcgPer100g: Double = 0.0,
    val iodineMcgPer100g: Double = 0.0,
    val vitaminAMcgPer100g: Double = 0.0,
    val vitaminCMgPer100g: Double = 0.0,
    val vitaminDMcgPer100g: Double = 0.0,
    val vitaminEMgPer100g: Double = 0.0,
    val vitaminKMcgPer100g: Double = 0.0,
    val vitaminB1MgPer100g: Double = 0.0,
    val vitaminB2MgPer100g: Double = 0.0,
    val vitaminB3MgPer100g: Double = 0.0,
    val vitaminB5MgPer100g: Double = 0.0,
    val vitaminB6MgPer100g: Double = 0.0,
    val vitaminB7McgPer100g: Double = 0.0,
    val vitaminB9McgPer100g: Double = 0.0,
    val vitaminB12McgPer100g: Double = 0.0,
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
        val p = food.per100g
        return ExportableFoodItem(
            name = food.name,
            category = food.category,
            caloriesPer100g = p.calories,
            proteinPer100g = p.protein,
            carbsPer100g = p.carbs,
            fatPer100g = p.fat,
            sugarPer100g = p.sugar,
            saltPer100g = p.salt,
            transFatPer100g = p.transFat,
            calciumMgPer100g = p.calciumMg,
            ironMgPer100g = p.ironMg,
            magnesiumMgPer100g = p.magnesiumMg,
            phosphorusMgPer100g = p.phosphorusMg,
            potassiumMgPer100g = p.potassiumMg,
            sodiumMgPer100g = p.sodiumMg,
            zincMgPer100g = p.zincMg,
            copperMgPer100g = p.copperMg,
            manganeseMgPer100g = p.manganeseMg,
            seleniumMcgPer100g = p.seleniumMcg,
            iodineMcgPer100g = p.iodineMcg,
            vitaminAMcgPer100g = p.vitaminAMcg,
            vitaminCMgPer100g = p.vitaminCMg,
            vitaminDMcgPer100g = p.vitaminDMcg,
            vitaminEMgPer100g = p.vitaminEMg,
            vitaminKMcgPer100g = p.vitaminKMcg,
            vitaminB1MgPer100g = p.vitaminB1Mg,
            vitaminB2MgPer100g = p.vitaminB2Mg,
            vitaminB3MgPer100g = p.vitaminB3Mg,
            vitaminB5MgPer100g = p.vitaminB5Mg,
            vitaminB6MgPer100g = p.vitaminB6Mg,
            vitaminB7McgPer100g = p.vitaminB7Mcg,
            vitaminB9McgPer100g = p.vitaminB9Mcg,
            vitaminB12McgPer100g = p.vitaminB12Mcg,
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
            calciumMgPer100g = input.calciumMgPer100g.coerceAtLeast(0.0),
            ironMgPer100g = input.ironMgPer100g.coerceAtLeast(0.0),
            magnesiumMgPer100g = input.magnesiumMgPer100g.coerceAtLeast(0.0),
            phosphorusMgPer100g = input.phosphorusMgPer100g.coerceAtLeast(0.0),
            potassiumMgPer100g = input.potassiumMgPer100g.coerceAtLeast(0.0),
            sodiumMgPer100g = input.sodiumMgPer100g.coerceAtLeast(0.0),
            zincMgPer100g = input.zincMgPer100g.coerceAtLeast(0.0),
            copperMgPer100g = input.copperMgPer100g.coerceAtLeast(0.0),
            manganeseMgPer100g = input.manganeseMgPer100g.coerceAtLeast(0.0),
            seleniumMcgPer100g = input.seleniumMcgPer100g.coerceAtLeast(0.0),
            iodineMcgPer100g = input.iodineMcgPer100g.coerceAtLeast(0.0),
            vitaminAMcgPer100g = input.vitaminAMcgPer100g.coerceAtLeast(0.0),
            vitaminCMgPer100g = input.vitaminCMgPer100g.coerceAtLeast(0.0),
            vitaminDMcgPer100g = input.vitaminDMcgPer100g.coerceAtLeast(0.0),
            vitaminEMgPer100g = input.vitaminEMgPer100g.coerceAtLeast(0.0),
            vitaminKMcgPer100g = input.vitaminKMcgPer100g.coerceAtLeast(0.0),
            vitaminB1MgPer100g = input.vitaminB1MgPer100g.coerceAtLeast(0.0),
            vitaminB2MgPer100g = input.vitaminB2MgPer100g.coerceAtLeast(0.0),
            vitaminB3MgPer100g = input.vitaminB3MgPer100g.coerceAtLeast(0.0),
            vitaminB5MgPer100g = input.vitaminB5MgPer100g.coerceAtLeast(0.0),
            vitaminB6MgPer100g = input.vitaminB6MgPer100g.coerceAtLeast(0.0),
            vitaminB7McgPer100g = input.vitaminB7McgPer100g.coerceAtLeast(0.0),
            vitaminB9McgPer100g = input.vitaminB9McgPer100g.coerceAtLeast(0.0),
            vitaminB12McgPer100g = input.vitaminB12McgPer100g.coerceAtLeast(0.0),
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
