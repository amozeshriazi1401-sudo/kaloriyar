package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.ActivityCatalogItem
import com.example.data.ActivityLevel
import com.example.data.ActivityLogEntity
import com.example.data.BackupInspectionSummary
import com.example.data.BackupPreferences
import com.example.data.CustomFoodEntity
import com.example.data.CustomFoodInput
import com.example.data.FoodItem
import com.example.data.FoodLogEntity
import com.example.data.FoodUnit
import com.example.data.Gender
import com.example.data.KaloriYarDatabase
import com.example.data.KaloriYarRepository
import com.example.data.MealType
import com.example.data.MicronutrientTotals
import com.example.data.UserProfileEntity
import com.example.data.WaterLogEntity
import com.example.data.WeeklyPace
import com.example.data.WeightEntryEntity
import com.example.ui.theme.AppThemeMode
import com.example.utils.AppLanguage
import com.example.utils.AutoStepCounterManager
import com.example.utils.AutoStepState
import com.example.utils.BiweeklyWeighInSchedule
import com.example.utils.BiweeklyWeightReminderManager
import com.example.utils.BiweeklyWeightScheduler
import com.example.utils.JalaliCalendar
import com.example.utils.MicronutrientHelper
import com.example.utils.MovementAnalysis
import com.example.utils.MovementAnalyzer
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
    DASHBOARD("dashboard", "خانه"),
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
    val activityLogs: List<ActivityLogEntity>,
    val proteinGoalGrams: Int = 0,
    val carbsGoalGrams: Int = 0,
    val fatGoalGrams: Int = 0,
    val micronutrients: MicronutrientTotals = MicronutrientTotals()
)

data class KaloriYarUiState(
    val isLoading: Boolean = true,
    val profile: UserProfileEntity? = null,
    val targets: NutritionTargets = NutritionCalculator.calculateTargets(UserProfileEntity()),
    val selectedDateKey: String = JalaliCalendar.getTodayDateKey(),
    val builtInFoods: List<FoodItem> = emptyList(),
    val customFoods: List<FoodItem> = emptyList(),
    val allFoods: List<FoodItem> = emptyList(),
    val editedBuiltInFoodIds: Set<String> = emptySet(),
    val deletedBuiltInFoodIds: Set<String> = emptySet(),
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
        val macroGoals = NutritionCalculator.calculateMacroTargets(
            totalCalories = effectiveGoal,
            proteinPct = targets.proteinPct,
            carbsPct = targets.carbsPct,
            fatPct = targets.fatPct
        )
        // Compute micronutrients directly from logged records, with graceful fallback lookup for any not-yet-backfilled legacy logs
        val resolvedDayFoods = if (allFoods.isNotEmpty() && dayFoods.any { !it.isQuickAdd && MicronutrientHelper.hasNoMicronutrients(it) }) {
            val byId = allFoods.associateBy { it.id }
            val byNormName = allFoods.associateBy { PersianTextUtils.normalizePersian(it.name) }
            dayFoods.map { log ->
                if (!log.isQuickAdd && MicronutrientHelper.hasNoMicronutrients(log)) {
                    val match = byId[log.foodId] ?: byNormName[PersianTextUtils.normalizePersian(log.foodName)]
                    if (match != null && MicronutrientHelper.foodHasMicronutrients(match.per100g)) {
                        MicronutrientHelper.applyMicronutrientsFromFood(log, match)
                    } else log
                } else log
            }
        } else dayFoods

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
            foodLogs = resolvedDayFoods,
            activityLogs = dayActivities,
            proteinGoalGrams = macroGoals.proteinGrams,
            carbsGoalGrams = macroGoals.carbsGrams,
            fatGoalGrams = macroGoals.fatGrams,
            micronutrients = MicronutrientHelper.sumLogs(resolvedDayFoods)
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

    private val _themeMode = MutableStateFlow(
        AppThemeMode.fromKey(prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.key))
    )
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _lastBackupTimestamp = MutableStateFlow(
        prefs.getLong(KEY_LAST_BACKUP_AT, 0L).takeIf { it > 0L }
    )
    val lastBackupTimestamp: StateFlow<Long?> = _lastBackupTimestamp.asStateFlow()

    private val _showGuidedTour = MutableStateFlow(false)
    val showGuidedTour: StateFlow<Boolean> = _showGuidedTour.asStateFlow()

    private val autoStepManager = AutoStepCounterManager(
        context = application,
        onTodayStepsUpdated = { stepState ->
            syncAutoStepsToDatabase(stepState)
        }
    )
    val autoStepState: StateFlow<AutoStepState> = autoStepManager.state

    private val weightReminderManager = BiweeklyWeightReminderManager(application)
    private val _rawBiweeklySchedule: StateFlow<BiweeklyWeighInSchedule> = weightReminderManager.schedule

    private val _selectedDateKey = MutableStateFlow(JalaliCalendar.getTodayDateKey())
    private val _catalogState = MutableStateFlow(CatalogState())
    private val _deletedBuiltInFoodIds = MutableStateFlow(
        prefs.getStringSet(KEY_DELETED_BUILTIN_FOOD_IDS, emptySet())?.toSet() ?: emptySet()
    )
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
        logsFlow,
        _deletedBuiltInFoodIds
    ) { catalog, dateKey, meta, logs, deletedIds ->
        val mergedCatalog = KaloriYarRepository.mergeBuiltInAndCustomFoods(
            builtInFoods = catalog.builtInFoods,
            customEntities = meta.customFoods,
            deletedBuiltInFoodIds = deletedIds
        )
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
            builtInFoods = mergedCatalog.builtInFoods,
            customFoods = mergedCatalog.customFoods,
            allFoods = mergedCatalog.allFoods,
            editedBuiltInFoodIds = mergedCatalog.editedBuiltInFoodIds,
            deletedBuiltInFoodIds = deletedIds,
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

    val biweeklySchedule: StateFlow<BiweeklyWeighInSchedule> = combine(
        _rawBiweeklySchedule,
        repository.weightEntriesFlow
    ) { sched, weights ->
        val todayKey = JalaliCalendar.getTodayDateKey()
        val isDue = BiweeklyWeightScheduler.isMandatoryCheckInDue(
            enabled = sched.enabled,
            nextDueDateKey = sched.nextDueDateKey,
            weightEntries = weights,
            todayKey = todayKey
        )
        val daysUntil = BiweeklyWeightScheduler.daysUntilNextWeighIn(sched.nextDueDateKey, todayKey)
        sched.copy(
            hasNotificationPermission = weightReminderManager.isNotificationPermissionGranted(),
            isDueNow = isDue,
            daysUntilNext = daysUntil
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = _rawBiweeklySchedule.value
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
            // Backfill salt & 24 micronutrients onto previously logged meals (so old day reports show them too)
            repository.backfillMissingMicronutrientsForLogs(foods)
            val initialSteps = autoStepManager.state.value
            if (initialSteps.hasHardwareSensor && initialSteps.hasPermission && initialSteps.isEnabled && initialSteps.todaySteps > 0) {
                syncAutoStepsToDatabase(initialSteps)
            }
            weightReminderManager.initializeScheduleIfNeeded(uiState.value.weightEntries)
        }
    }

    override fun onCleared() {
        autoStepManager.stopListening()
        super.onCleared()
    }

    private fun syncAutoStepsToDatabase(
        stepState: AutoStepState,
        weightOverride: Double? = null,
        heightOverride: Double? = null
    ) {
        if (stepState.todaySteps <= 0) return
        viewModelScope.launch {
            val weight = weightOverride ?: uiState.value.profile?.currentWeightKg ?: 70.0
            val height = heightOverride ?: uiState.value.profile?.heightCm ?: 170.0
            val burned = MovementAnalyzer.calculateAutoStepsTotalCalories(
                walkingSteps = stepState.walkingSteps,
                walkingDurationSeconds = stepState.walkingDurationSeconds,
                runningSteps = stepState.runningSteps,
                runningDurationSeconds = stepState.runningDurationSeconds,
                weightKg = weight,
                heightCm = height
            )
            val activeMinutes = stepState.activeDurationMinutes
            val hasRunning = stepState.runningSteps > 0
            val label = if (hasRunning) {
                trLang(
                    _language.value,
                    "پیاده‌روی و دویدن خودکار (${PersianTextUtils.formatInt(stepState.todaySteps)} قدم)",
                    "Auto Walk & Run (${stepState.todaySteps} steps)"
                )
            } else {
                trLang(
                    _language.value,
                    "پیاده‌روی خودکار (${PersianTextUtils.formatInt(stepState.todaySteps)} قدم)",
                    "Auto Walking (${stepState.todaySteps} steps)"
                )
            }
            repository.upsertAutoStepsLog(
                dateKey = stepState.dateKey,
                steps = stepState.todaySteps,
                minutes = activeMinutes,
                met = if (stepState.runningSteps > stepState.walkingSteps) 8.5 else 3.8,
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
                syncAutoStepsToDatabase(cur)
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

    fun setThemeMode(mode: AppThemeMode) {
        _themeMode.value = mode
        prefs.edit().putString(KEY_THEME_MODE, mode.key).apply()
        val msg = when (mode) {
            AppThemeMode.LIGHT -> trLang(_language.value, "حالت روشن فعال شد", "Light mode enabled")
            AppThemeMode.DARK -> trLang(_language.value, "حالت تاریک فعال شد", "Dark mode enabled")
            AppThemeMode.SYSTEM -> trLang(_language.value, "تم روی حالت خودکار سیستم تنظیم شد", "Theme set to follow system")
        }
        emitToast(msg)
    }

    fun toggleQuickDarkMode(currentlyDark: Boolean) {
        setThemeMode(if (currentlyDark) AppThemeMode.LIGHT else AppThemeMode.DARK)
    }

    fun needsNotificationRuntimePermission(): Boolean =
        weightReminderManager.needsNotificationRuntimePermission()

    fun setBiweeklyWeighInWeekday(weekdayIndex: Int) {
        val weights = uiState.value.weightEntries
        weightReminderManager.setWeekday(weekdayIndex, weights)
        val updated = weightReminderManager.schedule.value
        val dayName = if (_language.value.isEnglish) updated.englishWeekdayName else updated.persianWeekdayName
        val nextDate = if (updated.nextDueDateKey.isNotBlank()) {
            JalaliCalendar.formatShortPersianDate(updated.nextDueDateKey)
        } else ""
        emitToast(
            trLang(
                _language.value,
                "روز وزن‌کشی دوهفتگی روی «$dayName» تنظیم شد (موعد بعدی: $nextDate)",
                "Biweekly weigh-in day set to $dayName"
            )
        )
    }

    fun setBiweeklyWeighInEnabled(enabled: Boolean) {
        weightReminderManager.setEnabled(enabled, uiState.value.weightEntries)
        emitToast(
            if (enabled) {
                trLang(_language.value, "یادآور و ثبت اجباری دوهفتگی وزن فعال شد", "Biweekly mandatory weigh-in enabled")
            } else {
                trLang(_language.value, "یادآور دوهفتگی وزن غیرفعال شد", "Biweekly weigh-in reminder paused")
            }
        )
    }

    fun onNotificationPermissionResult(granted: Boolean) {
        weightReminderManager.refreshState(uiState.value.weightEntries)
        if (granted) {
            weightReminderManager.rescheduleFromPrefs()
            emitToast(
                trLang(
                    _language.value,
                    "مجوز اعلان فعال شد! هر دو هفته یادآور ثبت وزن دریافت می‌کنید.",
                    "Notifications enabled! You'll receive biweekly weigh-in reminders."
                )
            )
        } else {
            emitToast(
                trLang(
                    _language.value,
                    "مجوز نوتیفیکیشن داده نشد؛ ثبت اجباری داخل برنامه همچنان فعال است.",
                    "Notification permission denied. In-app biweekly check-in remains active."
                )
            )
        }
    }

    fun sendTestWeightNotification() {
        val sent = weightReminderManager.showReminderNotificationNow(isTest = true)
        emitToast(
            if (sent) {
                trLang(_language.value, "اعلان تست یادآور وزن ارسال شد!", "Test weigh-in notification sent!")
            } else {
                trLang(_language.value, "لطفاً ابتدا مجوز اعلان‌ها را در تنظیمات گوشی فعال کنید.", "Please grant notification permission first.")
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
        activityLevel: ActivityLevel,
        weighInWeekday: Int = 0
    ) {
        viewModelScope.launch {
            val todayKey = JalaliCalendar.getTodayDateKey()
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
                dateKey = todayKey,
                weightKg = profile.currentWeightKg,
                note = "وزن شروع"
            )
            weightReminderManager.configureOnOnboarding(weighInWeekday, todayKey)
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
            val baseEntry = FoodLogEntity(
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
            val entry = MicronutrientHelper.applyMicronutrientsFromFood(baseEntry, food)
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
            val updated = MicronutrientHelper.scaleLogMicronutrients(
                log = log.copy(
                    mealType = newMealType.key,
                    quantity = newQuantity,
                    calories = (log.calories * ratio).roundToInt(),
                    protein = (log.protein * ratio * 10.0).roundToInt() / 10.0,
                    carbs = (log.carbs * ratio * 10.0).roundToInt() / 10.0,
                    fat = (log.fat * ratio * 10.0).roundToInt() / 10.0,
                    sugar = (log.sugar * ratio * 10.0).roundToInt() / 10.0,
                    salt = (log.salt * ratio * 100.0).roundToInt() / 100.0,
                    transFat = (log.transFat * ratio * 100.0).roundToInt() / 100.0
                ),
                ratio = ratio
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
        saveSmartCustomFoods(listOf(input), alsoLogMeal = null)
    }

    fun saveSmartCustomFoods(inputs: List<CustomFoodInput>, alsoLogMeal: MealType? = null) {
        if (inputs.isEmpty()) return
        viewModelScope.launch {
            val existingNormalized = uiState.value.allFoods
                .map { PersianTextUtils.normalizePersian(it.name) }
                .filter { it.isNotEmpty() }
                .toMutableSet()

            val entitiesToSave = mutableListOf<CustomFoodEntity>()
            var skippedDuplicates = 0

            inputs.forEach { input ->
                val cleanName = input.name.trim()
                if (cleanName.isBlank()) return@forEach
                val normName = PersianTextUtils.normalizePersian(cleanName)
                if (inputs.size > 1 && normName.isNotEmpty() && normName in existingNormalized) {
                    skippedDuplicates++
                    return@forEach
                }
                if (normName.isNotEmpty()) {
                    existingNormalized.add(normName)
                }
                val custom = input.toCustomFoodEntity(
                    id = "custom-${UUID.randomUUID()}",
                    name = cleanName
                )
                entitiesToSave.add(custom)
            }

            if (entitiesToSave.isEmpty()) {
                if (skippedDuplicates > 0) {
                    emitToast(
                        trLang(
                            _language.value,
                            "همه ${PersianTextUtils.formatInt(skippedDuplicates)} غذای فایل قبلاً در برنامه موجود بودند",
                            "All $skippedDuplicates foods in this file already exist in the app"
                        )
                    )
                }
                return@launch
            }

            if (entitiesToSave.size == 1) {
                repository.saveCustomFood(entitiesToSave.first())
            } else {
                repository.saveCustomFoods(entitiesToSave)
            }

            if (alsoLogMeal != null && entitiesToSave.size == 1) {
                val foodItem = repository.customFoodEntityToFoodItem(entitiesToSave.first())
                val defaultUnit = foodItem.units.firstOrNull { it.label == foodItem.defaultUnit } ?: foodItem.units.first()
                val defaultQty = if (defaultUnit.label == "گرم") 100.0 else 1.0
                val totalGrams = defaultUnit.grams * defaultQty
                val factor = totalGrams / 100.0
                val baseEntry = FoodLogEntity(
                    dateKey = _selectedDateKey.value,
                    mealType = alsoLogMeal.key,
                    foodId = foodItem.id,
                    foodName = foodItem.name,
                    unitLabel = defaultUnit.label,
                    quantity = defaultQty,
                    gramsPerUnit = defaultUnit.grams,
                    calories = (foodItem.per100g.calories * factor).roundToInt(),
                    protein = (foodItem.per100g.protein * factor * 10.0).roundToInt() / 10.0,
                    carbs = (foodItem.per100g.carbs * factor * 10.0).roundToInt() / 10.0,
                    fat = (foodItem.per100g.fat * factor * 10.0).roundToInt() / 10.0,
                    sugar = (foodItem.per100g.sugar * factor * 10.0).roundToInt() / 10.0,
                    salt = (foodItem.per100g.salt * factor * 100.0).roundToInt() / 100.0,
                    transFat = (foodItem.per100g.transFat * factor * 100.0).roundToInt() / 100.0,
                    isQuickAdd = false
                )
                val entry = MicronutrientHelper.applyMicronutrientsFromFood(baseEntry, foodItem)
                repository.addFoodLog(entry)
                emitToast(
                    trLang(
                        _language.value,
                        "«${foodItem.name}» ذخیره شد و در ${alsoLogMeal.label} ثبت گردید (${PersianTextUtils.formatInt(entry.calories)} کالری)",
                        "Saved '${foodItem.name}' and logged to ${alsoLogMeal.localizedLabel(_language.value)}"
                    )
                )
            } else if (entitiesToSave.size == 1 && skippedDuplicates == 0) {
                emitToast(
                    trLang(
                        _language.value,
                        "ماده غذایی «${entitiesToSave.first().name}» ذخیره شد و از این پس قابل ثبت است",
                        "Saved '${entitiesToSave.first().name}' to My Foods"
                    )
                )
            } else if (skippedDuplicates > 0) {
                emitToast(
                    trLang(
                        _language.value,
                        "${PersianTextUtils.formatInt(entitiesToSave.size)} غذای جدید اضافه شد (${PersianTextUtils.formatInt(skippedDuplicates)} مورد تکراری نادیده گرفته شد)",
                        "Added ${entitiesToSave.size} new foods ($skippedDuplicates duplicates skipped)"
                    )
                )
            } else {
                emitToast(
                    trLang(
                        _language.value,
                        "${PersianTextUtils.formatInt(entitiesToSave.size)} ماده غذایی با موفقیت به لیست غذاهای من اضافه شد!",
                        "${entitiesToSave.size} foods saved to My Foods!"
                    )
                )
            }
        }
    }

    fun deleteCustomFood(id: String) {
        viewModelScope.launch {
            repository.deleteCustomFood(id)
            emitToast("غذای سفارشی حذف شد")
        }
    }

    fun deleteBuiltInFood(foodId: String) {
        val next = _deletedBuiltInFoodIds.value + foodId
        _deletedBuiltInFoodIds.value = next
        prefs.edit().putStringSet(KEY_DELETED_BUILTIN_FOOD_IDS, next).apply()
        emitToast(
            trLang(
                _language.value,
                "غذای پیش‌فرض از لیست حذف شد (از منوی خروجی/مدیریت قابل بازگردانی است)",
                "Default food hidden (can be restored anytime)"
            )
        )
    }

    fun restoreAllDeletedBuiltInFoods() {
        if (_deletedBuiltInFoodIds.value.isEmpty()) return
        val count = _deletedBuiltInFoodIds.value.size
        _deletedBuiltInFoodIds.value = emptySet()
        prefs.edit().remove(KEY_DELETED_BUILTIN_FOOD_IDS).apply()
        emitToast(
            trLang(
                _language.value,
                "${PersianTextUtils.formatInt(count)} غذای پیش‌فرض حذف‌شده بازگردانی شد",
                "Restored $count deleted default foods"
            )
        )
    }

    fun updateFoodItem(foodId: String, input: CustomFoodInput) {
        val cleanName = input.name.trim()
        if (cleanName.isBlank()) return
        viewModelScope.launch {
            val previousFood = uiState.value.allFoods.firstOrNull { it.id == foodId }
            val rawBuiltIn = _catalogState.value.builtInFoods.firstOrNull { it.id == foodId }
            val entity = input.toCustomFoodEntity(id = foodId, name = cleanName)
            val updatedItem = repository.customFoodEntityToFoodItem(entity, baseBuiltIn = rawBuiltIn)
            val updatedLogsCount = repository.saveFoodOverrideAndUpdateLogs(
                entity = entity,
                updatedFood = updatedItem,
                previousDefaultUnitLabel = previousFood?.defaultUnit
            )
            emitToast(
                if (updatedLogsCount > 0) {
                    trLang(
                        _language.value,
                        "«$cleanName» ویرایش شد و ${PersianTextUtils.formatInt(updatedLogsCount)} وعده ثبت‌شده به‌روزرسانی گردید",
                        "Updated \"$cleanName\" and recalculated $updatedLogsCount logged entries"
                    )
                } else {
                    trLang(
                        _language.value,
                        "اطلاعات «$cleanName» با موفقیت ویرایش و ذخیره شد",
                        "Updated \"$cleanName\" successfully"
                    )
                }
            )
        }
    }

    fun resetBuiltInFoodToDefault(foodId: String) {
        viewModelScope.launch {
            val previousFood = uiState.value.allFoods.firstOrNull { it.id == foodId }
            val rawBuiltIn = _catalogState.value.builtInFoods.firstOrNull { it.id == foodId }
            val updatedLogsCount = repository.resetBuiltInFoodAndUpdateLogs(
                foodId = foodId,
                defaultBuiltInFood = rawBuiltIn,
                previousDefaultUnitLabel = previousFood?.defaultUnit
            )
            emitToast(
                if (updatedLogsCount > 0) {
                    trLang(
                        _language.value,
                        "غذا به پیش‌فرض برگشت و ${PersianTextUtils.formatInt(updatedLogsCount)} وعده ثبت‌شده اصلاح شد",
                        "Restored default food and updated $updatedLogsCount logged entries"
                    )
                } else {
                    trLang(
                        _language.value,
                        "اطلاعات غذا به حالت پیش‌فرض برنامه بازگردانده شد",
                        "Food restored to default app values"
                    )
                }
            )
        }
    }

    private fun CustomFoodInput.toCustomFoodEntity(id: String, name: String): CustomFoodEntity {
        val cleanUnit = customUnitLabel.trim()
        val hasCustomServing = cleanUnit.isNotEmpty() && cleanUnit != "گرم" && customUnitGrams > 0.0
        return CustomFoodEntity(
            id = id,
            name = name,
            category = category,
            caloriesPer100g = caloriesPer100g.coerceAtLeast(0.0),
            proteinPer100g = proteinPer100g.coerceAtLeast(0.0),
            carbsPer100g = carbsPer100g.coerceAtLeast(0.0),
            fatPer100g = fatPer100g.coerceAtLeast(0.0),
            sugarPer100g = sugarPer100g.coerceAtLeast(0.0),
            saltPer100g = saltPer100g.coerceAtLeast(0.0),
            transFatPer100g = transFatPer100g.coerceAtLeast(0.0),
            defaultUnit = if (hasCustomServing) cleanUnit else "گرم",
            defaultUnitGrams = if (hasCustomServing) customUnitGrams else 1.0,
            calciumMgPer100g = calciumMgPer100g.coerceAtLeast(0.0),
            ironMgPer100g = ironMgPer100g.coerceAtLeast(0.0),
            magnesiumMgPer100g = magnesiumMgPer100g.coerceAtLeast(0.0),
            phosphorusMgPer100g = phosphorusMgPer100g.coerceAtLeast(0.0),
            potassiumMgPer100g = potassiumMgPer100g.coerceAtLeast(0.0),
            sodiumMgPer100g = sodiumMgPer100g.coerceAtLeast(0.0),
            zincMgPer100g = zincMgPer100g.coerceAtLeast(0.0),
            copperMgPer100g = copperMgPer100g.coerceAtLeast(0.0),
            manganeseMgPer100g = manganeseMgPer100g.coerceAtLeast(0.0),
            seleniumMcgPer100g = seleniumMcgPer100g.coerceAtLeast(0.0),
            iodineMcgPer100g = iodineMcgPer100g.coerceAtLeast(0.0),
            vitaminAMcgPer100g = vitaminAMcgPer100g.coerceAtLeast(0.0),
            vitaminCMgPer100g = vitaminCMgPer100g.coerceAtLeast(0.0),
            vitaminDMcgPer100g = vitaminDMcgPer100g.coerceAtLeast(0.0),
            vitaminEMgPer100g = vitaminEMgPer100g.coerceAtLeast(0.0),
            vitaminKMcgPer100g = vitaminKMcgPer100g.coerceAtLeast(0.0),
            vitaminB1MgPer100g = vitaminB1MgPer100g.coerceAtLeast(0.0),
            vitaminB2MgPer100g = vitaminB2MgPer100g.coerceAtLeast(0.0),
            vitaminB3MgPer100g = vitaminB3MgPer100g.coerceAtLeast(0.0),
            vitaminB5MgPer100g = vitaminB5MgPer100g.coerceAtLeast(0.0),
            vitaminB6MgPer100g = vitaminB6MgPer100g.coerceAtLeast(0.0),
            vitaminB7McgPer100g = vitaminB7McgPer100g.coerceAtLeast(0.0),
            vitaminB9McgPer100g = vitaminB9McgPer100g.coerceAtLeast(0.0),
            vitaminB12McgPer100g = vitaminB12McgPer100g.coerceAtLeast(0.0)
        )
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
            val height = uiState.value.profile?.heightCm ?: 170.0
            val burned = NutritionCalculator.calculateActivityCalories(activity.met, weight, minutes, height)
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
        val weight = uiState.value.profile?.currentWeightKg ?: 70.0
        val height = uiState.value.profile?.heightCm ?: 170.0
        val analysis = MovementAnalyzer.analyzeFromSteps(steps, 0, weight, height)
        logManualMovement(analysis, enteredByDistance = false)
    }

    fun logManualMovement(analysis: MovementAnalysis, enteredByDistance: Boolean) {
        if (analysis.caloriesBurned <= 0) return
        viewModelScope.launch {
            val lang = _language.value
            val typeLabel = analysis.type.label(lang)
            val detailStr = if (enteredByDistance) {
                trLang(
                    lang,
                    "${PersianTextUtils.formatDecimal(analysis.distanceKm, 1)} ک‌م • ${PersianTextUtils.formatInt(analysis.durationMinutes)} دقیقه",
                    "${String.format(java.util.Locale.US, "%.1f", analysis.distanceKm)} km • ${analysis.durationMinutes} min"
                )
            } else {
                trLang(
                    lang,
                    "${PersianTextUtils.formatInt(analysis.steps)} قدم • ${PersianTextUtils.formatInt(analysis.durationMinutes)} دقیقه",
                    "${analysis.steps} steps • ${analysis.durationMinutes} min"
                )
            }
            val actId = if (analysis.type.isRunning) "manual-run-${UUID.randomUUID()}" else "manual-walk-${UUID.randomUUID()}"
            val entry = ActivityLogEntity(
                dateKey = _selectedDateKey.value,
                activityId = actId,
                name = "$typeLabel ($detailStr)",
                minutes = analysis.durationMinutes,
                steps = analysis.steps,
                met = (analysis.estimatedMet * 10.0).roundToInt() / 10.0,
                caloriesBurned = analysis.caloriesBurned,
                isCustom = false
            )
            repository.addActivityLog(entry)
            emitToast(
                trLang(
                    lang,
                    "$typeLabel ثبت شد (${PersianTextUtils.formatInt(analysis.caloriesBurned)} کالری سوزانده شد)",
                    "$typeLabel logged (${analysis.caloriesBurned} kcal burned)"
                )
            )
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
            val syntheticEntry = WeightEntryEntity(dateKey = dateKey, weightKg = weightKg, note = note.trim())
            weightReminderManager.onWeightLogged(dateKey, uiState.value.weightEntries + syntheticEntry)
            val currentAutoSteps = autoStepManager.state.value
            if (currentAutoSteps.todaySteps > 0) {
                syncAutoStepsToDatabase(
                    stepState = currentAutoSteps,
                    weightOverride = weightKg
                )
            }
            emitToast(
                trLang(
                    _language.value,
                    "وزن ${PersianTextUtils.formatDecimal(weightKg)} کیلوگرم ثبت شد و نمودار پیشرفت به‌روز شد!",
                    "Weight ${String.format(java.util.Locale.US, "%.1f", weightKg)} kg saved!"
                )
            )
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
                val todayKey = JalaliCalendar.getTodayDateKey()
                repository.addWeightEntry(
                    dateKey = todayKey,
                    weightKg = profile.currentWeightKg,
                    note = "به‌روزرسانی از تنظیمات"
                )
                weightReminderManager.onWeightLogged(
                    todayKey,
                    uiState.value.weightEntries + WeightEntryEntity(dateKey = todayKey, weightKg = profile.currentWeightKg)
                )
            }
            val currentAutoSteps = autoStepManager.state.value
            if (currentAutoSteps.todaySteps > 0) {
                syncAutoStepsToDatabase(
                    stepState = currentAutoSteps,
                    weightOverride = profile.currentWeightKg,
                    heightOverride = profile.heightCm
                )
            }
            emitToast("تنظیمات و مشخصات بدنی ذخیره شد")
        }
    }

    fun buildDatedBackupFilename(): String {
        val j = JalaliCalendar.dateKeyToJalali(JalaliCalendar.getTodayDateKey())
        val m = j.month.toString().padStart(2, '0')
        val d = j.day.toString().padStart(2, '0')
        return "kaloriyar-backup-${j.year}-$m-$d.json"
    }

    suspend fun exportBackupJson(): String {
        val sched = biweeklySchedule.value
        val backupPrefs = BackupPreferences(
            language = _language.value.code,
            themeMode = _themeMode.value.key,
            biweeklyWeighInEnabled = sched.enabled,
            biweeklyWeighInWeekday = sched.weekdayIndex,
            biweeklyWeighInNextDueDate = sched.nextDueDateKey,
            guidedTourCompleted = prefs.getBoolean(KEY_TOUR_COMPLETED, true),
            deletedBuiltInFoodIds = _deletedBuiltInFoodIds.value.toList()
        )
        val json = repository.exportBackupJson(
            preferences = backupPrefs,
            appVersion = BuildConfig.VERSION_NAME
        )
        val now = System.currentTimeMillis()
        prefs.edit().putLong(KEY_LAST_BACKUP_AT, now).apply()
        _lastBackupTimestamp.value = now
        return json
    }

    suspend fun inspectBackupJson(json: String): Result<BackupInspectionSummary> =
        repository.inspectBackupJson(json)

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            val result = repository.importBackupJson(json)
            result.onSuccess { payload ->
                // Restore saved app preferences when present (v2+), and skip tour after restoring
                val restoredPrefs = payload.preferences
                if (restoredPrefs != null) {
                    val lang = AppLanguage.fromCode(restoredPrefs.language)
                    val mode = AppThemeMode.fromKey(restoredPrefs.themeMode)
                    val restoredDeleted = restoredPrefs.deletedBuiltInFoodIds.toSet()
                    prefs.edit()
                        .putString(KEY_LANGUAGE, lang.code)
                        .putString(KEY_THEME_MODE, mode.key)
                        .putBoolean(KEY_TOUR_COMPLETED, true)
                        .putStringSet(KEY_DELETED_BUILTIN_FOOD_IDS, restoredDeleted)
                        .apply()
                    _language.value = lang
                    _themeMode.value = mode
                    _deletedBuiltInFoodIds.value = restoredDeleted
                    weightReminderManager.restoreFromBackup(
                        enabled = restoredPrefs.biweeklyWeighInEnabled,
                        weekdayIndex = restoredPrefs.biweeklyWeighInWeekday,
                        nextDueDateKey = restoredPrefs.biweeklyWeighInNextDueDate,
                        weightEntries = payload.weightEntries
                    )
                } else {
                    prefs.edit().putBoolean(KEY_TOUR_COMPLETED, true).apply()
                    weightReminderManager.refreshState(payload.weightEntries)
                }
                // Backfill salt & 24 micronutrients onto restored legacy logs automatically
                val builtInFoods = _catalogState.value.builtInFoods
                if (builtInFoods.isNotEmpty()) {
                    repository.backfillMissingMicronutrientsForLogs(builtInFoods)
                }
                _showGuidedTour.value = false
                _selectedDateKey.value = JalaliCalendar.getTodayDateKey()
                _activeTab.value = AppTab.DASHBOARD
                emitToast(
                    trLang(
                        _language.value,
                        "بازیابی با موفقیت انجام شد! (${PersianTextUtils.formatInt(payload.foodLogs.size)} وعده، ${PersianTextUtils.formatInt(payload.customFoods.size)} غذای سفارشی، ${PersianTextUtils.formatInt(payload.weightEntries.size)} رکورد وزن)",
                        "Backup restored! (${payload.foodLogs.size} meals, ${payload.customFoods.size} custom foods, ${payload.weightEntries.size} weights)"
                    )
                )
            }.onFailure {
                emitToast(
                    trLang(
                        _language.value,
                        "خطا در خواندن فایل پشتیبان. لطفاً فایل JSON معتبر کالری‌یار انتخاب کنید.",
                        "Failed to read backup file. Please choose a valid KaloriYar JSON backup."
                    )
                )
            }
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            prefs.edit()
                .putString(KEY_LANGUAGE, AppLanguage.FA.code)
                .putString(KEY_THEME_MODE, AppThemeMode.SYSTEM.key)
                .putBoolean(KEY_TOUR_COMPLETED, false)
                .remove(KEY_LAST_BACKUP_AT)
                .remove(KEY_DELETED_BUILTIN_FOOD_IDS)
                .apply()
            _language.value = AppLanguage.FA
            _themeMode.value = AppThemeMode.SYSTEM
            _lastBackupTimestamp.value = null
            _deletedBuiltInFoodIds.value = emptySet()
            _showGuidedTour.value = false
            autoStepManager.resetStoredCounters()
            weightReminderManager.clearAll()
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
        private const val KEY_THEME_MODE = "app_theme_mode"
        private const val KEY_TOUR_COMPLETED = "guided_tour_completed"
        private const val KEY_LAST_BACKUP_AT = "last_backup_timestamp"
        private const val KEY_DELETED_BUILTIN_FOOD_IDS = "deleted_builtin_food_ids"
    }
}
