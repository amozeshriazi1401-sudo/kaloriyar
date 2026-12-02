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
    val transFat: Double = 0.0
)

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
    val guidedTourCompleted: Boolean = true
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
    val customUnitGrams: Double = 0.0
)
