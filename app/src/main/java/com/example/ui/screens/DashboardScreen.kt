package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.LunchDining
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLogEntity
import com.example.data.FoodItem
import com.example.data.FoodLogEntity
import com.example.data.FoodUnit
import com.example.data.MealType
import com.example.ui.components.CalorieRingCard
import com.example.ui.components.DailyBurnedBreakdownDialog
import com.example.ui.components.DashboardWeightQuickCard
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.MealSuggestionCard
import com.example.ui.components.PersianNumericField
import com.example.ui.components.SamsungHealthWeightDialog
import com.example.ui.components.SectionTitle
import com.example.ui.components.SoftCard
import com.example.ui.components.WeeklyReportCard
import com.example.ui.theme.CarbsColor
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExerciseColor
import com.example.ui.theme.ExerciseContainer
import com.example.ui.theme.FatColor
import com.example.ui.theme.InkMuted
import com.example.ui.theme.OnBrandWhite
import com.example.ui.theme.ProteinColor
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarningCrimson
import com.example.ui.theme.WaterColor
import com.example.ui.theme.WaterContainer
import com.example.utils.AutoStepState
import com.example.utils.BiweeklyWeighInSchedule
import com.example.utils.JalaliCalendar
import com.example.utils.LocalAppLanguage
import com.example.utils.MovementAnalyzer
import com.example.utils.NutritionCalculator
import com.example.utils.PersianTextUtils
import com.example.utils.WeeklyReportAnalyzer
import com.example.utils.fmtDec
import com.example.utils.fmtInt
import com.example.utils.formatLocalizedFullDate
import com.example.utils.formatLocalizedShortDate
import com.example.utils.localizedLabel
import com.example.utils.tr
import com.example.viewmodel.KaloriYarUiState

@Composable
fun DashboardScreen(
    uiState: KaloriYarUiState,
    autoStepState: AutoStepState = AutoStepState(),
    biweeklySchedule: BiweeklyWeighInSchedule = BiweeklyWeighInSchedule(),
    isDarkTheme: Boolean = false,
    onToggleDarkMode: () -> Unit = {},
    onShiftDate: (Int) -> Unit,
    onSelectDate: (String) -> Unit,
    onJumpToday: () -> Unit,
    onAdjustWater: (Int) -> Unit,
    onOpenFoodLogger: (MealType) -> Unit,
    onOpenActivityLogger: () -> Unit,
    onOpenWeightChart: () -> Unit = {},
    onLogWeight: (String, Double, String) -> Unit = { _, _, _ -> },
    onQuickLogFood: (FoodItem, MealType, FoodUnit, Double) -> Unit,
    onEditFoodLog: (FoodLogEntity, Double, MealType) -> Unit,
    onDeleteFoodLog: (Long) -> Unit,
    onDeleteActivityLog: (Long) -> Unit
) {
    val summary = uiState.selectedDaySummary
    val todayKey = remember { JalaliCalendar.getTodayDateKey() }
    val yesterdayKey = remember { JalaliCalendar.addDays(todayKey, -1) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showWeightDialog by remember { mutableStateOf(false) }
    var showBurnBreakdownDialog by remember { mutableStateOf(false) }
    var editingLog by remember { mutableStateOf<FoodLogEntity?>(null) }

    val mealBudgets = remember(summary.effectiveGoalCalories) {
        NutritionCalculator.calculateMealBudgets(summary.effectiveGoalCalories)
    }
    val consumedByMeal = remember(summary.foodLogs) {
        MealType.entries.associateWith { meal ->
            summary.foodLogs.filter { it.mealType == meal.key }.sumOf { it.calories }
        }
    }

    val greetingName = uiState.profile?.name?.takeIf { it.isNotBlank() }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Greeting & Jalali Date Navigation Bar
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (greetingName != null) {
                                    tr("سلام، $greetingName عزیز", "Hi, $greetingName")
                                } else {
                                    tr("کالری‌یار", "KaloriYar")
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldPrimary
                            )
                            Text(
                                text = formatLocalizedFullDate(uiState.selectedDateKey),
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                color = PureWhiteSurface,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, WarmBorder),
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable(onClick = onToggleDarkMode)
                                    .testTag("dashboard_theme_toggle_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                        contentDescription = if (isDarkTheme) {
                                            tr("تغییر به حالت روشن", "Switch to Light Mode")
                                        } else {
                                            tr("تغییر به حالت تاریک", "Switch to Dark Mode")
                                        },
                                        tint = if (isDarkTheme) SaffronAccent else EmeraldPrimary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Surface(
                                color = EmeraldContainer,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { showDatePicker = true }
                                    .testTag("dashboard_calendar_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CalendarMonth,
                                        contentDescription = tr("انتخاب تاریخ شمسی", "Pick date"),
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tr("تقویم", "Calendar"),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = EmeraldPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Quick Date Bar (Yesterday / Today / Stepper)
                    SoftCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onShiftDate(-1) },
                                modifier = Modifier.testTag("dashboard_prev_day")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                    contentDescription = tr("روز قبل", "Previous day")
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                QuickDateChip(
                                    label = tr("دیروز", "Yesterday"),
                                    selected = uiState.selectedDateKey == yesterdayKey,
                                    onClick = { onSelectDate(yesterdayKey) }
                                )
                                QuickDateChip(
                                    label = tr("امروز", "Today"),
                                    selected = uiState.selectedDateKey == todayKey,
                                    onClick = onJumpToday
                                )
                                if (uiState.selectedDateKey != todayKey && uiState.selectedDateKey != yesterdayKey) {
                                    QuickDateChip(
                                        label = formatLocalizedShortDate(uiState.selectedDateKey),
                                        selected = true,
                                        onClick = { showDatePicker = true }
                                    )
                                }
                            }

                            IconButton(
                                onClick = { onShiftDate(1) },
                                modifier = Modifier.testTag("dashboard_next_day")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = tr("روز بعد", "Next day")
                                )
                            }
                        }
                    }
                }
            }

            // Hero Calorie Ring Card with live-filling Protein, Carbs & Fat bars right below the circle
            item {
                CalorieRingCard(
                    summary = summary,
                    addExerciseToGoal = uiState.profile?.addExerciseToGoal ?: true,
                    proteinGoalGrams = uiState.targets.proteinGrams,
                    carbsGoalGrams = uiState.targets.carbsGrams,
                    fatGoalGrams = uiState.targets.fatGrams,
                    onBurnedCaloriesClick = { showBurnBreakdownDialog = true }
                )
            }

            // Live Auto Step Counter Quick Strip (when viewing Today & phone has step sensor)
            if (uiState.selectedDateKey == todayKey && autoStepState.hasHardwareSensor) {
                item {
                    val lang = LocalAppLanguage.current
                    val weightKg = uiState.profile?.currentWeightKg ?: 70.0
                    val heightCm = uiState.profile?.heightCm ?: 170.0
                    val burned = MovementAnalyzer.calculateAutoStepsTotalCalories(
                        walkingSteps = autoStepState.walkingSteps,
                        walkingDurationSeconds = autoStepState.walkingDurationSeconds,
                        runningSteps = autoStepState.runningSteps,
                        runningDurationSeconds = autoStepState.runningDurationSeconds,
                        weightKg = weightKg,
                        heightCm = heightCm
                    )
                    val durationText = MovementAnalyzer.formatDurationReadable(
                        autoStepState.activeDurationSeconds,
                        lang
                    )
                    SoftCard(
                        borderColor = EmeraldPrimary.copy(alpha = 0.25f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .clickable(onClick = onOpenActivityLogger)
                            .testTag("dashboard_auto_steps_card")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(EmeraldContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (autoStepState.currentMovementType.isRunning) {
                                            Icons.Rounded.DirectionsRun
                                        } else {
                                            Icons.Rounded.DirectionsWalk
                                        },
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = tr("قدم‌شمار خودکار امروز", "Today's Auto Steps"),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = if (!autoStepState.hasPermission) {
                                            tr("برای فعال‌سازی مجوز ضربه بزنید", "Tap to grant permission & activate")
                                        } else if (autoStepState.isEnabled) {
                                            tr(
                                                "${fmtInt(autoStepState.todaySteps)} قدم • $durationText • ${fmtInt(burned)} کالری",
                                                "${fmtInt(autoStepState.todaySteps)} steps • $durationText • ${fmtInt(burned)} kcal"
                                            )
                                        } else {
                                            tr("موقتاً غیرفعال • برای روشن کردن لمس کنید", "Paused • Tap to resume")
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (autoStepState.hasPermission && autoStepState.isEnabled) EmeraldPrimary else InkMuted
                                    )
                                }
                            }
                            Surface(
                                color = if (autoStepState.hasPermission && autoStepState.isEnabled) EmeraldContainer else SaffronContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = if (!autoStepState.hasPermission) tr("فعال‌سازی", "Enable")
                                    else if (autoStepState.isEnabled) fmtInt(autoStepState.todaySteps)
                                    else tr("خاموش", "Off"),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (autoStepState.hasPermission && autoStepState.isEnabled) EmeraldPrimary else SaffronAccent,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Quick Prominent Action Buttons (+ Add Meal & + Log Exercise)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { onOpenFoodLogger(MealType.LUNCH) },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(52.dp)
                            .testTag("dashboard_add_meal_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("افزودن وعده", "Add Meal"), fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onOpenActivityLogger,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, SaffronAccent),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SaffronAccent),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("dashboard_add_activity_button")
                    ) {
                        Icon(Icons.Rounded.DirectionsRun, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("ثبت ورزش", "Log Workout"), fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Samsung Health-Style Quick Weight & Next Biweekly Weigh-In Card
            item {
                val sortedWeights = remember(uiState.weightEntries) {
                    uiState.weightEntries.sortedBy { it.dateKey }
                }
                val latestW = sortedWeights.lastOrNull()?.weightKg ?: uiState.profile?.currentWeightKg ?: 70.0
                val prevW = if (sortedWeights.size >= 2) sortedWeights[sortedWeights.size - 2].weightKg else null
                val targetW = uiState.profile?.targetWeightKg ?: latestW
                DashboardWeightQuickCard(
                    latestWeightKg = latestW,
                    previousWeightKg = prevW,
                    targetWeightKg = targetW,
                    schedule = biweeklySchedule,
                    onLogWeightClick = { showWeightDialog = true },
                    onOpenChartClick = onOpenWeightChart
                )
            }

            // Smart Meal Suggestions based on Remaining Daily Calories & Per-Meal Calorie Budget
            item {
                val remainingProtein = (uiState.targets.proteinGrams - summary.proteinGrams).coerceAtLeast(0.0)
                MealSuggestionCard(
                    foods = uiState.allFoods,
                    remainingCalories = summary.remainingCalories,
                    remainingProteinGrams = remainingProtein,
                    mealBudgets = mealBudgets,
                    consumedByMeal = consumedByMeal,
                    onQuickLogSuggestion = onQuickLogFood
                )
            }

            // Weekly 7-Day Adherence & Motivational Report Card
            item {
                val weeklyReport = remember(uiState.allFoodLogs, uiState.allActivityLogs, uiState.targets, todayKey) {
                    val last7Summaries = JalaliCalendar.getLastNDaysKeys(7, todayKey).map { uiState.summaryForDate(it) }
                    WeeklyReportAnalyzer.analyze(last7Summaries, uiState.targets.effectiveBaseCalories)
                }
                WeeklyReportCard(report = weeklyReport)
            }

            // Daily Water Tracker Card
            item {
                WaterTrackerCard(
                    glasses = summary.waterGlasses,
                    goalGlasses = uiState.targets.waterGoalGlasses,
                    goalMl = uiState.targets.waterGoalMl,
                    onAdjust = onAdjustWater
                )
            }

            // Today's Meals Section Header
            item {
                SectionTitle(
                    title = tr("وعده‌های غذایی ثبت‌شده", "Logged Meals"),
                    subtitle = tr(
                        "${fmtInt(summary.foodLogs.size)} مورد در این روز",
                        "${fmtInt(summary.foodLogs.size)} items logged"
                    )
                )
            }

            // Grouped Meal Cards with Recommended Calorie Budget & Fill Bars
            MealType.entries.forEach { meal ->
                val itemsForMeal = summary.foodLogs.filter { it.mealType == meal.key }
                val recommendedForMeal = mealBudgets[meal] ?: 400
                item(key = "meal_${meal.key}") {
                    MealGroupCard(
                        mealType = meal,
                        recommendedCalories = recommendedForMeal,
                        logs = itemsForMeal,
                        onAddClick = { onOpenFoodLogger(meal) },
                        onEditClick = { editingLog = it },
                        onDeleteClick = onDeleteFoodLog
                    )
                }
            }

            // Logged Activities Card
            item {
                SoftCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionTitle(
                            title = tr("فعالیت‌های ورزشی و قدم‌ها", "Workouts & Steps"),
                            subtitle = tr(
                                "مجموع سوزانده‌شده: ${fmtInt(summary.burnedCalories)} کالری",
                                "Total burned: ${fmtInt(summary.burnedCalories)} kcal"
                            ),
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    TextButton(
                                        onClick = { showBurnBreakdownDialog = true },
                                        modifier = Modifier.testTag("dashboard_activity_breakdown_button")
                                    ) {
                                        Text(
                                            tr("جزئیات", "Details"),
                                            fontWeight = FontWeight.Bold,
                                            color = ExerciseColor
                                        )
                                    }
                                    TextButton(onClick = onOpenActivityLogger) {
                                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(tr("ثبت", "Log"), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        )

                        if (summary.activityLogs.isEmpty()) {
                            Text(
                                text = tr("هنوز فعالیتی برای این روز ثبت نشده است.", "No activities logged for this day yet."),
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted
                            )
                        } else {
                            summary.activityLogs.forEachIndexed { idx, act ->
                                if (idx > 0) HorizontalDivider(color = WarmBorder.copy(alpha = 0.6f))
                                ActivityRowItem(
                                    log = act,
                                    onDelete = { onDeleteActivityLog(act.id) }
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialDateKey = uiState.selectedDateKey,
            onDismiss = { showDatePicker = false },
            onDateSelected = { picked ->
                onSelectDate(picked)
                showDatePicker = false
            }
        )
    }

    if (showWeightDialog) {
        val sortedWeights = uiState.weightEntries.sortedBy { it.dateKey }
        val latestW = sortedWeights.lastOrNull()?.weightKg ?: uiState.profile?.currentWeightKg ?: 70.0
        SamsungHealthWeightDialog(
            initialWeightKg = latestW,
            previousWeightKg = sortedWeights.lastOrNull()?.weightKg,
            targetWeightKg = uiState.profile?.targetWeightKg ?: latestW,
            heightCm = uiState.profile?.heightCm ?: 168.0,
            initialDateKey = todayKey,
            isMandatory = false,
            scheduledWeekdayLabel = biweeklySchedule.persianWeekdayName,
            onDismiss = { showWeightDialog = false },
            onSave = { dateKey, weight, note ->
                onLogWeight(dateKey, weight, note)
                showWeightDialog = false
            }
        )
    }

    if (showBurnBreakdownDialog) {
        DailyBurnedBreakdownDialog(
            dateKey = uiState.selectedDateKey,
            activityLogs = summary.activityLogs,
            autoStepState = autoStepState,
            weightKg = uiState.profile?.currentWeightKg ?: 70.0,
            heightCm = uiState.profile?.heightCm ?: 170.0,
            onDeleteActivityLog = onDeleteActivityLog,
            onDismiss = { showBurnBreakdownDialog = false }
        )
    }

    editingLog?.let { log ->
        EditFoodLogDialog(
            log = log,
            onDismiss = { editingLog = null },
            onSave = { newQty, newMeal ->
                onEditFoodLog(log, newQty, newMeal)
                editingLog = null
            }
        )
    }
}

@Composable
private fun QuickDateChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) EmeraldPrimary else SoftCreamVariant,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}

@Composable
private fun WaterTrackerCard(
    glasses: Int,
    goalGlasses: Int,
    goalMl: Int,
    onAdjust: (Int) -> Unit
) {
    val ratio = (glasses.toFloat() / goalGlasses.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val consumedMl = glasses * 250

    SoftCard {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(WaterContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WaterDrop,
                            contentDescription = null,
                            tint = WaterColor
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = tr("ردیاب آب روزانه", "Daily Water Tracker"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = tr(
                                "${fmtInt(consumedMl)} از ${fmtInt(goalMl)} میلی‌لیتر",
                                "${fmtInt(consumedMl)} / ${fmtInt(goalMl)} ml"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = SoftCreamVariant,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable(enabled = glasses > 0) { onAdjust(-1) }
                            .testTag("water_minus_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Remove,
                                contentDescription = tr("کاهش یک لیوان آب", "Remove glass"),
                                tint = if (glasses > 0) MaterialTheme.colorScheme.onSurface else InkMuted
                            )
                        }
                    }

                    Text(
                        text = "${fmtInt(glasses)}/${fmtInt(goalGlasses)}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = WaterColor,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    Surface(
                        color = WaterColor,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .clickable { onAdjust(1) }
                            .testTag("water_plus_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "افزودن یک لیوان آب",
                                tint = OnBrandWhite
                            )
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = WaterColor,
                trackColor = WaterContainer,
                strokeCap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun MealGroupCard(
    mealType: MealType,
    recommendedCalories: Int,
    logs: List<FoodLogEntity>,
    onAddClick: () -> Unit,
    onEditClick: (FoodLogEntity) -> Unit,
    onDeleteClick: (Long) -> Unit
) {
    val totalCal = logs.sumOf { it.calories }
    val safeGoal = recommendedCalories.coerceAtLeast(1)
    val isOver = totalCal > safeGoal * 1.05
    val isNear = !isOver && totalCal >= safeGoal * 0.85
    val progressColor = when {
        isOver -> WarningCrimson
        isNear -> SaffronAccent
        else -> EmeraldPrimary
    }
    val animatedFill by animateFloatAsState(
        targetValue = (totalCal.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "meal_card_fill_${mealType.key}"
    )

    val mealIcon: ImageVector = when (mealType) {
        MealType.BREAKFAST -> Icons.Rounded.WbSunny
        MealType.LUNCH -> Icons.Rounded.LunchDining
        MealType.DINNER -> Icons.Rounded.NightsStay
        MealType.SNACK -> Icons.Rounded.LocalCafe
    }

    SoftCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(EmeraldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = mealIcon,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    val lang = LocalAppLanguage.current
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = mealType.localizedLabel(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = EmeraldContainer.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(7.dp)
                            ) {
                                Text(
                                    text = tr(
                                        "پیشنهادی: ${fmtInt(recommendedCalories)} کالری",
                                        "Target: ${fmtInt(recommendedCalories)} kcal"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = EmeraldPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        val remainingMeal = recommendedCalories - totalCal
                        val statusText = when {
                            totalCal == 0 -> tr(
                                "هنوز مصرف نشده • تا ${fmtInt(recommendedCalories)} کالری مناسب است",
                                "Not logged yet • Up to ${fmtInt(recommendedCalories)} kcal"
                            )
                            remainingMeal >= 0 -> tr(
                                "${fmtInt(totalCal)} از ${fmtInt(recommendedCalories)} کالری (${fmtInt(remainingMeal)} باقیمانده)",
                                "${fmtInt(totalCal)} / ${fmtInt(recommendedCalories)} kcal (${fmtInt(remainingMeal)} left)"
                            )
                            else -> tr(
                                "${fmtInt(totalCal)} از ${fmtInt(recommendedCalories)} کالری (${fmtInt(-remainingMeal)} بیشتر از سهم)",
                                "${fmtInt(totalCal)} / ${fmtInt(recommendedCalories)} kcal (${fmtInt(-remainingMeal)} over)"
                            )
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isOver) WarningCrimson else if (totalCal > 0) progressColor else InkMuted,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                IconButton(
                    onClick = onAddClick,
                    modifier = Modifier.testTag("meal_add_${mealType.key}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = tr("افزودن به ${mealType.label}", "Add to ${mealType.localizedLabel(LocalAppLanguage.current)}"),
                        tint = EmeraldPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { animatedFill },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = progressColor,
                trackColor = SoftCreamVariant,
                strokeCap = StrokeCap.Round
            )

            if (logs.isEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = tr("موردی ثبت نشده است", "No items logged"),
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            } else {
                Spacer(modifier = Modifier.height(8.dp))
                logs.forEachIndexed { idx, log ->
                    if (idx > 0) HorizontalDivider(color = WarmBorder.copy(alpha = 0.55f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = log.foodName,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (log.isQuickAdd) {
                                Text(
                                    text = tr("ثبت سریع", "Quick Add"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            } else {
                                Text(
                                    text = "${fmtDec(log.quantity, 1)} ${log.unitLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "${tr("پ", "P")}: ${fmtDec(log.protein, 1)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ProteinColor
                                    )
                                    Text(
                                        text = "${tr("ک", "C")}: ${fmtDec(log.carbs, 1)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CarbsColor
                                    )
                                    Text(
                                        text = "${tr("چ", "F")}: ${fmtDec(log.fat, 1)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = FatColor
                                    )
                                }
                            }
                            val extraParts = buildList {
                                if (log.sugar > 0.0) add("قند: ${PersianTextUtils.formatDecimal(log.sugar, 1)}گ")
                                if (log.salt > 0.0) add("نمک: ${PersianTextUtils.formatDecimal(log.salt, 2)}گ")
                                if (log.transFat > 0.0) add("ترانس: ${PersianTextUtils.formatDecimal(log.transFat, 2)}گ")
                            }
                            if (extraParts.isNotEmpty()) {
                                Text(
                                    text = extraParts.joinToString(" • "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SaffronAccent
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = SaffronContainer,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = PersianTextUtils.formatInt(log.calories),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = SaffronAccent,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                            if (!log.isQuickAdd) {
                                IconButton(onClick = { onEditClick(log) }) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = "ویرایش",
                                        tint = InkMuted,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            IconButton(onClick = { onDeleteClick(log.id) }) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "حذف",
                                    tint = WarningCrimson.copy(alpha = 0.85f),
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityRowItem(
    log: ActivityLogEntity,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = log.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            val detail = when {
                log.steps > 0 -> "${fmtInt(log.steps)} ${tr("قدم روزانه", "steps")}"
                log.minutes > 0 -> "${fmtInt(log.minutes)} ${tr("دقیقه", "min")}"
                else -> tr("فعالیت سفارشی", "Custom activity")
            }
            Text(text = detail, style = MaterialTheme.typography.labelSmall, color = InkMuted)
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Surface(
                color = ExerciseContainer,
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(
                    text = "+${fmtInt(log.caloriesBurned)} ${tr("کالری", "kcal")}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = ExerciseColor,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = tr("حذف فعالیت", "Delete activity"),
                    tint = WarningCrimson.copy(alpha = 0.85f),
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun EditFoodLogDialog(
    log: FoodLogEntity,
    onDismiss: () -> Unit,
    onSave: (Double, MealType) -> Unit
) {
    var qtyText by remember(log.id) { mutableStateOf(log.quantity.toString().removeSuffix(".0")) }
    var selectedMeal by remember(log.id) { mutableStateOf(MealType.fromKey(log.mealType)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhiteSurface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Restaurant, contentDescription = null, tint = EmeraldPrimary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("ویرایش «${log.foodName}»", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                PersianNumericField(
                    value = qtyText,
                    onValueChange = { qtyText = it },
                    label = "مقدار (${log.unitLabel})",
                    allowDecimal = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("وعده غذایی", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MealType.entries.forEach { meal ->
                        val active = selectedMeal == meal
                        Surface(
                            color = if (active) EmeraldPrimary else SoftCreamVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedMeal = meal }
                        ) {
                            Text(
                                text = meal.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 8.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = PersianTextUtils.parseDoubleOrNull(qtyText) ?: log.quantity
                    if (parsed > 0.0) onSave(parsed, selectedMeal)
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("ذخیره تغییرات")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = InkMuted)
            }
        }
    )
}
