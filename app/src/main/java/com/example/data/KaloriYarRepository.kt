package com.example.data

import android.content.Context
import androidx.room.withTransaction
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

class KaloriYarRepository(
    private val context: Context,
    private val database: KaloriYarDatabase
) {
    private val dao = database.dao()

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    val profileFlow: Flow<UserProfileEntity?> = dao.observeProfile()
    val foodLogsFlow: Flow<List<FoodLogEntity>> = dao.observeAllFoodLogs()
    val customFoodsFlow: Flow<List<CustomFoodEntity>> = dao.observeCustomFoods()
    val favoritesFlow: Flow<List<FavoriteFoodEntity>> = dao.observeFavorites()
    val activityLogsFlow: Flow<List<ActivityLogEntity>> = dao.observeAllActivityLogs()
    val waterLogsFlow: Flow<List<WaterLogEntity>> = dao.observeAllWaterLogs()
    val weightEntriesFlow: Flow<List<WeightEntryEntity>> = dao.observeAllWeightEntries()

    suspend fun loadBuiltInFoods(): List<FoodItem> = withContext(Dispatchers.IO) {
        try {
            val json = context.assets.open("foods.json").bufferedReader().use { it.readText() }
            val listType = Types.newParameterizedType(List::class.java, FoodItem::class.java)
            val adapter = moshi.adapter<List<FoodItem>>(listType)
            adapter.fromJson(json).orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }

    suspend fun loadBuiltInActivities(): List<ActivityCatalogItem> = withContext(Dispatchers.IO) {
        try {
            val json = context.assets.open("activities.json").bufferedReader().use { it.readText() }
            val listType = Types.newParameterizedType(List::class.java, ActivityCatalogItem::class.java)
            val adapter = moshi.adapter<List<ActivityCatalogItem>>(listType)
            adapter.fromJson(json).orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun customFoodEntityToFoodItem(
        entity: CustomFoodEntity,
        baseBuiltIn: FoodItem? = null
    ): FoodItem {
        val units = buildList {
            if (entity.defaultUnit == "گرم") {
                add(FoodUnit("گرم", 1.0))
            } else {
                add(FoodUnit(entity.defaultUnit, entity.defaultUnitGrams.coerceAtLeast(1.0)))
                baseBuiltIn?.units?.forEach { baseUnit ->
                    if (baseUnit.label != entity.defaultUnit && baseUnit.label != "گرم") {
                        add(baseUnit)
                    }
                }
                add(FoodUnit("گرم", 1.0))
            }
        }
        return FoodItem(
            id = entity.id,
            name = entity.name,
            category = entity.category,
            per100g = macroPer100gFromEntity(entity),
            defaultUnit = entity.defaultUnit,
            units = units,
            isCustom = baseBuiltIn == null
        )
    }

    companion object {
        const val AUTO_STEP_ACTIVITY_ID = "auto-step-counter"

        private fun macroPer100gFromEntity(entity: CustomFoodEntity) = MacroPer100g(
            calories = entity.caloriesPer100g,
            protein = entity.proteinPer100g,
            carbs = entity.carbsPer100g,
            fat = entity.fatPer100g,
            sugar = entity.sugarPer100g,
            salt = entity.saltPer100g,
            transFat = entity.transFatPer100g,
            calciumMg = entity.calciumMgPer100g,
            ironMg = entity.ironMgPer100g,
            magnesiumMg = entity.magnesiumMgPer100g,
            phosphorusMg = entity.phosphorusMgPer100g,
            potassiumMg = entity.potassiumMgPer100g,
            sodiumMg = entity.sodiumMgPer100g,
            zincMg = entity.zincMgPer100g,
            copperMg = entity.copperMgPer100g,
            manganeseMg = entity.manganeseMgPer100g,
            seleniumMcg = entity.seleniumMcgPer100g,
            iodineMcg = entity.iodineMcgPer100g,
            vitaminAMcg = entity.vitaminAMcgPer100g,
            vitaminCMg = entity.vitaminCMgPer100g,
            vitaminDMcg = entity.vitaminDMcgPer100g,
            vitaminEMg = entity.vitaminEMgPer100g,
            vitaminKMcg = entity.vitaminKMcgPer100g,
            vitaminB1Mg = entity.vitaminB1MgPer100g,
            vitaminB2Mg = entity.vitaminB2MgPer100g,
            vitaminB3Mg = entity.vitaminB3MgPer100g,
            vitaminB5Mg = entity.vitaminB5MgPer100g,
            vitaminB6Mg = entity.vitaminB6MgPer100g,
            vitaminB7Mcg = entity.vitaminB7McgPer100g,
            vitaminB9Mcg = entity.vitaminB9McgPer100g,
            vitaminB12Mcg = entity.vitaminB12McgPer100g
        )

        data class MergedFoodCatalog(
            val builtInFoods: List<FoodItem>,
            val customFoods: List<FoodItem>,
            val allFoods: List<FoodItem>,
            val editedBuiltInFoodIds: Set<String>
        )

        fun mergeBuiltInAndCustomFoods(
            builtInFoods: List<FoodItem>,
            customEntities: List<CustomFoodEntity>,
            deletedBuiltInFoodIds: Set<String> = emptySet()
        ): MergedFoodCatalog {
            val builtInIds = builtInFoods.map { it.id }.toSet()
            val overridesById = customEntities
                .filter { it.id in builtInIds }
                .associateBy { it.id }

            fun entityToItem(entity: CustomFoodEntity, baseBuiltIn: FoodItem?): FoodItem {
                val units = buildList {
                    if (entity.defaultUnit == "گرم") {
                        add(FoodUnit("گرم", 1.0))
                    } else {
                        add(FoodUnit(entity.defaultUnit, entity.defaultUnitGrams.coerceAtLeast(1.0)))
                        baseBuiltIn?.units?.forEach { baseUnit ->
                            if (baseUnit.label != entity.defaultUnit && baseUnit.label != "گرم") {
                                add(baseUnit)
                            }
                        }
                        add(FoodUnit("گرم", 1.0))
                    }
                }
                return FoodItem(
                    id = entity.id,
                    name = entity.name,
                    category = entity.category,
                    per100g = macroPer100gFromEntity(entity),
                    defaultUnit = entity.defaultUnit,
                    units = units,
                    isCustom = baseBuiltIn == null
                )
            }

            val pureCustomItems = customEntities
                .filter { it.id !in builtInIds }
                .map { entityToItem(it, baseBuiltIn = null) }

            val effectiveBuiltIn = builtInFoods
                .filter { it.id !in deletedBuiltInFoodIds }
                .map { builtIn ->
                    val override = overridesById[builtIn.id]
                    if (override != null) entityToItem(override, baseBuiltIn = builtIn) else builtIn
                }

            return MergedFoodCatalog(
                builtInFoods = effectiveBuiltIn,
                customFoods = pureCustomItems,
                allFoods = pureCustomItems + effectiveBuiltIn,
                editedBuiltInFoodIds = overridesById.keys
            )
        }

        fun recalculateFoodLogEntry(
            log: FoodLogEntity,
            updatedFood: FoodItem,
            previousDefaultUnitLabel: String? = null
        ): FoodLogEntity {
            if (log.isQuickAdd || log.foodId != updatedFood.id) return log

            val (resolvedUnitLabel, resolvedGramsPerUnit) = when {
                log.unitLabel == "گرم" -> "گرم" to 1.0
                else -> {
                    val exactUnit = updatedFood.units.firstOrNull { it.label == log.unitLabel }
                    when {
                        exactUnit != null -> exactUnit.label to exactUnit.grams.coerceAtLeast(0.1)
                        previousDefaultUnitLabel != null &&
                            previousDefaultUnitLabel != "گرم" &&
                            log.unitLabel == previousDefaultUnitLabel &&
                            updatedFood.defaultUnit != "گرم" -> {
                            val newDef = updatedFood.units.firstOrNull { it.label == updatedFood.defaultUnit }
                                ?: updatedFood.units.firstOrNull { it.label != "گرم" }
                            if (newDef != null) newDef.label to newDef.grams.coerceAtLeast(0.1)
                            else log.unitLabel to log.gramsPerUnit.coerceAtLeast(0.1)
                        }
                        else -> log.unitLabel to log.gramsPerUnit.coerceAtLeast(0.1)
                    }
                }
            }

            val totalGrams = resolvedGramsPerUnit * log.quantity
            val factor = totalGrams / 100.0
            val baseUpdated = log.copy(
                foodName = updatedFood.name,
                unitLabel = resolvedUnitLabel,
                gramsPerUnit = resolvedGramsPerUnit,
                calories = (updatedFood.per100g.calories * factor).roundToInt(),
                protein = (updatedFood.per100g.protein * factor * 10.0).roundToInt() / 10.0,
                carbs = (updatedFood.per100g.carbs * factor * 10.0).roundToInt() / 10.0,
                fat = (updatedFood.per100g.fat * factor * 10.0).roundToInt() / 10.0,
                sugar = (updatedFood.per100g.sugar * factor * 10.0).roundToInt() / 10.0,
                salt = (updatedFood.per100g.salt * factor * 100.0).roundToInt() / 100.0,
                transFat = (updatedFood.per100g.transFat * factor * 100.0).roundToInt() / 100.0
            )
            return com.example.utils.MicronutrientHelper.applyMicronutrientsFromFood(
                log = baseUpdated,
                food = updatedFood
            )
        }
    }

    suspend fun backfillMissingMicronutrientsForLogs(allFoods: List<FoodItem>): Int =
        withContext(Dispatchers.IO) {
            val allLogs = dao.getAllFoodLogsOnce()
            val toUpdate = com.example.utils.MicronutrientHelper.computeBackfilledLogs(allLogs, allFoods)
            if (toUpdate.isEmpty()) return@withContext 0
            database.withTransaction {
                dao.updateFoodLogs(toUpdate)
            }
            toUpdate.size
        }

    suspend fun saveProfile(profile: UserProfileEntity) = dao.upsertProfile(profile)

    suspend fun addFoodLog(log: FoodLogEntity) = dao.insertFoodLog(log)

    suspend fun updateFoodLog(log: FoodLogEntity) = dao.updateFoodLog(log)

    suspend fun deleteFoodLog(id: Long) = dao.deleteFoodLogById(id)

    suspend fun copyMealFromDate(fromDateKey: String, toDateKey: String, mealType: MealType?): Int {
        val sourceLogs = dao.getFoodLogsForDateOnce(fromDateKey)
            .filter { mealType == null || it.mealType == mealType.key }
        if (sourceLogs.isEmpty()) return 0
        val copied = sourceLogs.map {
            it.copy(id = 0, dateKey = toDateKey, timestamp = System.currentTimeMillis())
        }
        dao.insertFoodLogs(copied)
        return copied.size
    }

    suspend fun saveCustomFood(food: CustomFoodEntity) = dao.upsertCustomFood(food)

    suspend fun saveCustomFoods(foods: List<CustomFoodEntity>) {
        if (foods.isNotEmpty()) {
            dao.insertCustomFoods(foods)
        }
    }

    suspend fun deleteCustomFood(id: String) = dao.deleteCustomFoodById(id)

    suspend fun saveFoodOverrideAndUpdateLogs(
        entity: CustomFoodEntity,
        updatedFood: FoodItem,
        previousDefaultUnitLabel: String?
    ): Int = database.withTransaction {
        dao.upsertCustomFood(entity)
        val existingLogs = dao.getFoodLogsByFoodIdOnce(entity.id)
        if (existingLogs.isEmpty()) return@withTransaction 0
        val recalculated = existingLogs.map {
            recalculateFoodLogEntry(it, updatedFood, previousDefaultUnitLabel)
        }
        dao.updateFoodLogs(recalculated)
        recalculated.size
    }

    suspend fun resetBuiltInFoodAndUpdateLogs(
        foodId: String,
        defaultBuiltInFood: FoodItem?,
        previousDefaultUnitLabel: String?
    ): Int = database.withTransaction {
        dao.deleteCustomFoodById(foodId)
        if (defaultBuiltInFood == null) return@withTransaction 0
        val existingLogs = dao.getFoodLogsByFoodIdOnce(foodId)
        if (existingLogs.isEmpty()) return@withTransaction 0
        val recalculated = existingLogs.map {
            recalculateFoodLogEntry(it, defaultBuiltInFood, previousDefaultUnitLabel)
        }
        dao.updateFoodLogs(recalculated)
        recalculated.size
    }

    suspend fun toggleFavorite(foodId: String, currentlyFavorite: Boolean) {
        if (currentlyFavorite) {
            dao.removeFavorite(foodId)
        } else {
            dao.addFavorite(FavoriteFoodEntity(foodId = foodId))
        }
    }

    suspend fun addActivityLog(log: ActivityLogEntity) = dao.insertActivityLog(log)

    suspend fun updateActivityLog(log: ActivityLogEntity) = dao.updateActivityLog(log)

    suspend fun deleteActivityLog(id: Long) = dao.deleteActivityLogById(id)

    suspend fun upsertAutoStepsLog(
        dateKey: String,
        steps: Int,
        minutes: Int = 0,
        met: Double = 3.5,
        caloriesBurned: Int,
        name: String
    ) {
        if (steps <= 0) return
        database.withTransaction {
            val existing = dao.getActivityLogByType(dateKey, AUTO_STEP_ACTIVITY_ID)
            if (existing != null) {
                dao.updateActivityLog(
                    existing.copy(
                        name = name,
                        minutes = minutes,
                        steps = steps,
                        met = met,
                        caloriesBurned = caloriesBurned,
                        timestamp = System.currentTimeMillis()
                    )
                )
            } else {
                dao.insertActivityLog(
                    ActivityLogEntity(
                        dateKey = dateKey,
                        activityId = AUTO_STEP_ACTIVITY_ID,
                        name = name,
                        minutes = minutes,
                        steps = steps,
                        met = met,
                        caloriesBurned = caloriesBurned,
                        isCustom = false
                    )
                )
            }
        }
    }

    suspend fun setWaterGlasses(dateKey: String, glasses: Int) {
        dao.upsertWaterLog(WaterLogEntity(dateKey = dateKey, glasses = glasses.coerceIn(0, 30)))
    }

    suspend fun addWeightEntry(dateKey: String, weightKg: Double, note: String = "") {
        database.withTransaction {
            val existing = dao.getAllWeightEntriesOnce().filter { it.dateKey == dateKey }
            existing.forEach { dao.deleteWeightEntryById(it.id) }
            dao.insertWeightEntry(
                WeightEntryEntity(
                    dateKey = dateKey,
                    weightKg = weightKg,
                    note = note
                )
            )
            // Update current weight in profile if this is the latest entry
            val allAfter = dao.getAllWeightEntriesOnce()
            val latest = allAfter.maxByOrNull { it.dateKey }
            val profile = dao.getProfileOnce()
            if (profile != null && latest != null) {
                dao.upsertProfile(profile.copy(currentWeightKg = latest.weightKg))
            }
        }
    }

    suspend fun deleteWeightEntry(id: Long) {
        database.withTransaction {
            dao.deleteWeightEntryById(id)
            val latest = dao.getAllWeightEntriesOnce().maxByOrNull { it.dateKey }
            val profile = dao.getProfileOnce()
            if (profile != null && latest != null) {
                dao.upsertProfile(profile.copy(currentWeightKg = latest.weightKg))
            }
        }
    }

    suspend fun exportBackupJson(
        preferences: BackupPreferences? = null,
        appVersion: String = "1.0"
    ): String = withContext(Dispatchers.IO) {
        val payload = BackupPayload(
            version = 2,
            appVersion = appVersion,
            exportedAt = System.currentTimeMillis(),
            profile = dao.getProfileOnce(),
            foodLogs = dao.getAllFoodLogsOnce(),
            customFoods = dao.getCustomFoodsOnce(),
            favorites = dao.getFavoritesOnce(),
            activityLogs = dao.getAllActivityLogsOnce(),
            waterLogs = dao.getAllWaterLogsOnce(),
            weightEntries = dao.getAllWeightEntriesOnce(),
            preferences = preferences
        )
        moshi.adapter(BackupPayload::class.java).indent("  ").toJson(payload)
    }

    suspend fun inspectBackupJson(json: String): Result<BackupInspectionSummary> = withContext(Dispatchers.IO) {
        try {
            val adapter = moshi.adapter(BackupPayload::class.java).lenient()
            val payload = adapter.fromJson(json)
                ?: return@withContext Result.failure(IllegalArgumentException("فایل پشتیبان نامعتبر است"))

            val hasAnyData = payload.profile != null ||
                payload.foodLogs.isNotEmpty() ||
                payload.customFoods.isNotEmpty() ||
                payload.activityLogs.isNotEmpty() ||
                payload.waterLogs.isNotEmpty() ||
                payload.weightEntries.isNotEmpty()
            if (!hasAnyData) {
                return@withContext Result.failure(IllegalArgumentException("این فایل حاوی اطلاعات کالری‌یار نیست"))
            }

            Result.success(
                BackupInspectionSummary(
                    schemaVersion = payload.version,
                    appVersion = payload.appVersion,
                    exportedAt = payload.exportedAt,
                    profileName = payload.profile?.name.orEmpty(),
                    hasProfile = payload.profile != null,
                    foodLogsCount = payload.foodLogs.size,
                    customFoodsCount = payload.customFoods.size,
                    activityLogsCount = payload.activityLogs.size,
                    waterLogsCount = payload.waterLogs.size,
                    weightEntriesCount = payload.weightEntries.size,
                    hasPreferences = payload.preferences != null
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importBackupJson(json: String): Result<BackupPayload> = withContext(Dispatchers.IO) {
        try {
            val adapter = moshi.adapter(BackupPayload::class.java).lenient()
            val payload = adapter.fromJson(json)
                ?: return@withContext Result.failure(IllegalArgumentException("فایل پشتیبان نامعتبر است"))

            database.withTransaction {
                clearAllInternal()
                payload.profile?.let {
                    dao.upsertProfile(it.copy(id = 1, onboardingCompleted = true))
                }
                if (payload.customFoods.isNotEmpty()) dao.insertCustomFoods(payload.customFoods)
                if (payload.favorites.isNotEmpty()) dao.insertFavorites(payload.favorites)
                if (payload.foodLogs.isNotEmpty()) dao.insertFoodLogs(payload.foodLogs.map { it.copy(id = 0) })
                if (payload.activityLogs.isNotEmpty()) dao.insertActivityLogs(payload.activityLogs.map { it.copy(id = 0) })
                if (payload.waterLogs.isNotEmpty()) dao.insertWaterLogs(payload.waterLogs)
                if (payload.weightEntries.isNotEmpty()) dao.insertWeightEntries(payload.weightEntries.map { it.copy(id = 0) })
            }
            Result.success(payload)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun clearAllData() {
        database.withTransaction {
            clearAllInternal()
        }
    }

    private suspend fun clearAllInternal() {
        dao.clearProfile()
        dao.clearFoodLogs()
        dao.clearCustomFoods()
        dao.clearFavorites()
        dao.clearActivityLogs()
        dao.clearWaterLogs()
        dao.clearWeightEntries()
    }
}
