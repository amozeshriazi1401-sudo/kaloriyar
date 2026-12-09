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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActivityCatalogItem
import com.example.ui.components.DailyBurnedBreakdownDialog
import com.example.ui.components.ManualStepsDistanceCard
import com.example.ui.components.PersianNumericField
import com.example.ui.components.SectionTitle
import com.example.ui.components.SoftCard
import com.example.ui.components.TrackedStepsOverviewCard
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExerciseColor
import com.example.ui.theme.ExerciseContainer
import com.example.ui.theme.InkMuted
import com.example.ui.theme.OnBrandWhite
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarningCrimson
import com.example.utils.AutoStepState
import com.example.utils.LocalAppLanguage
import com.example.utils.MovementAnalysis
import com.example.utils.MovementAnalyzer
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
    onLogManualMovement: (MovementAnalysis, Boolean) -> Unit,
    onLogCustomActivity: (String, Int, Int) -> Unit,
    onDeleteActivityLog: (Long) -> Unit
) {
    val stepPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onStepPermissionResult(granted)
    }

    // 3-tab menu: 0 = فعالیت‌های ورزشی, 1 = قدم‌های طی‌شده, 2 = ثبت دستی قدم‌ها
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedActivity by remember { mutableStateOf<ActivityCatalogItem?>(null) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var showBurnBreakdownDialog by remember { mutableStateOf(false) }

    val lang = LocalAppLanguage.current
    val weightKg = uiState.profile?.currentWeightKg ?: 70.0
    val heightCm = uiState.profile?.heightCm ?: 170.0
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
            // Header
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

            // Clickable Samsung Health-style "Calories Burned Today" Hero Card
            item {
                SoftCard(
                    containerColor = ExerciseContainer,
                    borderColor = ExerciseColor.copy(alpha = 0.28f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .clickable { showBurnBreakdownDialog = true }
                        .testTag("activity_burned_summary_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ExerciseColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = OnBrandWhite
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
                                    text = tr(
                                        "برای مشاهده جزئیات پیاده‌روی، دویدن و ورزش‌ها لمس کنید",
                                        "Tap to inspect daily walking, running & workout timeline"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ExerciseColor.copy(alpha = 0.9f),
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (!addExerciseToGoal) {
                                    Text(
                                        text = tr("افزودن خودکار به سقف کالری در تنظیمات غیرفعال است", "Auto-add to calorie budget is off in Settings"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted
                                    )
                                }
                            }
                        }

                        Surface(
                            color = PureWhiteSurface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ExerciseColor.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("جزئیات", "Details"),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = ExerciseColor
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                    contentDescription = tr("جزئیات کالری سوزانده‌شده", "Burned details"),
                                    tint = ExerciseColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3-Tab Segmented Navigation: فعالیت‌های ورزشی | قدم‌های طی‌شده | ثبت دستی قدم‌ها
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThreeWayModePill(
                        label = tr("فعالیت‌های ورزشی", "Workouts"),
                        icon = Icons.Rounded.DirectionsRun,
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("activity_tab_exercises")
                    )
                    ThreeWayModePill(
                        label = tr("قدم‌های طی‌شده", "Tracked Steps"),
                        icon = Icons.Rounded.DirectionsWalk,
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("activity_tab_tracked_steps")
                    )
                    ThreeWayModePill(
                        label = tr("ثبت دستی قدم‌ها", "Manual Steps"),
                        icon = Icons.Rounded.EditNote,
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("activity_tab_steps")
                    )
                }
            }

            when (selectedTab) {
                0 -> {
                    // Tab 0: Searchable Sports & Workouts Catalog (MET)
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
                        val kcalPer30Min = NutritionCalculator.calculateActivityCalories(act.met, weightKg, 30, heightCm)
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

                1 -> {
                    // Tab 1: Auto-Tracked Steps (with Duration, Calories, Distance, Walk vs Run Detection & Sessions)
                    item {
                        TrackedStepsOverviewCard(
                            autoStepState = autoStepState,
                            weightKg = weightKg,
                            heightCm = heightCm,
                            onRequestPermission = {
                                if (needsStepRuntimePermission) {
                                    stepPermissionLauncher.launch(Manifest.permission.ACTIVITY_RECOGNITION)
                                } else {
                                    onStepPermissionResult(true)
                                }
                            },
                            onToggleEnabled = onToggleAutoSteps,
                            onOpenBreakdown = { showBurnBreakdownDialog = true },
                            onSwitchToManualTab = { selectedTab = 2 }
                        )
                    }
                }

                else -> {
                    // Tab 2: Manual Steps OR Distance + Duration with Auto Walk vs Run Detection
                    item {
                        ManualStepsDistanceCard(
                            weightKg = weightKg,
                            heightCm = heightCm,
                            onLogManualMovement = onLogManualMovement
                        )
                    }
                }
            }

            // Today's Logged Activities Summary List
            if (summary.activityLogs.isNotEmpty()) {
                item {
                    SoftCard {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SectionTitle(
                                title = tr("فعالیت‌های ثبت‌شده در این روز", "Logged Activities"),
                                trailing = {
                                    TextButton(onClick = { showBurnBreakdownDialog = true }) {
                                        Text(
                                            text = tr("جدول زمانی", "Timeline"),
                                            color = ExerciseColor,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            )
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
                                        val timeTag = MovementAnalyzer.formatClockTime(log.timestamp, lang)
                                        val detailParts = buildList {
                                            add(tr("ساعت $timeTag", "at $timeTag"))
                                            if (log.minutes > 0) add("${fmtInt(log.minutes)} ${tr("دقیقه", "min")}")
                                            if (log.steps > 0) add("${fmtInt(log.steps)} ${tr("قدم", "steps")}")
                                        }
                                        Text(
                                            text = detailParts.joinToString(" • "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkMuted
                                        )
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

    // Samsung Health-style Daily Burned Calories Breakdown Dialog
    if (showBurnBreakdownDialog) {
        DailyBurnedBreakdownDialog(
            dateKey = uiState.selectedDateKey,
            activityLogs = summary.activityLogs,
            autoStepState = autoStepState,
            weightKg = weightKg,
            heightCm = heightCm,
            onDeleteActivityLog = onDeleteActivityLog,
            onDismiss = { showBurnBreakdownDialog = false }
        )
    }

    // Duration Picker Dialog for selected MET Activity
    selectedActivity?.let { act ->
        var minutesText by remember(act.id) { mutableStateOf("30") }
        val mins = (PersianTextUtils.parseIntOrNull(minutesText) ?: 0).coerceAtLeast(0)
        val previewBurn = NutritionCalculator.calculateActivityCalories(act.met, weightKg, mins, heightCm)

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
                    Text(
                        text = tr(
                            "محاسبه اختصاصی بر اساس وزن ${fmtDec(weightKg, 1)} ک‌گ و قد ${fmtDec(heightCm, 0)} س‌م",
                            "Personalized for ${fmtDec(weightKg, 1)} kg & ${fmtDec(heightCm, 0)} cm"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    PersianNumericField(
                        value = minutesText,
                        onValueChange = { minutesText = it },
                        label = tr("مدت‌زمان فعالیت", "Duration"),
                        suffix = tr("دقیقه", "min"),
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
                                    text = "${fmtInt(preset)} ${tr("د", "m")}",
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
                                text = "${fmtInt(previewBurn)} ${tr("کیلوکالری", "kcal")}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = ExerciseColor
                            )
                            Text(
                                text = "MET ${fmtDec(act.met, 1)} × ${fmtDec(weightKg, 1)} × (${fmtInt(mins)} ÷ 60)",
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
                    Text(tr("ثبت فعالیت", "Log Workout"))
                }
            },
            dismissButton = {
                TextButton(onClick = { selectedActivity = null }) { Text(tr("انصراف", "Cancel"), color = InkMuted) }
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
            title = { Text(tr("ثبت فعالیت سفارشی", "Log Custom Activity"), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(tr("نام فعالیت", "Activity Name")) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    PersianNumericField(
                        value = caloriesText,
                        onValueChange = { caloriesText = it },
                        label = tr("کالری سوزانده‌شده *", "Calories Burned *"),
                        suffix = tr("کالری", "kcal"),
                        allowDecimal = false,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PersianNumericField(
                        value = minutesText,
                        onValueChange = { minutesText = it },
                        label = tr("مدت‌زمان (اختیاری)", "Duration (optional)"),
                        suffix = tr("دقیقه", "min"),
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
private fun ThreeWayModePill(
    label: String,
    icon: ImageVector,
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else EmeraldPrimary,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
