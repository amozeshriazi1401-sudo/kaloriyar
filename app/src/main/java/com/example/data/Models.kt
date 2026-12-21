package com.example.data

import com.squareup.moshi.JsonClass

enum class Gender(val key: String, val label: String) {
    FEMALE("female", "خانم"),
    MALE("male", "آقا");

    companion object {
        fun fromKey(key: String): Gender = entries.firstOrNull { it.key == key } ?: FEMALE
    }
}

enum class WeeklyPace(
    val key: String,
    val label: String,
    val subtitle: String,
    val kgPerWeek: Double
) {
    MAINTAIN("maintain", "تثبیت وزن", "حفظ وزن فعلی بدون کاهش یا افزایش", 0.0),
    SLOW("slow", "آهسته و پایدار", "۰.۲۵ کیلوگرم در هفته", 0.25),
    MODERATE("moderate", "متعادل (پیشنهادی)", "۰.۵ کیلوگرم در هفته", 0.5),
    FAST("fast", "سریع", "۰.۷۵ کیلوگرم در هفته", 0.75);

    companion object {
        fun fromKey(key: String): WeeklyPace = entries.firstOrNull { it.key == key } ?: MODERATE
    }
}

enum class ActivityLevel(
    val key: String,
    val label: String,
    val description: String,
    val multiplier: Double
) {
    SEDENTARY("sedentary", "کم‌تحرک", "کار پشت‌میزی و بدون ورزش منظم", 1.2),
    LIGHT("light", "سبک", "پیاده‌روی روزانه یا ۱ تا ۳ روز ورزش سبک در هفته", 1.375),
    MODERATE("moderate", "متوسط", "۳ تا ۵ روز ورزش متوسط در هفته", 1.55),
    ACTIVE("active", "فعال", "۶ تا ۷ روز ورزش پرتحرک در هفته", 1.725),
    VERY_ACTIVE("very_active", "بسیار فعال", "ورزش حرفه‌ای روزانه یا کار بدنی سنگین", 1.9);

    companion object {
        fun fromKey(key: String): ActivityLevel = entries.firstOrNull { it.key == key } ?: LIGHT
    }
}

enum class MealType(val key: String, val label: String) {
    BREAKFAST("breakfast", "صبحانه"),
    LUNCH("lunch", "ناهار"),
    DINNER("dinner", "شام"),
    SNACK("snack", "میان‌وعده");

    companion object {
        fun fromKey(key: String): MealType = entries.firstOrNull { it.key == key } ?: LUNCH
    }
}

val FOOD_CATEGORIES = listOf(
    "همه",
    "غذاهای اصلی و پلوها",
    "خورشت‌ها",
    "آش و سوپ",
    "صبحانه",
    "نان و لبنیات",
    "دسر و شیرینی",
    "نوشیدنی",
    "میوه و تنقلات"
)

@JsonClass(generateAdapter = true)
data class MacroPer100g(
    val calories: Double,
    val protein: Double = 0.0,
    val carbs: Double = 0.0,
    val fat: Double = 0.0,
    val sugar: Double = 0.0,
    val salt: Double = 0.0,
    val transFat: Double = 0.0,
    // Minerals (11)
    val calciumMg: Double = 0.0,
    val ironMg: Double = 0.0,
    val magnesiumMg: Double = 0.0,
    val phosphorusMg: Double = 0.0,
    val potassiumMg: Double = 0.0,
    val sodiumMg: Double = 0.0,
    val zincMg: Double = 0.0,
    val copperMg: Double = 0.0,
    val manganeseMg: Double = 0.0,
    val seleniumMcg: Double = 0.0,
    val iodineMcg: Double = 0.0,
    // Vitamins (13)
    val vitaminAMcg: Double = 0.0,
    val vitaminCMg: Double = 0.0,
    val vitaminDMcg: Double = 0.0,
    val vitaminEMg: Double = 0.0,
    val vitaminKMcg: Double = 0.0,
    val vitaminB1Mg: Double = 0.0,
    val vitaminB2Mg: Double = 0.0,
    val vitaminB3Mg: Double = 0.0,
    val vitaminB5Mg: Double = 0.0,
    val vitaminB6Mg: Double = 0.0,
    val vitaminB7Mcg: Double = 0.0,
    val vitaminB9Mcg: Double = 0.0,
    val vitaminB12Mcg: Double = 0.0
)

/**
 * Aggregated totals for salt (grams) and all 24 micronutrients (11 minerals + 13 vitamins).
 */
data class MicronutrientTotals(
    val saltG: Double = 0.0,
    // Minerals (11)
    val calciumMg: Double = 0.0,
    val ironMg: Double = 0.0,
    val magnesiumMg: Double = 0.0,
    val phosphorusMg: Double = 0.0,
    val potassiumMg: Double = 0.0,
    val sodiumMg: Double = 0.0,
    val zincMg: Double = 0.0,
    val copperMg: Double = 0.0,
    val manganeseMg: Double = 0.0,
    val seleniumMcg: Double = 0.0,
    val iodineMcg: Double = 0.0,
    // Vitamins (13)
    val vitaminAMcg: Double = 0.0,
    val vitaminCMg: Double = 0.0,
    val vitaminDMcg: Double = 0.0,
    val vitaminEMg: Double = 0.0,
    val vitaminKMcg: Double = 0.0,
    val vitaminB1Mg: Double = 0.0,
    val vitaminB2Mg: Double = 0.0,
    val vitaminB3Mg: Double = 0.0,
    val vitaminB5Mg: Double = 0.0,
    val vitaminB6Mg: Double = 0.0,
    val vitaminB7Mcg: Double = 0.0,
    val vitaminB9Mcg: Double = 0.0,
    val vitaminB12Mcg: Double = 0.0
) {
    operator fun plus(o: MicronutrientTotals) = MicronutrientTotals(
        saltG = saltG + o.saltG,
        calciumMg = calciumMg + o.calciumMg,
        ironMg = ironMg + o.ironMg,
        magnesiumMg = magnesiumMg + o.magnesiumMg,
        phosphorusMg = phosphorusMg + o.phosphorusMg,
        potassiumMg = potassiumMg + o.potassiumMg,
        sodiumMg = sodiumMg + o.sodiumMg,
        zincMg = zincMg + o.zincMg,
        copperMg = copperMg + o.copperMg,
        manganeseMg = manganeseMg + o.manganeseMg,
        seleniumMcg = seleniumMcg + o.seleniumMcg,
        iodineMcg = iodineMcg + o.iodineMcg,
        vitaminAMcg = vitaminAMcg + o.vitaminAMcg,
        vitaminCMg = vitaminCMg + o.vitaminCMg,
        vitaminDMcg = vitaminDMcg + o.vitaminDMcg,
        vitaminEMg = vitaminEMg + o.vitaminEMg,
        vitaminKMcg = vitaminKMcg + o.vitaminKMcg,
        vitaminB1Mg = vitaminB1Mg + o.vitaminB1Mg,
        vitaminB2Mg = vitaminB2Mg + o.vitaminB2Mg,
        vitaminB3Mg = vitaminB3Mg + o.vitaminB3Mg,
        vitaminB5Mg = vitaminB5Mg + o.vitaminB5Mg,
        vitaminB6Mg = vitaminB6Mg + o.vitaminB6Mg,
        vitaminB7Mcg = vitaminB7Mcg + o.vitaminB7Mcg,
        vitaminB9Mcg = vitaminB9Mcg + o.vitaminB9Mcg,
        vitaminB12Mcg = vitaminB12Mcg + o.vitaminB12Mcg
    )

    operator fun div(divisor: Double): MicronutrientTotals {
        val d = if (divisor <= 0.0) 1.0 else divisor
        return MicronutrientTotals(
            saltG = saltG / d,
            calciumMg = calciumMg / d,
            ironMg = ironMg / d,
            magnesiumMg = magnesiumMg / d,
            phosphorusMg = phosphorusMg / d,
            potassiumMg = potassiumMg / d,
            sodiumMg = sodiumMg / d,
            zincMg = zincMg / d,
            copperMg = copperMg / d,
            manganeseMg = manganeseMg / d,
            seleniumMcg = seleniumMcg / d,
            iodineMcg = iodineMcg / d,
            vitaminAMcg = vitaminAMcg / d,
            vitaminCMg = vitaminCMg / d,
            vitaminDMcg = vitaminDMcg / d,
            vitaminEMg = vitaminEMg / d,
            vitaminKMcg = vitaminKMcg / d,
            vitaminB1Mg = vitaminB1Mg / d,
            vitaminB2Mg = vitaminB2Mg / d,
            vitaminB3Mg = vitaminB3Mg / d,
            vitaminB5Mg = vitaminB5Mg / d,
            vitaminB6Mg = vitaminB6Mg / d,
            vitaminB7Mcg = vitaminB7Mcg / d,
            vitaminB9Mcg = vitaminB9Mcg / d,
            vitaminB12Mcg = vitaminB12Mcg / d
        )
    }

    fun hasAnyMicronutrients(): Boolean =
        calciumMg > 0.0 || ironMg > 0.0 || magnesiumMg > 0.0 || phosphorusMg > 0.0 ||
            potassiumMg > 0.0 || sodiumMg > 0.0 || zincMg > 0.0 || copperMg > 0.0 ||
            manganeseMg > 0.0 || seleniumMcg > 0.0 || iodineMcg > 0.0 ||
            vitaminAMcg > 0.0 || vitaminCMg > 0.0 || vitaminDMcg > 0.0 || vitaminEMg > 0.0 ||
            vitaminKMcg > 0.0 || vitaminB1Mg > 0.0 || vitaminB2Mg > 0.0 || vitaminB3Mg > 0.0 ||
            vitaminB5Mg > 0.0 || vitaminB6Mg > 0.0 || vitaminB7Mcg > 0.0 || vitaminB9Mcg > 0.0 ||
            vitaminB12Mcg > 0.0
}

@JsonClass(generateAdapter = true)
data class FoodUnit(
    val label: String,
    val grams: Double
)

@JsonClass(generateAdapter = true)
data class FoodItem(
    val id: String,
    val name: String,
    val category: String,
    val per100g: MacroPer100g,
    val defaultUnit: String,
    val units: List<FoodUnit>,
    val isCustom: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ActivityCatalogItem(
    val id: String,
    val name: String,
    val category: String,
    val met: Double,
    val description: String = ""
)

@JsonClass(generateAdapter = true)
data class BackupPreferences(
    val language: String = "fa",
    val themeMode: String = "system",
    val biweeklyWeighInEnabled: Boolean = true,
    val biweeklyWeighInWeekday: Int = 0,
    val biweeklyWeighInNextDueDate: String = "",
    val guidedTourCompleted: Boolean = true,
    val deletedBuiltInFoodIds: List<String> = emptyList()
)

@JsonClass(generateAdapter = true)
data class BackupPayload(
    val version: Int = 2,
    val appVersion: String = "1.0",
    val exportedAt: Long = System.currentTimeMillis(),
    val profile: UserProfileEntity? = null,
    val foodLogs: List<FoodLogEntity> = emptyList(),
    val customFoods: List<CustomFoodEntity> = emptyList(),
    val favorites: List<FavoriteFoodEntity> = emptyList(),
    val activityLogs: List<ActivityLogEntity> = emptyList(),
    val waterLogs: List<WaterLogEntity> = emptyList(),
    val weightEntries: List<WeightEntryEntity> = emptyList(),
    val preferences: BackupPreferences? = null
)

data class BackupInspectionSummary(
    val schemaVersion: Int,
    val appVersion: String,
    val exportedAt: Long,
    val profileName: String,
    val hasProfile: Boolean,
    val foodLogsCount: Int,
    val customFoodsCount: Int,
    val activityLogsCount: Int,
    val waterLogsCount: Int,
    val weightEntriesCount: Int,
    val hasPreferences: Boolean
)

data class CustomFoodInput(
    val name: String,
    val category: String,
    val caloriesPer100g: Double,
    val proteinPer100g: Double = 0.0,
    val carbsPer100g: Double = 0.0,
    val fatPer100g: Double = 0.0,
    val sugarPer100g: Double = 0.0,
    val saltPer100g: Double = 0.0,
    val transFatPer100g: Double = 0.0,
    val customUnitLabel: String = "",
    val customUnitGrams: Double = 0.0,
    // Minerals (11)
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
    // Vitamins (13)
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
    val vitaminB12McgPer100g: Double = 0.0
)
