package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ActivityCatalogItem
import com.example.ui.components.PersianNumericField
import com.example.ui.components.SectionTitle
import com.example.ui.components.SoftCard
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExerciseColor
import com.example.ui.theme.ExerciseContainer
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarningCrimson
import com.example.utils.AutoStepState
import com.example.utils.NutritionCalculator
import com.example.utils.PersianTextUtils
import com.example.utils.fmtDec
import com.example.utils.fmtInt
import com.example.utils.formatLocalizedFullDate
import com.example.utils.tr
import com.example.viewmodel.KaloriYarUiState

@Composable
fun ActivityScreen(
    uiState: KaloriYarUiState,
    autoStepState: AutoStepState = AutoStepState(),
    needsStepRuntimePermission: Boolean = false,
    onStepPermissionResult: (Boolean) -> Unit = {},
    onToggleAutoSteps: (Boolean) -> Unit = {},
    onLogActivity: (ActivityCatalogItem, Int) -> Unit,
    onLogSteps: (Int) -> Unit,
    onLogCustomActivity: (String, Int, Int) -> Unit,
    onDeleteActivityLog: (Long) -> Unit
) {
    val stepPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onStepPermissionResult(granted)
    }
    var mode by remember { mutableIntStateOf(0) } // 0 = Exercise catalog, 1 = Steps
    var searchQuery by remember { mutableStateOf("") }
    var selectedActivity by remember { mutableStateOf<ActivityCatalogItem?>(null) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var stepsText by remember { mutableStateOf("6000") }

    val weightKg = uiState.profile?.currentWeightKg ?: 70.0
    val summary = uiState.selectedDaySummary
    val addExerciseToGoal = uiState.profile?.addExerciseToGoal ?: true

    val filteredActivities = remember(uiState.builtInActivities, searchQuery) {
        val norm = PersianTextUtils.normalizePersian(searchQuery)
        if (norm.isEmpty()) uiState.builtInActivities
        else uiState.builtInActivities.filter {
            PersianTextUtils.normalizePersian(it.name).contains(norm) ||
                PersianTextUtils.normalizePersian(it.category).contains(norm)
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = tr("ورزش و فعالیت روزانه", "Exercise & Daily Activity"),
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
                    Surface(
                        color = SaffronContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { showCustomDialog = true }
                            .testTag("activity_custom_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, tint = SaffronAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = tr("سفارشی", "Custom"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = SaffronAccent
                            )
                        }
                    }
                }
            }

            // Summary Banner
            item {
                SoftCard(containerColor = ExerciseContainer.copy(alpha = 0.6f), borderColor = ExerciseColor.copy(alpha = 0.25f)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ExerciseColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = PureWhiteSurface
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = tr("کالری سوزانده‌شده امروز", "Calories Burned Today"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = InkMuted
                                )
                                Text(
                                    text = "${fmtInt(summary.burnedCalories)} ${tr("کیلوکالری", "kcal")}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ExerciseColor
                                )
                                Text(
                                    text = if (addExerciseToGoal) {
                                        tr("به‌صورت خودکار به سقف کالری امروز اضافه می‌شود", "Automatically added to today's calorie budget")
                                    } else {
                                        tr("افزودن خودکار به سقف کالری در تنظیمات غیرفعال است", "Auto-add to calorie budget is disabled in Settings")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                        }
                    }
                }
            }

            // Real Hardware Automatic Step Counter Card (like Samsung Health)
            item {
                AutoStepCounterCard(
                    autoStepState = autoStepState,
                    weightKg = weightKg,
                    onRequestPermission = {
                        if (needsStepRuntimePermission) {
                            stepPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                        } else {
                            onStepPermissionResult(true)
                        }
                    },
                    onToggleEnabled = onToggleAutoSteps
                )
            }

            // Mode Switcher (Exercises vs Manual Steps)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ModeTogglePill(
                        label = tr("فعالیت‌های ورزشی (MET)", "Workouts (MET)"),
                        icon = Icons.Rounded.DirectionsRun,
                        selected = mode == 0,
                        onClick = { mode = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("activity_tab_exercises")
                    )
                    ModeTogglePill(
                        label = tr("ثبت دستی قدم‌ها", "Manual Steps"),
                        icon = Icons.Rounded.DirectionsWalk,
                        selected = mode == 1,
                        onClick = { mode = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("activity_tab_steps")
                    )
                }
            }

            if (mode == 1) {
                // Daily Steps Tracker Card
                item {
                    val parsedSteps = (PersianTextUtils.parseIntOrNull(stepsText) ?: 0).coerceAtLeast(0)
                    val stepCals = NutritionCalculator.calculateStepsCalories(parsedSteps, weightKg)

                    SoftCard {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            SectionTitle(
                                title = tr("ثبت دستی قدم‌های روزانه", "Manual Daily Steps"),
                                subtitle = tr(
                                    "فرمول علمی: تعداد قدم × ۰.۰۴ × (وزن فعلی ÷ ۷۰)",
                                    "Formula: steps × 0.04 × (weight ÷ 70)"
                                )
                            )

                            PersianNumericField(
                                value = stepsText,
                                onValueChange = { stepsText = it },
                                label = tr("تعداد قدم امروز", "Steps today"),
                                suffix = tr("قدم", "steps"),
                                allowDecimal = false,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("activity_steps_input")
                            )

                            // Quick step presets
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(3000, 5000, 8000, 10000).forEach { preset ->
                                    Surface(
                                        color = SoftCreamVariant,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { stepsText = preset.toString() }
                                    ) {
                                        Text(
                                            text = fmtInt(preset),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            modifier = Modifier.padding(vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                color = EmeraldContainer.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tr(
                                            "کالری تخمینی (وزن ${fmtDec(weightKg, 1)} ک‌گ)",
                                            "Estimated burn (${fmtDec(weightKg, 1)} kg)"
                                        ),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Text(
                                        text = "${fmtInt(stepCals)} ${tr("کالری", "kcal")}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = EmeraldPrimary
                                    )
                                }
                            }

                            Button(
                                onClick = { if (parsedSteps > 0) onLogSteps(parsedSteps) },
                                enabled = parsedSteps > 0,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("activity_log_steps_button")
                            ) {
                                Text(tr("ثبت قدم‌های امروز", "Log Steps"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            } else {
                // Search Bar for Exercise Catalog
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = {
                            Text(
                                tr(
                                    "جستجوی ورزش (پیاده‌روی، شنا، بدنسازی، کوهنوردی...)",
                                    "Search workouts (walking, swimming, gym...)"
                                )
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = EmeraldPrimary) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = tr("پاک کردن", "Clear"))
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = WarmBorder,
                            focusedContainerColor = PureWhiteSurface,
                            unfocusedContainerColor = PureWhiteSurface
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("activity_search_input")
                    )
                }

                items(filteredActivities, key = { it.id }) { act ->
                    val kcalPer30Min = NutritionCalculator.calculateActivityCalories(act.met, weightKg, 30)
                    SoftCard(
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { selectedActivity = act }
                            .testTag("activity_item_${act.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = act.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${act.category} • MET: ${fmtDec(act.met, 1)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                            Surface(
                                color = ExerciseContainer,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "${fmtInt(kcalPer30Min)} / ${tr("نیم‌ساعت", "30m")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ExerciseColor,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Today's Logged Activities
            if (summary.activityLogs.isNotEmpty()) {
                item {
                    SoftCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SectionTitle(title = tr("فعالیت‌های ثبت‌شده در این روز", "Logged Activities"))
                            summary.activityLogs.forEachIndexed { idx, log ->
                                if (idx > 0) HorizontalDivider(color = WarmBorder.copy(alpha = 0.6f))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(log.name, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                        val sub = when {
                                            log.steps > 0 -> "${fmtInt(log.steps)} ${tr("قدم", "steps")}"
                                            log.minutes > 0 -> "${fmtInt(log.minutes)} ${tr("دقیقه", "min")}"
                                            else -> tr("سفارشی", "Custom")
                                        }
                                        Text(sub, style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "+${fmtInt(log.caloriesBurned)} ${tr("کالری", "kcal")}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = ExerciseColor
                                        )
                                        IconButton(onClick = { onDeleteActivityLog(log.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = tr("حذف", "Delete"),
                                                tint = WarningCrimson
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    // Duration Picker Dialog for selected MET Activity
    selectedActivity?.let { act ->
        var minutesText by remember(act.id) { mutableStateOf("30") }
        val mins = (PersianTextUtils.parseIntOrNull(minutesText) ?: 0).coerceAtLeast(0)
        val previewBurn = NutritionCalculator.calculateActivityCalories(act.met, weightKg, mins)

        AlertDialog(
            onDismissRequest = { selectedActivity = null },
            containerColor = PureWhiteSurface,
            shape = RoundedCornerShape(22.dp),
            title = { Text(act.name, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (act.description.isNotBlank()) {
                        Text(act.description, style = MaterialTheme.typography.bodySmall, color = InkMuted)
                    }
                    PersianNumericField(
                        value = minutesText,
                        onValueChange = { minutesText = it },
                        label = "مدت‌زمان فعالیت",
                        suffix = "دقیقه",
                        allowDecimal = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(15, 30, 45, 60).forEach { preset ->
                            Surface(
                                color = SoftCreamVariant,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { minutesText = preset.toString() }
                            ) {
                                Text(
                                    text = "${PersianTextUtils.formatInt(preset)} د",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        color = ExerciseContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${PersianTextUtils.formatInt(previewBurn)} کیلوکالری",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = ExerciseColor
                            )
                            Text(
                                text = "فرمول: ${PersianTextUtils.formatDecimal(act.met, 1)} × ${PersianTextUtils.formatDecimal(weightKg, 1)} × (${PersianTextUtils.formatInt(mins)} ÷ ۶۰)",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (mins > 0) {
                            onLogActivity(act, mins)
                            selectedActivity = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text("ثبت فعالیت")
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedActivity = null }) { Text("انصراف", color = InkMuted) }
            }
        )
    }

    if (showCustomDialog) {
        var name by remember { mutableStateOf("") }
        var caloriesText by remember { mutableStateOf("") }
        var minutesText by remember { mutableStateOf("30") }

        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            containerColor = PureWhiteSurface,
            shape = RoundedCornerShape(22.dp),
            title = { Text("ثبت فعالیت سفارشی", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("نام فعالیت") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    PersianNumericField(
                        value = caloriesText,
                        onValueChange = { caloriesText = it },
                        label = "کالری سوزانده‌شده *",
                        suffix = "کالری",
                        allowDecimal = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PersianNumericField(
                        value = minutesText,
                        onValueChange = { minutesText = it },
                        label = "مدت‌زمان (اختیاری)",
                        suffix = "دقیقه",
                        allowDecimal = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cals = PersianTextUtils.parseIntOrNull(caloriesText) ?: 0
                        val mins = PersianTextUtils.parseIntOrNull(minutesText) ?: 0
                        if (cals > 0) {
                            onLogCustomActivity(name, cals, mins)
                            showCustomDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text(tr("ثبت فعالیت", "Log Activity"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) { Text(tr("انصراف", "Cancel"), color = InkMuted) }
            }
        )
    }
}

@Composable
private fun AutoStepCounterCard(
    autoStepState: AutoStepState,
    weightKg: Double,
    onRequestPermission: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit
) {
    val dailyGoalSteps = 8000
    val autoKcal = NutritionCalculator.calculateStepsCalories(autoStepState.todaySteps, weightKg)
    val progress = (autoStepState.todaySteps.toFloat() / dailyGoalSteps.toFloat()).coerceIn(0f, 1f)

    SoftCard(
        borderColor = EmeraldPrimary.copy(alpha = 0.3f),
        modifier = Modifier.testTag("auto_step_counter_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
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
                            .size(42.dp)
                            .clip(RoundedCornerShape(13.dp))
                            .background(EmeraldContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Sensors,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = tr("قدم‌شمار خودکار گوشی", "Automatic Hardware Pedometer"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = when {
                                !autoStepState.hasHardwareSensor -> tr(
                                    "سنسور قدم‌شمار سخت‌افزاری در این دستگاه یافت نشد",
                                    "No hardware step sensor found on this device"
                                )
                                !autoStepState.hasPermission -> tr(
                                    "برای شمارش خودکار مثل سامسونگ هلث، مجوز فعالیت بدنی لازم است",
                                    "Activity recognition permission required to count steps automatically"
                                )
                                autoStepState.isEnabled && autoStepState.isListening -> tr(
                                    "فعال و متصل به سنسور سخت‌افزاری",
                                    "Active • Connected to hardware step sensor"
                                )
                                else -> tr("متوقف شده", "Paused")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (autoStepState.hasHardwareSensor && autoStepState.hasPermission && autoStepState.isEnabled) EmeraldPrimary else InkMuted
                        )
                    }
                }

                if (autoStepState.hasHardwareSensor && autoStepState.hasPermission) {
                    Switch(
                        checked = autoStepState.isEnabled,
                        onCheckedChange = onToggleEnabled,
                        colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary),
                        modifier = Modifier.testTag("auto_step_toggle_switch")
                    )
                }
            }

            when {
                !autoStepState.hasHardwareSensor -> {
                    Surface(
                        color = SoftCreamVariant.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = InkMuted, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr(
                                    "گوشی یا شبیه‌ساز فعلی سنسور قدم‌شمار ندارد؛ می‌توانید از تب «ثبت دستی قدم‌ها» در پایین استفاده کنید.",
                                    "This device does not have a built-in step counter sensor. You can still log steps manually below."
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                    }
                }

                !autoStepState.hasPermission -> {
                    Button(
                        onClick = onRequestPermission,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("auto_step_permission_button")
                    ) {
                        Icon(Icons.Rounded.DirectionsWalk, contentDescription = null, modifier = Modifier.size(19.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr("اعطای مجوز و فعال‌سازی قدم‌شمار خودکار", "Grant Permission & Enable Auto Pedometer"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                else -> {
                    Surface(
                        color = EmeraldContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text(
                                        text = tr("قدم‌های شمارش‌شده امروز", "Today's Auto Steps"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted
                                    )
                                    Text(
                                        text = "${fmtInt(autoStepState.todaySteps)} ${tr("قدم", "steps")}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = EmeraldPrimary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "+${fmtInt(autoKcal)} ${tr("کالری", "kcal")}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ExerciseColor
                                    )
                                    Text(
                                        text = tr("هدف: ${fmtInt(dailyGoalSteps)} قدم", "Goal: ${fmtInt(dailyGoalSteps)}"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                color = EmeraldPrimary,
                                trackColor = PureWhiteSurface,
                                strokeCap = StrokeCap.Round
                            )

                            if (autoStepState.sensorTypeName.isNotBlank()) {
                                Text(
                                    text = tr(
                                        "سنسور فعال: ${autoStepState.sensorTypeName} • همگام‌سازی خودکار با کالری امروز",
                                        "Sensor: ${autoStepState.sensorTypeName} • Auto-synced to today's burn"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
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
private fun ModeTogglePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) EmeraldPrimary else PureWhiteSurface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (selected) EmeraldPrimary else WarmBorder),
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) PureWhiteSurface else EmeraldPrimary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) PureWhiteSurface else MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}
