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
    val timestamp: Long = System.currentTimeMillis()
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
    val createdAt: Long = System.currentTimeMillis()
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
