package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityCatalogItem
import com.example.data.ActivityLevel
import com.example.data.ActivityLogEntity
import com.example.data.CustomFoodEntity
import com.example.data.CustomFoodInput
import com.example.data.FoodItem
import com.example.data.FoodLogEntity
import com.example.data.FoodUnit
import com.example.data.Gender
import com.example.data.KaloriYarDatabase
import com.example.data.KaloriYarRepository
import com.example.data.MealType
import com.example.data.UserProfileEntity
import com.example.data.WaterLogEntity
import com.example.data.WeeklyPace
import com.example.data.WeightEntryEntity
import com.example.utils.AppLanguage
import com.example.utils.AutoStepCounterManager
import com.example.utils.AutoStepState
import com.example.utils.JalaliCalendar
import com.example.utils.NutritionCalculator
import com.example.utils.NutritionTargets
import com.example.utils.PersianTextUtils
import com.example.utils.localizedLabel
import com.example.utils.trLang
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

enum class AppTab(val route: String, val label: String) {
    DASHBOARD("dashboard", "امروز"),
    FOOD("food", "ثبت غذا"),
    ACTIVITY("activity", "ورزش"),
    ANALYTICS("analytics", "گزارش‌ها"),
    SETTINGS("settings", "تنظیمات")
}

data class DailySummary(
    val dateKey: String,
    val consumedCalories: Int,
    val burnedCalories: Int,
    val baseGoalCalories: Int,
    val effectiveGoalCalories: Int,
    val remainingCalories: Int,
    val proteinGrams: Double,
    val carbsGrams: Double,
    val fatGrams: Double,
    val waterGlasses: Int,
    val foodLogs: List<FoodLogEntity>,
    val activityLogs: List<ActivityLogEntity>
)

data class KaloriYarUiState(
    val isLoading: Boolean = true,
    val profile: UserProfileEntity? = null,
    val targets: NutritionTargets = NutritionCalculator.calculateTargets(UserProfileEntity()),
    val selectedDateKey: String = JalaliCalendar.getTodayDateKey(),
    val builtInFoods: List<FoodItem> = emptyList(),
    val customFoods: List<FoodItem> = emptyList(),
    val allFoods: List<FoodItem> = emptyList(),
    val favoriteFoodIds: Set<String> = emptySet(),
    val recentFoodIds: List<String> = emptyList(),
    val builtInActivities: List<ActivityCatalogItem> = emptyList(),
    val allFoodLogs: List<FoodLogEntity> = emptyList(),
    val allActivityLogs: List<ActivityLogEntity> = emptyList(),
    val allWaterLogs: Map<String, Int> = emptyMap(),
    val weightEntries: List<WeightEntryEntity> = emptyList()
) {
    val needsOnboarding: Boolean
        get() = !isLoading && (profile == null || !profile.onboardingCompleted)

    fun summaryForDate(dateKey: String): DailySummary {
        val dayFoods = allFoodLogs.filter { it.dateKey == dateKey }
        val dayActivities = allActivityLogs.filter { it.dateKey == dateKey }
        val consumed = dayFoods.sumOf { it.calories }
        val burned = dayActivities.sumOf { it.caloriesBurned }
        val baseGoal = targets.effectiveBaseCalories
        val addExercise = profile?.addExerciseToGoal ?: true
        val effectiveGoal = if (addExercise) baseGoal + burned else baseGoal
        val remaining = effectiveGoal - consumed

        return DailySummary(
            dateKey = dateKey,
            consumedCalories = consumed,
            burnedCalories = burned,
            baseGoalCalories = baseGoal,
            effectiveGoalCalories = effectiveGoal,
            remainingCalories = remaining,
            proteinGrams = dayFoods.sumOf { it.protein },
            carbsGrams = dayFoods.sumOf { it.carbs },
            fatGrams = dayFoods.sumOf { it.fat },
            waterGlasses = allWaterLogs[dateKey] ?: 0,
            foodLogs = dayFoods,
            activityLogs = dayActivities
        )
    }

    val selectedDaySummary: DailySummary
        get() = summaryForDate(selectedDateKey)
}

private data class CatalogState(
    val isLoaded: Boolean = false,
    val builtInFoods: List<FoodItem> = emptyList(),
    val builtInActivities: List<ActivityCatalogItem> = emptyList()
)

private data class LogsBundle(
    val foodLogs: List<FoodLogEntity> = emptyList(),
    val activityLogs: List<ActivityLogEntity> = emptyList(),
    val waterLogs: List<WaterLogEntity> = emptyList(),
    val weightEntries: List<WeightEntryEntity> = emptyList()
)

private data class MetaBundle(
    val profile: UserProfileEntity? = null,
    val customFoods: List<CustomFoodEntity> = emptyList(),
    val favorites: List<String> = emptyList()
)

class KaloriYarViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = KaloriYarRepository(
        context = application,
        database = KaloriYarDatabase.getInstance(application)
    )

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _language = MutableStateFlow(
        AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.FA.code))
    )
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _showGuidedTour = MutableStateFlow(false)
    val showGuidedTour: StateFlow<Boolean> = _showGuidedTour.asStateFlow()

    private val autoStepManager = AutoStepCounterManager(
        context = application,
        onTodayStepsUpdated = { dateKey, steps ->
            syncAutoStepsToDatabase(dateKey, steps)
        }
    )
    val autoStepState: StateFlow<AutoStepState> = autoStepManager.state

    private val _selectedDateKey = MutableStateFlow(JalaliCalendar.getTodayDateKey())
    private val _catalogState = MutableStateFlow(CatalogState())
    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    private val _activeTab = MutableStateFlow(AppTab.DASHBOARD)
    val activeTab: StateFlow<AppTab> = _activeTab

    private val _pendingMealFilter = MutableStateFlow(MealType.LUNCH)
    val pendingMealFilter: StateFlow<MealType> = _pendingMealFilter

    private val logsFlow = combine(
        repository.foodLogsFlow,
        repository.activityLogsFlow,
        repository.waterLogsFlow,
        repository.weightEntriesFlow
    ) { foods, activities, waters, weights ->
        LogsBundle(foods, activities, waters, weights)
    }

    private val metaFlow = combine(
        repository.profileFlow,
        repository.customFoodsFlow,
        repository.favoritesFlow
    ) { profile, customFoods, favs ->
        MetaBundle(profile, customFoods, favs.map { it.foodId })
    }

    val uiState: StateFlow<KaloriYarUiState> = combine(
        _catalogState,
        _selectedDateKey,
        metaFlow,
        logsFlow
    ) { catalog, dateKey, meta, logs ->
        val customFoodItems = meta.customFoods.map { repository.customFoodEntityToFoodItem(it) }
        val allFoods = customFoodItems + catalog.builtInFoods
        val effectiveProfile = meta.profile ?: UserProfileEntity()
        val targets = NutritionCalculator.calculateTargets(effectiveProfile)
        val recentIds = logs.foodLogs
            .filter { !it.isQuickAdd }
            .map { it.foodId }
            .distinct()
            .take(25)

        KaloriYarUiState(
            isLoading = !catalog.isLoaded,
            profile = meta.profile,
            targets = targets,
            selectedDateKey = dateKey,
            builtInFoods = catalog.builtInFoods,
            customFoods = customFoodItems,
            allFoods = allFoods,
            favoriteFoodIds = meta.favorites.toSet(),
            recentFoodIds = recentIds,
            builtInActivities = catalog.builtInActivities,
            allFoodLogs = logs.foodLogs,
            allActivityLogs = logs.activityLogs,
            allWaterLogs = logs.waterLogs.associate { it.dateKey to it.glasses },
            weightEntries = logs.weightEntries
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = KaloriYarUiState(isLoading = true)
    )

    init {
        autoStepManager.refreshPermissionAndStart()
        viewModelScope.launch {
            val foods = repository.loadBuiltInFoods()
            val activities = repository.loadBuiltInActivities()
            _catalogState.value = CatalogState(
                isLoaded = true,
                builtInFoods = foods,
                builtInActivities = activities
            )
            val initialSteps = autoStepManager.state.value
            if (initialSteps.hasHardwareSensor && initialSteps.hasPermission && initialSteps.isEnabled && initialSteps.todaySteps > 0) {
                syncAutoStepsToDatabase(initialSteps.dateKey, initialSteps.todaySteps)
            }
        }
    }

    override fun onCleared() {
        autoStepManager.stopListening()
        super.onCleared()
    }

    private fun syncAutoStepsToDatabase(dateKey: String, steps: Int) {
        if (steps <= 0) return
        viewModelScope.launch {
            val weight = uiState.value.profile?.currentWeightKg ?: 70.0
            val burned = NutritionCalculator.calculateStepsCalories(steps, weight)
            val label = trLang(
                _language.value,
                "قدم‌شمار خودکار (${PersianTextUtils.formatInt(steps)} قدم)",
                "Auto Step Counter ($steps steps)"
            )
            repository.upsertAutoStepsLog(
                dateKey = dateKey,
                steps = steps,
                caloriesBurned = burned,
                name = label
            )
        }
    }

    fun needsStepRuntimePermission(): Boolean = autoStepManager.needsRuntimePermission()

    fun refreshStepCounter() {
        autoStepManager.refreshPermissionAndStart()
    }

    fun onStepPermissionResult(granted: Boolean) {
        autoStepManager.refreshPermissionAndStart()
        if (granted) {
            val cur = autoStepManager.state.value
            if (cur.todaySteps > 0) {
                syncAutoStepsToDatabase(cur.dateKey, cur.todaySteps)
            }
            emitToast(
                trLang(
                    _language.value,
                    "قدم‌شمار خودکار فعال شد! از این پس قدم‌های شما خودکار شمرده می‌شود.",
                    "Automatic step counter enabled! Your daily steps will be counted automatically."
                )
            )
        } else {
            emitToast(
                trLang(
                    _language.value,
                    "مجوز قدم‌شمار داده نشد؛ همچنان می‌توانید قدم‌ها را به‌صورت دستی ثبت کنید.",
                    "Activity recognition permission denied. You can still log steps manually."
                )
            )
        }
    }

    fun setAutoStepsEnabled(enabled: Boolean) {
        autoStepManager.setEnabled(enabled)
        emitToast(
            if (enabled) {
                trLang(_language.value, "قدم‌شمار خودکار روشن شد", "Auto step counter turned on")
            } else {
                trLang(_language.value, "قدم‌شمار خودکار موقتاً متوقف شد", "Auto step counter paused")
            }
        )
    }

    fun setLanguage(lang: AppLanguage) {
        prefs.edit().putString(KEY_LANGUAGE, lang.code).apply()
        _language.value = lang
        emitToast(
            if (lang.isEnglish) "App language switched to English"
            else "زبان برنامه به فارسی تغییر یافت"
        )
    }

    fun dismissGuidedTour() {
        prefs.edit().putBoolean(KEY_TOUR_COMPLETED, true).apply()
        _showGuidedTour.value = false
        _activeTab.value = AppTab.DASHBOARD
    }

    fun replayGuidedTour() {
        _activeTab.value = AppTab.DASHBOARD
        _showGuidedTour.value = true
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun openFoodLoggerForMeal(mealType: MealType) {
        _pendingMealFilter.value = mealType
        _activeTab.value = AppTab.FOOD
    }

    fun setPendingMeal(mealType: MealType) {
        _pendingMealFilter.value = mealType
    }

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun shiftDate(deltaDays: Int) {
        _selectedDateKey.value = JalaliCalendar.addDays(_selectedDateKey.value, deltaDays)
    }

    fun jumpToToday() {
        _selectedDateKey.value = JalaliCalendar.getTodayDateKey()
    }

    fun completeOnboarding(
        name: String,
        gender: Gender,
        age: Int,
        heightCm: Double,
        currentWeightKg: Double,
        targetWeightKg: Double,
        weeklyPace: WeeklyPace,
        activityLevel: ActivityLevel
    ) {
        viewModelScope.launch {
            val profile = UserProfileEntity(
                id = 1,
                name = name.trim(),
                gender = gender.key,
                age = age.coerceIn(12, 100),
                heightCm = heightCm.coerceIn(100.0, 230.0),
                currentWeightKg = currentWeightKg.coerceIn(30.0, 250.0),
                startWeightKg = currentWeightKg.coerceIn(30.0, 250.0),
                targetWeightKg = targetWeightKg.coerceIn(30.0, 250.0),
                weeklyPace = weeklyPace.key,
                activityLevel = activityLevel.key,
                addExerciseToGoal = true,
                onboardingCompleted = true
            )
            repository.saveProfile(profile)
            repository.addWeightEntry(
                dateKey = JalaliCalendar.getTodayDateKey(),
                weightKg = profile.currentWeightKg,
                note = "وزن شروع"
            )
            // Always start first launch & initial guided tour in Persian as requested
            prefs.edit()
                .putString(KEY_LANGUAGE, AppLanguage.FA.code)
                .putBoolean(KEY_TOUR_COMPLETED, false)
                .apply()
            _language.value = AppLanguage.FA
            _activeTab.value = AppTab.DASHBOARD
            _showGuidedTour.value = true
            emitToast("پروفایل شما با موفقیت ذخیره شد! راهنمای سریع برنامه شروع شد.")
        }
    }

    fun logFood(food: FoodItem, mealType: MealType, unit: FoodUnit, quantity: Double) {
        if (quantity <= 0.0) return
        viewModelScope.launch {
            val totalGrams = unit.grams * quantity
            val factor = totalGrams / 100.0
            val entry = FoodLogEntity(
                dateKey = _selectedDateKey.value,
                mealType = mealType.key,
                foodId = food.id,
                foodName = food.name,
                unitLabel = unit.label,
                quantity = quantity,
                gramsPerUnit = unit.grams,
                calories = (food.per100g.calories * factor).roundToInt(),
                protein = (food.per100g.protein * factor * 10.0).roundToInt() / 10.0,
                carbs = (food.per100g.carbs * factor * 10.0).roundToInt() / 10.0,
                fat = (food.per100g.fat * factor * 10.0).roundToInt() / 10.0,
                sugar = (food.per100g.sugar * factor * 10.0).roundToInt() / 10.0,
                salt = (food.per100g.salt * factor * 100.0).roundToInt() / 100.0,
                transFat = (food.per100g.transFat * factor * 100.0).roundToInt() / 100.0,
                isQuickAdd = false
            )
            repository.addFoodLog(entry)
            emitToast("«${food.name}» به ${mealType.label} اضافه شد (${PersianTextUtils.formatInt(entry.calories)} کالری)")
        }
    }

    fun logQuickAdd(
        title: String,
        mealType: MealType,
        calories: Int,
        protein: Double = 0.0,
        carbs: Double = 0.0,
        fat: Double = 0.0
    ) {
        if (calories <= 0) return
        viewModelScope.launch {
            val cleanTitle = title.trim().ifEmpty { "ثبت سریع کالری" }
            val entry = FoodLogEntity(
                dateKey = _selectedDateKey.value,
                mealType = mealType.key,
                foodId = "quick-${UUID.randomUUID()}",
                foodName = cleanTitle,
                unitLabel = "ثبت سریع",
                quantity = 1.0,
                gramsPerUnit = 1.0,
                calories = calories,
                protein = protein,
                carbs = carbs,
                fat = fat,
                isQuickAdd = true
            )
            repository.addFoodLog(entry)
            emitToast("${PersianTextUtils.formatInt(calories)} کالری به ${mealType.label} اضافه شد")
        }
    }

    fun updateFoodLogQuantity(log: FoodLogEntity, newQuantity: Double, newMealType: MealType) {
        if (newQuantity <= 0.0) return
        viewModelScope.launch {
            val ratio = if (log.quantity > 0.0) newQuantity / log.quantity else 1.0
            val updated = log.copy(
                mealType = newMealType.key,
                quantity = newQuantity,
                calories = (log.calories * ratio).roundToInt(),
                protein = (log.protein * ratio * 10.0).roundToInt() / 10.0,
                carbs = (log.carbs * ratio * 10.0).roundToInt() / 10.0,
                fat = (log.fat * ratio * 10.0).roundToInt() / 10.0,
                sugar = (log.sugar * ratio * 10.0).roundToInt() / 10.0,
                salt = (log.salt * ratio * 100.0).roundToInt() / 100.0,
                transFat = (log.transFat * ratio * 100.0).roundToInt() / 100.0
            )
            repository.updateFoodLog(updated)
            emitToast("وعده با موفقیت ویرایش شد")
        }
    }

    fun deleteFoodLog(id: Long) {
        viewModelScope.launch {
            repository.deleteFoodLog(id)
            emitToast("مورد از لیست غذاها حذف شد")
        }
    }

    fun copyMealFromYesterday(mealType: MealType?) {
        viewModelScope.launch {
            val current = _selectedDateKey.value
            val yesterday = JalaliCalendar.addDays(current, -1)
            val count = repository.copyMealFromDate(yesterday, current, mealType)
            if (count > 0) {
                val label = mealType?.label ?: "تمام وعده‌ها"
                emitToast("${PersianTextUtils.formatInt(count)} مورد از $label روز قبل کپی شد")
            } else {
                emitToast("غذایی در روز قبل برای کپی یافت نشد")
            }
        }
    }

    fun saveCustomFood(input: CustomFoodInput) {
        viewModelScope.launch {
            val cleanUnit = input.customUnitLabel.trim()
            val hasCustomServing = cleanUnit.isNotEmpty() && cleanUnit != "گرم" && input.customUnitGrams > 0.0
            val custom = CustomFoodEntity(
                id = "custom-${UUID.randomUUID()}",
                name = input.name.trim(),
                category = input.category,
                caloriesPer100g = input.caloriesPer100g.coerceAtLeast(0.0),
                proteinPer100g = input.proteinPer100g.coerceAtLeast(0.0),
                carbsPer100g = input.carbsPer100g.coerceAtLeast(0.0),
                fatPer100g = input.fatPer100g.coerceAtLeast(0.0),
                sugarPer100g = input.sugarPer100g.coerceAtLeast(0.0),
                saltPer100g = input.saltPer100g.coerceAtLeast(0.0),
                transFatPer100g = input.transFatPer100g.coerceAtLeast(0.0),
                defaultUnit = if (hasCustomServing) cleanUnit else "گرم",
                defaultUnitGrams = if (hasCustomServing) input.customUnitGrams else 1.0
            )
            repository.saveCustomFood(custom)
            emitToast("ماده غذایی «${custom.name}» ذخیره شد و از این پس قابل ثبت است")
        }
    }

    fun deleteCustomFood(id: String) {
        viewModelScope.launch {
            repository.deleteCustomFood(id)
            emitToast("غذای سفارشی حذف شد")
        }
    }

    fun toggleFavorite(foodId: String) {
        viewModelScope.launch {
            val isFav = uiState.value.favoriteFoodIds.contains(foodId)
            repository.toggleFavorite(foodId, isFav)
        }
    }

    fun logActivity(activity: ActivityCatalogItem, minutes: Int) {
        if (minutes <= 0) return
        viewModelScope.launch {
            val weight = uiState.value.profile?.currentWeightKg ?: 70.0
            val burned = NutritionCalculator.calculateActivityCalories(activity.met, weight, minutes)
            val entry = ActivityLogEntity(
                dateKey = _selectedDateKey.value,
                activityId = activity.id,
                name = activity.name,
                minutes = minutes,
                steps = 0,
                met = activity.met,
                caloriesBurned = burned,
                isCustom = false
            )
            repository.addActivityLog(entry)
            emitToast("«${activity.name}» ثبت شد (${PersianTextUtils.formatInt(burned)} کالری سوزانده شد)")
        }
    }

    fun logSteps(steps: Int) {
        if (steps <= 0) return
        viewModelScope.launch {
            val weight = uiState.value.profile?.currentWeightKg ?: 70.0
            val burned = NutritionCalculator.calculateStepsCalories(steps, weight)
            val entry = ActivityLogEntity(
                dateKey = _selectedDateKey.value,
                activityId = "daily-steps",
                name = "قدم‌های روزانه (${PersianTextUtils.formatInt(steps)} قدم)",
                minutes = 0,
                steps = steps,
                met = 0.0,
                caloriesBurned = burned,
                isCustom = false
            )
            repository.addActivityLog(entry)
            emitToast("${PersianTextUtils.formatInt(steps)} قدم ثبت شد (${PersianTextUtils.formatInt(burned)} کالری)")
        }
    }

    fun logCustomActivity(name: String, caloriesBurned: Int, minutes: Int) {
        if (caloriesBurned <= 0) return
        viewModelScope.launch {
            val cleanName = name.trim().ifEmpty { "فعالیت سفارشی" }
            val entry = ActivityLogEntity(
                dateKey = _selectedDateKey.value,
                activityId = "custom-${UUID.randomUUID()}",
                name = cleanName,
                minutes = minutes.coerceAtLeast(0),
                steps = 0,
                met = 0.0,
                caloriesBurned = caloriesBurned,
                isCustom = true
            )
            repository.addActivityLog(entry)
            emitToast("«$cleanName» ثبت شد (${PersianTextUtils.formatInt(caloriesBurned)} کالری)")
        }
    }

    fun deleteActivityLog(id: Long) {
        viewModelScope.launch {
            repository.deleteActivityLog(id)
            emitToast("فعالیت حذف شد")
        }
    }

    fun adjustWater(delta: Int) {
        viewModelScope.launch {
            val dateKey = _selectedDateKey.value
            val current = uiState.value.allWaterLogs[dateKey] ?: 0
            val next = (current + delta).coerceIn(0, 30)
            repository.setWaterGlasses(dateKey, next)
        }
    }

    fun logWeight(dateKey: String, weightKg: Double, note: String = "") {
        if (weightKg < 25.0 || weightKg > 300.0) return
        viewModelScope.launch {
            repository.addWeightEntry(dateKey, weightKg, note.trim())
            emitToast("وزن ${PersianTextUtils.formatDecimal(weightKg)} کیلوگرم ثبت شد")
        }
    }

    fun deleteWeightEntry(id: Long) {
        viewModelScope.launch {
            repository.deleteWeightEntry(id)
            emitToast("رکورد وزن حذف شد")
        }
    }

    fun updateProfile(profile: UserProfileEntity) {
        viewModelScope.launch {
            val prevWeight = uiState.value.profile?.currentWeightKg
            repository.saveProfile(profile.copy(id = 1, onboardingCompleted = true))
            if (prevWeight != null && kotlin.math.abs(prevWeight - profile.currentWeightKg) >= 0.05) {
                repository.addWeightEntry(
                    dateKey = JalaliCalendar.getTodayDateKey(),
                    weightKg = profile.currentWeightKg,
                    note = "به‌روزرسانی از تنظیمات"
                )
            }
            emitToast("تنظیمات و مشخصات بدنی ذخیره شد")
        }
    }

    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            val result = repository.importBackupJson(json)
            if (result.isSuccess) {
                emitToast("اطلاعات پشتیبان با موفقیت بازیابی شد!")
            } else {
                emitToast("خطا در خواندن فایل پشتیبان. لطفاً فایل معتبر انتخاب کنید.")
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            prefs.edit()
                .putString(KEY_LANGUAGE, AppLanguage.FA.code)
                .putBoolean(KEY_TOUR_COMPLETED, false)
                .apply()
            _language.value = AppLanguage.FA
            _showGuidedTour.value = false
            autoStepManager.resetStoredCounters()
            _selectedDateKey.value = JalaliCalendar.getTodayDateKey()
            _activeTab.value = AppTab.DASHBOARD
            emitToast("تمامی داده‌ها پاک شدند")
        }
    }

    fun emitToast(message: String) {
        _toastMessages.tryEmit(message)
    }

    companion object {
        private const val PREFS_NAME = "kaloriyar_prefs"
        private const val KEY_LANGUAGE = "app_language"
        private const val KEY_TOUR_COMPLETED = "guided_tour_completed"
    }
}
