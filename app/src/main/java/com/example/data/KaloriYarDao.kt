package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface KaloriYarDao {

    // --- Profile ---
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfileOnce(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    // --- Food Logs ---
    @Query("SELECT * FROM food_logs ORDER BY timestamp DESC")
    fun observeAllFoodLogs(): Flow<List<FoodLogEntity>>

    @Query("SELECT * FROM food_logs")
    suspend fun getAllFoodLogsOnce(): List<FoodLogEntity>

    @Query("SELECT * FROM food_logs WHERE dateKey = :dateKey ORDER BY timestamp ASC")
    suspend fun getFoodLogsForDateOnce(dateKey: String): List<FoodLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoodLog(log: FoodLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFoodLogs(logs: List<FoodLogEntity>)

    @Query("SELECT * FROM food_logs WHERE foodId = :foodId AND isQuickAdd = 0")
    suspend fun getFoodLogsByFoodIdOnce(foodId: String): List<FoodLogEntity>

    @Update
    suspend fun updateFoodLog(log: FoodLogEntity)

    @Update
    suspend fun updateFoodLogs(logs: List<FoodLogEntity>)

    @Query("DELETE FROM food_logs WHERE id = :id")
    suspend fun deleteFoodLogById(id: Long)

    // --- Custom Foods ---
    @Query("SELECT * FROM custom_foods ORDER BY createdAt DESC")
    fun observeCustomFoods(): Flow<List<CustomFoodEntity>>

    @Query("SELECT * FROM custom_foods")
    suspend fun getCustomFoodsOnce(): List<CustomFoodEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCustomFood(food: CustomFoodEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomFoods(foods: List<CustomFoodEntity>)

    @Query("DELETE FROM custom_foods WHERE id = :id")
    suspend fun deleteCustomFoodById(id: String)

    // --- Favorites ---
    @Query("SELECT * FROM favorite_foods ORDER BY addedAt DESC")
    fun observeFavorites(): Flow<List<FavoriteFoodEntity>>

    @Query("SELECT * FROM favorite_foods")
    suspend fun getFavoritesOnce(): List<FavoriteFoodEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun addFavorite(fav: FavoriteFoodEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorites(favs: List<FavoriteFoodEntity>)

    @Query("DELETE FROM favorite_foods WHERE foodId = :foodId")
    suspend fun removeFavorite(foodId: String)

    // --- Activity Logs ---
    @Query("SELECT * FROM activity_logs ORDER BY timestamp DESC")
    fun observeAllActivityLogs(): Flow<List<ActivityLogEntity>>

    @Query("SELECT * FROM activity_logs")
    suspend fun getAllActivityLogsOnce(): List<ActivityLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLog(log: ActivityLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivityLogs(logs: List<ActivityLogEntity>)

    @Update
    suspend fun updateActivityLog(log: ActivityLogEntity)

    @Query("SELECT * FROM activity_logs WHERE dateKey = :dateKey AND activityId = :activityId LIMIT 1")
    suspend fun getActivityLogByType(dateKey: String, activityId: String): ActivityLogEntity?

    @Query("DELETE FROM activity_logs WHERE id = :id")
    suspend fun deleteActivityLogById(id: Long)

    // --- Water Logs ---
    @Query("SELECT * FROM water_logs")
    fun observeAllWaterLogs(): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs")
    suspend fun getAllWaterLogsOnce(): List<WaterLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWaterLog(log: WaterLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWaterLogs(logs: List<WaterLogEntity>)

    // --- Weight Entries ---
    @Query("SELECT * FROM weight_entries ORDER BY dateKey ASC, timestamp ASC")
    fun observeAllWeightEntries(): Flow<List<WeightEntryEntity>>

    @Query("SELECT * FROM weight_entries ORDER BY dateKey ASC, timestamp ASC")
    suspend fun getAllWeightEntriesOnce(): List<WeightEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightEntry(entry: WeightEntryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWeightEntries(entries: List<WeightEntryEntity>)

    @Query("DELETE FROM weight_entries WHERE id = :id")
    suspend fun deleteWeightEntryById(id: Long)

    // --- Clear All ---
    @Query("DELETE FROM user_profile")
    suspend fun clearProfile()

    @Query("DELETE FROM food_logs")
    suspend fun clearFoodLogs()

    @Query("DELETE FROM custom_foods")
    suspend fun clearCustomFoods()

    @Query("DELETE FROM favorite_foods")
    suspend fun clearFavorites()

    @Query("DELETE FROM activity_logs")
    suspend fun clearActivityLogs()

    @Query("DELETE FROM water_logs")
    suspend fun clearWaterLogs()

    @Query("DELETE FROM weight_entries")
    suspend fun clearWeightEntries()
}
