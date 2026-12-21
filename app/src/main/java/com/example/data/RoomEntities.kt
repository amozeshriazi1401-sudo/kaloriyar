package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val name: String = "",
    val gender: String = Gender.FEMALE.key,
    val age: Int = 28,
    val heightCm: Double = 165.0,
    val currentWeightKg: Double = 70.0,
    val startWeightKg: Double = 70.0,
    val targetWeightKg: Double = 63.0,
    val weeklyPace: String = WeeklyPace.MODERATE.key,
    val activityLevel: String = ActivityLevel.LIGHT.key,
    val addExerciseToGoal: Boolean = true,
    val customCalories: Int? = null,
    val proteinPct: Int = 30,
    val carbsPct: Int = 45,
    val fatPct: Int = 25,
    val onboardingCompleted: Boolean = false
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "food_logs")
data class FoodLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val mealType: String,
    val foodId: String,
    val foodName: String,
    val unitLabel: String,
    val quantity: Double,
    val gramsPerUnit: Double,
    val calories: Int,
    val protein: Double,
    val carbs: Double,
    val fat: Double,
    val sugar: Double = 0.0,
    val salt: Double = 0.0,
    val transFat: Double = 0.0,
    val isQuickAdd: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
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

@JsonClass(generateAdapter = true)
@Entity(tableName = "custom_foods")
data class CustomFoodEntity(
    @PrimaryKey val id: String,
    val name: String,
    val category: String,
    val caloriesPer100g: Double,
    val proteinPer100g: Double = 0.0,
    val carbsPer100g: Double = 0.0,
    val fatPer100g: Double = 0.0,
    val sugarPer100g: Double = 0.0,
    val saltPer100g: Double = 0.0,
    val transFatPer100g: Double = 0.0,
    val defaultUnit: String = "گرم",
    val defaultUnitGrams: Double = 1.0,
    val createdAt: Long = System.currentTimeMillis(),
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

@JsonClass(generateAdapter = true)
@Entity(tableName = "favorite_foods")
data class FavoriteFoodEntity(
    @PrimaryKey val foodId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "activity_logs")
data class ActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val activityId: String,
    val name: String,
    val minutes: Int = 0,
    val steps: Int = 0,
    val met: Double = 0.0,
    val caloriesBurned: Int,
    val isCustom: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "water_logs")
data class WaterLogEntity(
    @PrimaryKey val dateKey: String,
    val glasses: Int = 0
)

@JsonClass(generateAdapter = true)
@Entity(tableName = "weight_entries")
data class WeightEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,
    val weightKg: Double,
    val note: String = "",
    val timestamp: Long = System.currentTimeMillis()
)
