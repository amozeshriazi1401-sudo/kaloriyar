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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Save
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
import com.example.ui.components.PersianNumericField
import com.example.ui.components.SectionTitle
import com.example.ui.components.SoftCard
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningCrimson
import com.example.utils.NutritionCalculator
import com.example.utils.PersianTextUtils
import com.example.viewmodel.KaloriYarUiState

@Composable
fun SettingsScreen(
    uiState: KaloriYarUiState,
    onSaveProfile: (UserProfileEntity) -> Unit,
    onExportJsonClick: () -> Unit,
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
                    text = "تنظیمات و پروفایل بدنی",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = EmeraldPrimary
                )
            }

            // 1. Body Profile Form
            item {
                SoftCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionTitle(title = "مشخصات فردی و بدنی")

                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("نام") },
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
                                        text = g.label,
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
                                label = "سن",
                                suffix = "سال",
                                allowDecimal = false,
                                modifier = Modifier.weight(1f)
                            )
                            PersianNumericField(
                                value = heightText,
                                onValueChange = { heightText = it },
                                label = "قد",
                                suffix = "س‌م",
                                allowDecimal = false,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PersianNumericField(
                                value = currentWeightText,
                                onValueChange = { currentWeightText = it },
                                label = "وزن فعلی",
                                suffix = "ک‌گ",
                                allowDecimal = true,
                                modifier = Modifier.weight(1f)
                            )
                            PersianNumericField(
                                value = targetWeightText,
                                onValueChange = { targetWeightText = it },
                                label = "وزن هدف",
                                suffix = "ک‌گ",
                                allowDecimal = true,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Text("سرعت تغییر وزن", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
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
                                        text = when (p) {
                                            WeeklyPace.MAINTAIN -> "تثبیت"
                                            WeeklyPace.SLOW -> "۰.۲۵ ک‌گ"
                                            WeeklyPace.MODERATE -> "۰.۵ ک‌گ"
                                            WeeklyPace.FAST -> "۰.۷۵ ک‌گ"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) PureWhiteSurface else MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 9.dp)
                                    )
                                }
                            }
                        }

                        Text("سطح فعالیت پایه", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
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
                                            text = "${lvl.label} — ${lvl.description}",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "×${PersianTextUtils.formatDecimal(lvl.multiplier, 2)}",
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
                SoftCard(containerColor = EmeraldContainer.copy(alpha = 0.35f), borderColor = EmeraldPrimary.copy(alpha = 0.3f)) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Calculate, contentDescription = null, tint = EmeraldPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "فرمول‌های محاسبه شفاف (Mifflin-St Jeor)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary
                            )
                        }
                        val genderOffset = if (gender == Gender.MALE) "+ ۵" else "− ۱۶۱"
                        Text(
                            text = "BMR = (۱۰ × ${PersianTextUtils.formatDecimal(parsedWeight, 1)}) + (۶.۲۵ × ${PersianTextUtils.formatDecimal(parsedHeight, 0)}) − (۵ × ${PersianTextUtils.formatInt(parsedAge)}) $genderOffset = ${PersianTextUtils.formatInt(liveTargets.bmr)} کالری",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "TDEE = ${PersianTextUtils.formatInt(liveTargets.bmr)} × ${PersianTextUtils.formatDecimal(activityLevel.multiplier, 3)} = ${PersianTextUtils.formatInt(liveTargets.tdee)} کالری",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Text(
                            text = "هدف پیشنهادی: ${PersianTextUtils.formatInt(liveTargets.recommendedCalories)} کالری (کف ایمن: ${PersianTextUtils.formatInt(liveTargets.safeFloorCalories)} کالری برای ${gender.label}‌ها)",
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
                        SectionTitle(title = "تنظیمات هدف کالری و ماکروها")

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("افزودن کالری ورزش‌ها به سقف روزانه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    "کالری سوزانده‌شده از ورزش و قدم‌ها به سهمیه کالری همان روز اضافه شود",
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
                                Text("تنظیم دستی هدف کالری روزانه", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("در صورت غیرفعال بودن، عدد علمی پیشنهادی اعمال می‌شود", style = MaterialTheme.typography.labelSmall, color = InkMuted)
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
                                label = "سقف کالری دلخواه",
                                suffix = "کالری",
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
                                            text = "هشدار سلامت: کالری انتخابی شما پایین‌تر از کف ایمن (${PersianTextUtils.formatInt(liveTargets.safeFloorCalories)} کالری) است. کاهش شدید کالری ممکن است باعث افت انرژی و تحلیل عضلانی شود.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = WarningCrimson
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = WarmBorder.copy(alpha = 0.7f))

                        Text("سهم درصدی ماکروها (جمع ایده‌آل: ۱۰۰٪)", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PersianNumericField(
                                value = proteinPctText,
                                onValueChange = { proteinPctText = it },
                                label = "پروتئین ٪",
                                allowDecimal = false,
                                modifier = Modifier.weight(1f)
                            )
                            PersianNumericField(
                                value = carbsPctText,
                                onValueChange = { carbsPctText = it },
                                label = "کربو ٪",
                                allowDecimal = false,
                                modifier = Modifier.weight(1f)
                            )
                            PersianNumericField(
                                value = fatPctText,
                                onValueChange = { fatPctText = it },
                                label = "چربی ٪",
                                allowDecimal = false,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        val pctSum = parsedP + parsedC + parsedF
                        Text(
                            text = "جمع فعلی: ${PersianTextUtils.formatInt(pctSum)}٪ • معادل ${PersianTextUtils.formatInt(liveTargets.proteinGrams)}گ پروتئین، ${PersianTextUtils.formatInt(liveTargets.carbsGrams)}گ کربوهیدرات، ${PersianTextUtils.formatInt(liveTargets.fatGrams)}گ چربی",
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
                            Text("ذخیره تنظیمات و به‌روزرسانی برنامه", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // 4. Backup & Restore (JSON Export / Import)
            item {
                SoftCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionTitle(
                            title = "پشتیبان‌گیری و بازیابی (JSON)",
                            subtitle = "ذخیره کامل داده‌ها روی گوشی یا انتقال به دستگاه دیگر"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onExportJsonClick,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, EmeraldPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_export_button")
                            ) {
                                Icon(Icons.Rounded.Upload, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("خروجی JSON", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = onImportJsonClick,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, SaffronAccent),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("settings_import_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, tint = SaffronAccent, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("بازیابی JSON", color = SaffronAccent, fontWeight = FontWeight.Bold)
                            }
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
                            title = "پاک‌سازی داده‌ها",
                            subtitle = "حذف کامل پروفایل، وعده‌ها، ورزش‌ها و تاریخچه وزن"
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
                            Text("پاک کردن تمام داده‌های اپلیکیشن", fontWeight = FontWeight.Bold)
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
            title = { Text("تأیید پاک‌سازی کامل داده‌ها", fontWeight = FontWeight.Bold, color = WarningCrimson) },
            text = {
                Text(
                    text = "آیا مطمئن هستید؟ تمامی وعده‌های غذایی، فعالیت‌ها، تاریخچه وزن، غذاهای سفارشی و پروفایل شما برای همیشه پاک خواهند شد و به صفحه راه‌اندازی اولیه برمی‌گردید.",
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
                    Text("بله، همه را پاک کن", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("انصراف", color = InkMuted)
                }
            }
        )
    }
}
