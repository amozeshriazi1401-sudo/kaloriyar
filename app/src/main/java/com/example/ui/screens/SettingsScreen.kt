package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLevel
import com.example.data.Gender
import com.example.data.UserProfileEntity
import com.example.data.WeeklyPace
import com.example.ui.components.BiweeklyWeighInScheduleCard
import com.example.ui.components.PersianNumericField
import com.example.ui.components.SectionTitle
import com.example.ui.components.SoftCard
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.CarbsColor
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExerciseColor
import com.example.ui.theme.FatColor
import com.example.ui.theme.InkMuted
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.ProteinColor
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningCrimson
import com.example.ui.theme.WaterColor
import com.example.utils.AppLanguage
import com.example.utils.BiweeklyWeighInSchedule
import com.example.utils.JalaliCalendar
import com.example.utils.MovementAnalyzer
import com.example.utils.NutritionCalculator
import com.example.utils.PersianTextUtils
import com.example.utils.fmtDec
import com.example.utils.fmtInt
import com.example.utils.localizedLabel
import com.example.utils.tr
import com.example.viewmodel.KaloriYarUiState

@Composable
fun SettingsScreen(
    uiState: KaloriYarUiState,
    currentLanguage: AppLanguage = AppLanguage.FA,
    currentThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    lastBackupTimestamp: Long? = null,
    biweeklySchedule: BiweeklyWeighInSchedule = BiweeklyWeighInSchedule(),
    needsNotificationRuntimePermission: Boolean = false,
    onSelectWeighInWeekday: (Int) -> Unit = {},
    onToggleWeighInEnabled: (Boolean) -> Unit = {},
    onNotificationPermissionResult: (Boolean) -> Unit = {},
    onSendTestWeightNotification: () -> Unit = {},
    onOpenLogWeight: () -> Unit = {},
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onReplayGuidedTour: () -> Unit = {},
    onSaveProfile: (UserProfileEntity) -> Unit,
    onExportJsonClick: () -> Unit,
    onShareJsonClick: () -> Unit = {},
    onImportJsonClick: () -> Unit,
    onClearAllData: () -> Unit
) {
    val profile = uiState.profile ?: UserProfileEntity()

    var name by remember { mutableStateOf(profile.name) }
    var gender by remember { mutableStateOf(Gender.fromKey(profile.gender)) }
    var ageText by remember { mutableStateOf(profile.age.toString()) }
    var heightText by remember { mutableStateOf(profile.heightCm.toString().removeSuffix(".0")) }
    var currentWeightText by remember { mutableStateOf(profile.currentWeightKg.toString().removeSuffix(".0")) }
    var targetWeightText by remember { mutableStateOf(profile.targetWeightKg.toString().removeSuffix(".0")) }
    var weeklyPace by remember { mutableStateOf(WeeklyPace.fromKey(profile.weeklyPace)) }
    var activityLevel by remember { mutableStateOf(ActivityLevel.fromKey(profile.activityLevel)) }
    var addExerciseToGoal by remember { mutableStateOf(profile.addExerciseToGoal) }

    var useCustomCalories by remember { mutableStateOf(profile.customCalories != null) }
    var customCaloriesText by remember { mutableStateOf((profile.customCalories ?: uiState.targets.recommendedCalories).toString()) }
    var proteinPctText by remember { mutableStateOf(profile.proteinPct.toString()) }
    var carbsPctText by remember { mutableStateOf(profile.carbsPct.toString()) }
    var fatPctText by remember { mutableStateOf(profile.fatPct.toString()) }

    var showClearConfirm by remember { mutableStateOf(false) }

    // Keep synced when external weight update or JSON restore happens
    LaunchedEffect(profile) {
        name = profile.name
        gender = Gender.fromKey(profile.gender)
        ageText = profile.age.toString()
        heightText = profile.heightCm.toString().removeSuffix(".0")
        currentWeightText = profile.currentWeightKg.toString().removeSuffix(".0")
        targetWeightText = profile.targetWeightKg.toString().removeSuffix(".0")
        weeklyPace = WeeklyPace.fromKey(profile.weeklyPace)
        activityLevel = ActivityLevel.fromKey(profile.activityLevel)
        addExerciseToGoal = profile.addExerciseToGoal
        useCustomCalories = profile.customCalories != null
        customCaloriesText = (profile.customCalories ?: uiState.targets.recommendedCalories).toString()
        proteinPctText = profile.proteinPct.toString()
        carbsPctText = profile.carbsPct.toString()
        fatPctText = profile.fatPct.toString()
    }

    val parsedAge = (PersianTextUtils.parseIntOrNull(ageText) ?: profile.age).coerceIn(12, 100)
    val parsedHeight = (PersianTextUtils.parseDoubleOrNull(heightText) ?: profile.heightCm).coerceIn(100.0, 230.0)
    val parsedWeight = (PersianTextUtils.parseDoubleOrNull(currentWeightText) ?: profile.currentWeightKg).coerceIn(30.0, 250.0)
    val parsedTarget = (PersianTextUtils.parseDoubleOrNull(targetWeightText) ?: profile.targetWeightKg).coerceIn(30.0, 250.0)
    val parsedCustomCal = PersianTextUtils.parseIntOrNull(customCaloriesText)
    val parsedP = (PersianTextUtils.parseIntOrNull(proteinPctText) ?: 30).coerceIn(10, 60)
    val parsedC = (PersianTextUtils.parseIntOrNull(carbsPctText) ?: 45).coerceIn(10, 75)
    val parsedF = (PersianTextUtils.parseIntOrNull(fatPctText) ?: 25).coerceIn(10, 60)

    val draftProfile = UserProfileEntity(
        id = 1,
        name = name.trim(),
        gender = gender.key,
        age = parsedAge,
        heightCm = parsedHeight,
        currentWeightKg = parsedWeight,
        startWeightKg = profile.startWeightKg,
        targetWeightKg = parsedTarget,
        weeklyPace = weeklyPace.key,
        activityLevel = activityLevel.key,
        addExerciseToGoal = addExerciseToGoal,
        customCalories = if (useCustomCalories && parsedCustomCal != null && parsedCustomCal > 0) parsedCustomCal else null,
        proteinPct = parsedP,
        carbsPct = parsedC,
        fatPct = parsedF,
        onboardingCompleted = true
    )
    val liveTargets = NutritionCalculator.calculateTargets(draftProfile)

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
            item {
                Text(
                    text = tr("تنظیمات و پروفایل بدنی", "Settings & Body Profile"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = EmeraldPrimary
                )
            }

            // 0. Theme Mode (Light / Dark / System) & Warm Organic Minimalism Color Legend
            item {
                SoftCard(borderColor = EmeraldPrimary.copy(alpha = 0.25f)) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.Palette,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = tr("تم رنگی و حالت نمایش", "Appearance & Theme"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tr(
                                        "به‌صورت پیش‌فرض مطابق تنظیمات تاریک/روشن گوشی است (در گوشی‌های بدون حالت تاریک، روشن نمایش داده می‌شود)",
                                        "Follows your phone's Dark/Light theme by default (falls back to Light if unsupported)"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val modes = listOf(
                                Triple(AppThemeMode.SYSTEM, tr("مطابق گوشی", "System"), Icons.Rounded.BrightnessAuto),
                                Triple(AppThemeMode.LIGHT, tr("روشن", "Light"), Icons.Rounded.LightMode),
                                Triple(AppThemeMode.DARK, tr("تاریک", "Dark"), Icons.Rounded.DarkMode)
                            )
                            modes.forEach { (mode, label, icon) ->
                                val selected = currentThemeMode == mode
                                Surface(
                                    color = if (selected) EmeraldPrimary else SoftCreamVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (selected) EmeraldPrimary else WarmBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectThemeMode(mode) }
                                        .testTag("settings_theme_${mode.key}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 11.dp, horizontal = 4.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else EmeraldPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = WarmBorder.copy(alpha = 0.7f))

                        Text(
                            text = tr("راهنمای رنگ‌بندی ثابت معیارها", "Semantic Metric Color Key"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = InkMuted
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SemanticLegendBadge(tr("پروتئین", "Protein"), ProteinColor, Modifier.weight(1f))
                                SemanticLegendBadge(tr("کربوهیدرات", "Carbs"), CarbsColor, Modifier.weight(1f))
                                SemanticLegendBadge(tr("چربی", "Fat"), FatColor, Modifier.weight(1f))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                SemanticLegendBadge(tr("آب", "Water"), WaterColor, Modifier.weight(1f))
                                SemanticLegendBadge(tr("ورزش", "Exercise"), ExerciseColor, Modifier.weight(1f))
                                SemanticLegendBadge(tr("مازاد کالری", "Over Limit"), WarningCrimson, Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // 1. Language & Step-by-Step Guide Card
            item {
                SoftCard(borderColor = EmeraldPrimary.copy(alpha = 0.25f)) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Language, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(22.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = tr("زبان برنامه و راهنما", "App Language & Guide"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tr(
                                        "زبان اصلی برنامه فارسی است؛ در صورت تمایل می‌توانید به انگلیسی تغییر دهید",
                                        "Persian is the primary language; switch between Persian and English anytime"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppLanguage.entries.forEach { lang ->
                                val selected = currentLanguage == lang
                                Surface(
                                    color = if (selected) EmeraldPrimary else SoftCreamVariant,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (selected) EmeraldPrimary else WarmBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onSelectLanguage(lang) }
                                        .testTag("settings_lang_${lang.code}")
                                ) {
                                    Text(
                                        text = if (lang == AppLanguage.FA) "فارسی (پیش‌فرض)" else "English",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = WarmBorder.copy(alpha = 0.7f))

                        OutlinedButton(
                            onClick = onReplayGuidedTour,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, EmeraldPrimary.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_replay_guide_button")
                        ) {
                            Icon(Icons.Rounded.HelpOutline, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("مشاهده مجدد راهنمای مرحله‌ای برنامه", "Replay Step-by-Step App Guide"),
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // 0.5 Biweekly Mandatory Weigh-In Day & Notification Reminder Settings
            item {
                BiweeklyWeighInScheduleCard(
                    schedule = biweeklySchedule,
                    needsNotificationRuntimePermission = needsNotificationRuntimePermission,
                    onSelectWeekday = onSelectWeighInWeekday,
                    onToggleEnabled = onToggleWeighInEnabled,
                    onNotificationPermissionResult = onNotificationPermissionResult,
                    onSendTestNotification = onSendTestWeightNotification,
                    onOpenLogWeight = onOpenLogWeight
                )
            }

            // 1. Body Profile Form
            item {
                SoftCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionTitle(title = tr("مشخصات فردی و بدنی", "Personal & Body Profile"))

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(tr("نام", "Name")) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = WarmBorder
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Gender.entries.forEach { g ->
                                val selected = gender == g
                                Surface(
                                    color = if (selected) EmeraldContainer else SoftCreamVariant.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (selected) EmeraldPrimary else WarmBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { gender = g }
                                ) {
                                    Text(
                                        text = g.localizedLabel(currentLanguage),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 12.dp)
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PersianNumericField(
                                value = ageText,
                                onValueChange = { ageText = it },
                                label = tr("سن", "Age"),
                                suffix = tr("سال", "yrs"),
                                allowDecimal = false,
                                modifier = Modifier.weight(1f)
                            )
                            PersianNumericField(
                                value = heightText,
                                onValueChange = { heightText = it },
                                label = tr("قد", "Height"),
                                suffix = tr("س‌م", "cm"),
                                allowDecimal = false,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PersianNumericField(
                                value = currentWeightText,
                                onValueChange = { currentWeightText = it },
                                label = tr("وزن فعلی", "Current Weight"),
                                suffix = tr("ک‌گ", "kg"),
                                allowDecimal = true,
                                modifier = Modifier.weight(1f)
                            )
                            PersianNumericField(
                                value = targetWeightText,
                                onValueChange = { targetWeightText = it },
                                label = tr("وزن هدف", "Target Weight"),
                                suffix = tr("ک‌گ", "kg"),
                                allowDecimal = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text(
                            text = tr("سرعت تغییر وزن", "Weekly Weight Pace"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WeeklyPace.entries.forEach { p ->
                                val selected = weeklyPace == p
                                Surface(
                                    color = if (selected) EmeraldPrimary else SoftCreamVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { weeklyPace = p }
                                ) {
                                    Text(
                                        text = if (currentLanguage.isEnglish) {
                                            p.localizedLabel(currentLanguage)
                                        } else {
                                            when (p) {
                                                WeeklyPace.MAINTAIN -> "تثبیت"
                                                WeeklyPace.SLOW -> "۰.۲۵ ک‌گ"
                                                WeeklyPace.MODERATE -> "۰.۵ ک‌گ"
                                                WeeklyPace.FAST -> "۰.۷۵ ک‌گ"
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 9.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = tr("سطح فعالیت پایه", "Baseline Activity Level"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            ActivityLevel.entries.forEach { lvl ->
                                val selected = activityLevel == lvl
                                Surface(
                                    color = if (selected) EmeraldContainer.copy(alpha = 0.6f) else SoftCreamVariant.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, if (selected) EmeraldPrimary else WarmBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { activityLevel = lvl }
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = lvl.localizedLabel(currentLanguage),
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "×${fmtDec(lvl.multiplier, 2)}",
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

            // 2. Transparent Scientific Formulas Card
            item {
                SoftCard(
                    containerColor = EmeraldContainer,
                    borderColor = EmeraldPrimary.copy(alpha = 0.28f)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Calculate, contentDescription = null, tint = EmeraldPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("فرمول‌های محاسبه شفاف (Mifflin-St Jeor)", "Scientific Formulas (Mifflin-St Jeor)"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = OnEmeraldContainer
                            )
                        }
                        val genderOffset = if (gender == Gender.MALE) "+ ${fmtInt(5)}" else "− ${fmtInt(161)}"
                        Text(
                            text = "BMR = (${fmtInt(10)} × ${fmtDec(parsedWeight, 1)}) + (${fmtDec(6.25, 2)} × ${fmtDec(parsedHeight, 0)}) − (${fmtInt(5)} × ${fmtInt(parsedAge)}) $genderOffset = ${fmtInt(liveTargets.bmr)} ${tr("کالری", "kcal")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnEmeraldContainer
                        )
                        Text(
                            text = "TDEE = ${fmtInt(liveTargets.bmr)} × ${fmtDec(activityLevel.multiplier, 3)} = ${fmtInt(liveTargets.tdee)} ${tr("کالری", "kcal")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = OnEmeraldContainer
                        )
                        Text(
                            text = tr(
                                "هدف پیشنهادی: ${fmtInt(liveTargets.recommendedCalories)} کالری (کف ایمن: ${fmtInt(liveTargets.safeFloorCalories)} کالری برای ${gender.label}‌ها)",
                                "Recommended Goal: ${fmtInt(liveTargets.recommendedCalories)} kcal (Safe floor: ${fmtInt(liveTargets.safeFloorCalories)} kcal)"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldPrimary
                        )
                    }
                }
            }

            // 3. Exercise Toggle & Manual Calorie/Macro Overrides
            item {
                SoftCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionTitle(title = tr("تنظیمات هدف کالری و ماکروها", "Calorie & Macro Targets"))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("افزودن کالری ورزش‌ها به سقف روزانه", "Add Exercise Burn to Daily Goal"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tr(
                                        "کالری سوزانده‌شده از ورزش و قدم‌ها به سهمیه کالری همان روز اضافه شود",
                                        "Add burned calories from workouts & steps to today's calorie budget"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                            Switch(
                                checked = addExerciseToGoal,
                                onCheckedChange = { addExerciseToGoal = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary),
                                modifier = Modifier.testTag("settings_exercise_toggle")
                            )
                        }

                        HorizontalDivider(color = WarmBorder.copy(alpha = 0.7f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr("تنظیم دستی هدف کالری روزانه", "Custom Daily Calorie Goal"),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tr(
                                        "در صورت غیرفعال بودن، عدد علمی پیشنهادی اعمال می‌شود",
                                        "When off, the scientifically calculated target is used"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                            Switch(
                                checked = useCustomCalories,
                                onCheckedChange = { useCustomCalories = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = SaffronAccent)
                            )
                        }

                        if (useCustomCalories) {
                            PersianNumericField(
                                value = customCaloriesText,
                                onValueChange = { customCaloriesText = it },
                                label = tr("سقف کالری دلخواه", "Custom Calorie Goal"),
                                suffix = tr("کالری", "kcal"),
                                allowDecimal = false,
                                modifier = Modifier.fillMaxWidth()
                            )

                            if (liveTargets.isBelowSafeFloor) {
                                Surface(
                                    color = WarningContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = WarningCrimson, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = tr(
                                                "هشدار سلامت: کالری انتخابی شما پایین‌تر از کف ایمن (${fmtInt(liveTargets.safeFloorCalories)} کالری) است. کاهش شدید کالری ممکن است باعث افت انرژی و تحلیل عضلانی شود.",
                                                "Health warning: Your target is below the safe minimum (${fmtInt(liveTargets.safeFloorCalories)} kcal)."
                                            ),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarningCrimson
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = WarmBorder.copy(alpha = 0.7f))

                        Text(
                            text = tr("سهم درصدی ماکروها (جمع ایده‌آل: ۱۰۰٪)", "Macro Split % (Ideal sum: 100%)"),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PersianNumericField(
                                value = proteinPctText,
                                onValueChange = { proteinPctText = it },
                                label = tr("پروتئین ٪", "Protein %"),
                                allowDecimal = false,
                                modifier = Modifier.weight(1f)
                            )
                            PersianNumericField(
                                value = carbsPctText,
                                onValueChange = { carbsPctText = it },
                                label = tr("کربو ٪", "Carbs %"),
                                allowDecimal = false,
                                modifier = Modifier.weight(1f)
                            )
                            PersianNumericField(
                                value = fatPctText,
                                onValueChange = { fatPctText = it },
                                label = tr("چربی ٪", "Fat %"),
                                allowDecimal = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val pctSum = parsedP + parsedC + parsedF
                        Text(
                            text = tr(
                                "جمع فعلی: ${fmtInt(pctSum)}٪ • معادل ${fmtInt(liveTargets.proteinGrams)}گ پروتئین، ${fmtInt(liveTargets.carbsGrams)}گ کربوهیدرات، ${fmtInt(liveTargets.fatGrams)}گ چربی",
                                "Total: ${fmtInt(pctSum)}% • ${fmtInt(liveTargets.proteinGrams)}g Protein, ${fmtInt(liveTargets.carbsGrams)}g Carbs, ${fmtInt(liveTargets.fatGrams)}g Fat"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (pctSum == 100) EmeraldPrimary else SaffronAccent
                        )

                        Button(
                            onClick = { onSaveProfile(draftProfile) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("settings_save_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("ذخیره تنظیمات و به‌روزرسانی برنامه", "Save Settings & Update Plan"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 4. Backup & Restore (Version-Safe JSON Export / Share / Import)
            item {
                SoftCard(borderColor = EmeraldPrimary.copy(alpha = 0.25f)) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionTitle(
                            title = tr("پشتیبان‌گیری و انتقال به نسخه جدید", "Backup & Upgrade Transfer"),
                            subtitle = tr(
                                "ذخیره کامل پروفایل، وعده‌ها، غذاهای سفارشی، ورزش، آب، وزن‌ها و تنظیمات در یک فایل سازگار با تمام نسخه‌های بعدی",
                                "Save your full profile, meals, custom foods, workouts, water, weights & preferences for future app updates"
                            )
                        )

                        // Current Backup Inventory Summary
                        Surface(
                            color = SoftCreamVariant,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = tr(
                                        "اطلاعات آماده پشتیبان‌گیری: ${fmtInt(uiState.allFoodLogs.size)} وعده • ${fmtInt(uiState.customFoods.size)} غذای سفارشی • ${fmtInt(uiState.allActivityLogs.size)} فعالیت • ${fmtInt(uiState.weightEntries.size)} وزن",
                                        "Ready to back up: ${fmtInt(uiState.allFoodLogs.size)} meals • ${fmtInt(uiState.customFoods.size)} custom foods • ${fmtInt(uiState.allActivityLogs.size)} activities • ${fmtInt(uiState.weightEntries.size)} weights"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (lastBackupTimestamp != null) {
                                    val backupTimeStr = MovementAnalyzer.formatClockTime(lastBackupTimestamp, currentLanguage)
                                    val backupDateKey = remember(lastBackupTimestamp) {
                                        val cal = java.util.Calendar.getInstance().apply { timeInMillis = lastBackupTimestamp }
                                        String.format(
                                            java.util.Locale.US,
                                            "%04d-%02d-%02d",
                                            cal.get(java.util.Calendar.YEAR),
                                            cal.get(java.util.Calendar.MONTH) + 1,
                                            cal.get(java.util.Calendar.DAY_OF_MONTH)
                                        )
                                    }
                                    Text(
                                        text = tr(
                                            "آخرین پشتیبان‌گیری: ${JalaliCalendar.formatShortPersianDate(backupDateKey)} ساعت $backupTimeStr",
                                            "Last backup: $backupDateKey at $backupTimeStr"
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = tr(
                                        "راهنمای نصب نسخه جدید: قبل از نصب نسخه جدید «ذخیره فایل پشتیبان» یا «ارسال فایل» را بزنید. در نسخه جدید می‌توانید از همان صفحه اول یا همین بخش با «بازیابی فایل» تمام اطلاعاتتان را برگردانید.",
                                        "Upgrading to a new version: export or share your backup file first, then restore it right from the welcome screen or here."
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onExportJsonClick,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                modifier = Modifier
                                    .weight(1.1f)
                                    .height(48.dp)
                                    .testTag("settings_export_button")
                            ) {
                                Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("ذخیره فایل", "Save Backup"), fontWeight = FontWeight.Bold, maxLines = 1)
                            }

                            OutlinedButton(
                                onClick = onShareJsonClick,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, EmeraldPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_share_backup_button")
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(17.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(tr("ارسال فایل", "Share File"), color = EmeraldPrimary, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }

                        OutlinedButton(
                            onClick = onImportJsonClick,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, SaffronAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_import_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, tint = SaffronAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("بازیابی اطلاعات از فایل پشتیبان (JSON)", "Restore from Backup File (JSON)"), color = SaffronAccent, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 5. Danger Zone - Clear All Data
            item {
                SoftCard(borderColor = WarningCrimson.copy(alpha = 0.35f)) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionTitle(
                            title = tr("پاک‌سازی داده‌ها", "Clear All Data"),
                            subtitle = tr("حذف کامل پروفایل، وعده‌ها، ورزش‌ها و تاریخچه وزن", "Permanently delete profile, meals, workouts, and weight history")
                        )
                        OutlinedButton(
                            onClick = { showClearConfirm = true },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, WarningCrimson),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = WarningCrimson),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_clear_all_button")
                        ) {
                            Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(19.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("پاک کردن تمام داده‌های اپلیکیشن", "Erase All App Data"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(14.dp)) }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = PureWhiteSurface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = tr("تأیید پاک‌سازی کامل داده‌ها", "Confirm Erase All Data"),
                    fontWeight = FontWeight.Bold,
                    color = WarningCrimson
                )
            },
            text = {
                Text(
                    text = tr(
                        "آیا مطمئن هستید؟ تمامی وعده‌های غذایی، فعالیت‌ها، تاریخچه وزن، غذاهای سفارشی و پروفایل شما برای همیشه پاک خواهند شد و به صفحه راه‌اندازی اولیه برمی‌گردید.",
                        "Are you sure? All meals, activities, weight logs, custom foods, and your profile will be permanently deleted."
                    ),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WarningCrimson)
                ) {
                    Text(tr("بله، همه را پاک کن", "Yes, Erase All"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text(tr("انصراف", "Cancel"), color = InkMuted)
                }
            }
        )
    }
}

@Composable
private fun SemanticLegendBadge(
    label: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.13f),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1
            )
        }
    }
}
