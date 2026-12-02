package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ActivityLevel
import com.example.data.Gender
import com.example.data.UserProfileEntity
import com.example.data.WeeklyPace
import com.example.ui.components.BmiSpectrumBar
import com.example.ui.components.PersianNumericField
import com.example.ui.components.SoftCard
import com.example.ui.theme.CarbsColor
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldHeroEnd
import com.example.ui.theme.EmeraldHeroStart
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.FatColor
import com.example.ui.theme.InkMuted
import com.example.ui.theme.OnBrandWhite
import com.example.ui.theme.ProteinColor
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.WarmBorder
import com.example.utils.JalaliCalendar
import com.example.utils.NutritionCalculator
import com.example.utils.PersianTextUtils

@Composable
fun OnboardingScreen(
    onRestoreBackupClick: () -> Unit = {},
    onComplete: (
        name: String,
        gender: Gender,
        age: Int,
        heightCm: Double,
        currentWeightKg: Double,
        targetWeightKg: Double,
        weeklyPace: WeeklyPace,
        activityLevel: ActivityLevel,
        weighInWeekday: Int
    ) -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf(Gender.FEMALE) }
    var ageText by remember { mutableStateOf("28") }
    var heightText by remember { mutableStateOf("165") }
    var currentWeightText by remember { mutableStateOf("72") }
    var targetWeightText by remember { mutableStateOf("64") }
    var weeklyPace by remember { mutableStateOf(WeeklyPace.MODERATE) }
    var activityLevel by remember { mutableStateOf(ActivityLevel.LIGHT) }
    var weighInWeekday by remember { mutableIntStateOf(0) } // Default: Saturday (شنبه)

    val age = (PersianTextUtils.parseIntOrNull(ageText) ?: 28).coerceIn(12, 100)
    val heightCm = (PersianTextUtils.parseDoubleOrNull(heightText) ?: 165.0).coerceIn(110.0, 230.0)
    val currentWeight = (PersianTextUtils.parseDoubleOrNull(currentWeightText) ?: 72.0).coerceIn(30.0, 250.0)
    val targetWeight = (PersianTextUtils.parseDoubleOrNull(targetWeightText) ?: 64.0).coerceIn(30.0, 250.0)

    val previewProfile = remember(name, gender, age, heightCm, currentWeight, targetWeight, weeklyPace, activityLevel) {
        UserProfileEntity(
            name = name,
            gender = gender.key,
            age = age,
            heightCm = heightCm,
            currentWeightKg = currentWeight,
            startWeightKg = currentWeight,
            targetWeightKg = targetWeight,
            weeklyPace = weeklyPace.key,
            activityLevel = activityLevel.key,
            onboardingCompleted = true
        )
    }
    val previewTargets = remember(previewProfile) {
        NutritionCalculator.calculateTargets(previewProfile)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // Brand Header & Progress
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Brush.linearGradient(listOf(EmeraldHeroStart, EmeraldHeroEnd))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Restaurant,
                            contentDescription = null,
                            tint = OnBrandWhite,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "کالری‌یار",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldPrimary
                        )
                        Text(
                            text = "شمارش کالری هوشمند غذاهای ایرانی",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                }
                Surface(
                    color = EmeraldContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "مرحله ${PersianTextUtils.formatInt(step + 1)} از ۴",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LinearProgressIndicator(
                progress = { (step + 1) / 4f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = EmeraldPrimary,
                trackColor = SoftCreamVariant,
                strokeCap = StrokeCap.Round
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Step Content
            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                label = "onboarding_step_content"
            ) { currentStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (currentStep) {
                        0 -> {
                            Text(
                                text = "خوش آمدید! بیایید برنامه اختصاصی شما را بسازیم",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "اطلاعات پایه بدنی را وارد کنید تا نیاز دقیق کالری و ماکروهای شما با فرمول علمی Mifflin-St Jeor محاسبه شود.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMuted
                            )

                            // One-tap Backup Restore entry point for users installing a new version
                            Surface(
                                color = SaffronContainer,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, SaffronAccent.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(onClick = onRestoreBackupClick)
                                    .testTag("onboarding_restore_backup_button")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Download,
                                            contentDescription = null,
                                            tint = SaffronAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "نسخه جدید نصب کرده‌اید؟",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = "فایل پشتیبان قبلی را انتخاب کنید تا تمام اطلاعاتتان برگردد",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkMuted
                                            )
                                        }
                                    }
                                    Surface(
                                        color = SaffronAccent,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "بازیابی",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }

                            SoftCard {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    OutlinedTextField(
                                        value = name,
                                        onValueChange = { name = it },
                                        label = { Text("نام شما (اختیاری)") },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = EmeraldPrimary,
                                            unfocusedBorderColor = WarmBorder
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_name_input")
                                    )

                                    Text(
                                        text = "جنسیت",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Gender.entries.forEach { g ->
                                            val selected = gender == g
                                            Surface(
                                                color = if (selected) EmeraldContainer else SoftCreamVariant.copy(alpha = 0.5f),
                                                shape = RoundedCornerShape(14.dp),
                                                border = BorderStroke(
                                                    width = if (selected) 2.dp else 1.dp,
                                                    color = if (selected) EmeraldPrimary else WarmBorder
                                                ),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .clickable { gender = g }
                                                    .testTag("onboarding_gender_${g.key}")
                                            ) {
                                                Text(
                                                    text = g.label,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.onSurface,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.padding(vertical = 14.dp)
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        PersianNumericField(
                                            value = ageText,
                                            onValueChange = { ageText = it },
                                            label = "سن",
                                            suffix = "سال",
                                            allowDecimal = false,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("onboarding_age_input")
                                        )
                                        PersianNumericField(
                                            value = heightText,
                                            onValueChange = { heightText = it },
                                            label = "قد",
                                            suffix = "سانتی‌متر",
                                            allowDecimal = false,
                                            modifier = Modifier
                                                .weight(1f)
                                                .testTag("onboarding_height_input")
                                        )
                                    }

                                    PersianNumericField(
                                        value = currentWeightText,
                                        onValueChange = { currentWeightText = it },
                                        label = "وزن فعلی",
                                        suffix = "کیلوگرم",
                                        allowDecimal = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_weight_input")
                                    )
                                }
                            }
                        }

                        1 -> {
                            Text(
                                text = "وزن هدف و سرعت تغییر وزن",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "وزن ایده‌آل خود و سرعت دلخواه را انتخاب کنید. تغییر وزن متعادل (۰.۵ کیلو در هفته) پایدارترین نتیجه را دارد.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMuted
                            )

                            SoftCard {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    PersianNumericField(
                                        value = targetWeightText,
                                        onValueChange = { targetWeightText = it },
                                        label = "وزن هدف",
                                        suffix = "کیلوگرم",
                                        allowDecimal = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("onboarding_target_weight_input")
                                    )

                                    val diff = targetWeight - currentWeight
                                    val directionLabel = when {
                                        diff < -0.2 -> "هدف: کاهش ${PersianTextUtils.formatDecimal(-diff)} کیلوگرم"
                                        diff > 0.2 -> "هدف: افزایش ${PersianTextUtils.formatDecimal(diff)} کیلوگرم"
                                        else -> "هدف: تثبیت وزن فعلی"
                                    }
                                    Surface(
                                        color = SaffronContainer,
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            text = directionLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = SaffronAccent,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            Text(
                                text = "سرعت تغییر وزن هفتگی",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )

                            WeeklyPace.entries.forEach { pace ->
                                val selected = weeklyPace == pace
                                SoftCard(
                                    containerColor = if (selected) EmeraldContainer else PureWhiteSurface,
                                    borderColor = if (selected) EmeraldPrimary else WarmBorder,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable { weeklyPace = pace }
                                        .testTag("onboarding_pace_${pace.key}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = pace.label,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = pace.subtitle,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkMuted
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = EmeraldPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        2 -> {
                            Text(
                                text = "سطح فعالیت روزانه پایه",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "میزان تحرک معمول روزانه خود (بدون احتساب ورزش‌های جداگانه که بعداً ثبت می‌کنید) را مشخص کنید.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = InkMuted
                            )

                            ActivityLevel.entries.forEach { level ->
                                val selected = activityLevel == level
                                SoftCard(
                                    containerColor = if (selected) EmeraldContainer else PureWhiteSurface,
                                    borderColor = if (selected) EmeraldPrimary else WarmBorder,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(22.dp))
                                        .clickable { activityLevel = level }
                                        .testTag("onboarding_activity_${level.key}")
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = level.label,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
                                                )
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Surface(
                                                    color = SoftCreamVariant,
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        text = "ضریب ${PersianTextUtils.formatDecimal(level.multiplier, 2)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = InkMuted,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = level.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = InkMuted
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.CheckCircle,
                                                contentDescription = null,
                                                tint = EmeraldPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        else -> {
                            Text(
                                text = if (name.isNotBlank()) "برنامه اختصاصی $name آماده است!" else "برنامه اختصاصی شما آماده است!",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )

                            // Hero Daily Calorie Goal Card
                            CardHeroSummary(
                                dailyGoal = previewTargets.recommendedCalories,
                                bmr = previewTargets.bmr,
                                tdee = previewTargets.tdee,
                                estimatedDateKey = previewTargets.estimatedGoalDateKey,
                                isFloorClamped = previewTargets.isFloorClampedAutomatically
                            )

                            // Macros Card
                            SoftCard {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = "سهم پیشنهادی ماکرونوترینت‌ها",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        MacroChipBox(
                                            title = "پروتئین",
                                            grams = previewTargets.proteinGrams,
                                            pct = previewTargets.proteinPct,
                                            color = ProteinColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                        MacroChipBox(
                                            title = "کربوهیدرات",
                                            grams = previewTargets.carbsGrams,
                                            pct = previewTargets.carbsPct,
                                            color = CarbsColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                        MacroChipBox(
                                            title = "چربی",
                                            grams = previewTargets.fatGrams,
                                            pct = previewTargets.fatPct,
                                            color = FatColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }

                            // BMI & Water Card
                            SoftCard {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    BmiSpectrumBar(bmi = previewTargets.bmi)
                                    Surface(
                                        color = SoftCreamVariant.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = "هدف آب پیشنهادی بر اساس وزن شما: ${PersianTextUtils.formatInt(previewTargets.waterGoalGlasses)} لیوان (${PersianTextUtils.formatInt(previewTargets.waterGoalMl)} میلی‌لیتر)",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            modifier = Modifier.padding(12.dp)
                                        )
                                    }
                                }
                            }

                            // Biweekly Mandatory Weigh-In Weekday Picker
                            SoftCard(borderColor = EmeraldPrimary.copy(alpha = 0.3f)) {
                                Column(
                                    modifier = Modifier.padding(18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = "روز وزن‌کشی دوهفتگی (${JalaliCalendar.WEEKDAY_NAMES[weighInWeekday]})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldPrimary
                                    )
                                    Text(
                                        text = "هر دو هفته یک‌بار در این روز با اعلان یادآور وزن جدیدتان را ثبت می‌کنید تا نمودار پیشرفت و گزارش هوش مصنوعی دقیق باشد.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        JalaliCalendar.WEEKDAY_SHORT.forEachIndexed { idx, shortDay ->
                                            val selected = weighInWeekday == idx
                                            Surface(
                                                color = if (selected) EmeraldPrimary else SoftCreamVariant,
                                                shape = CircleShape,
                                                border = BorderStroke(1.dp, if (selected) EmeraldPrimary else WarmBorder),
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp)
                                                    .clip(CircleShape)
                                                    .clickable { weighInWeekday = idx }
                                                    .testTag("onboarding_weighin_day_$idx")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        text = shortDay,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Footer Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (step > 0) {
                    OutlinedButton(
                        onClick = { step -= 1 },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, WarmBorder),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("onboarding_prev_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("قبلی")
                    }
                }

                Button(
                    onClick = {
                        if (step < 3) {
                            step += 1
                        } else {
                            onComplete(
                                name,
                                gender,
                                age,
                                heightCm,
                                currentWeight,
                                targetWeight,
                                weeklyPace,
                                activityLevel,
                                weighInWeekday
                            )
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag(if (step < 3) "onboarding_next_button" else "onboarding_finish_button")
                ) {
                    Text(
                        text = if (step < 3) "مرحله بعد" else "شروع استفاده از کالری‌یار",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (step < 3) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                    }
                }
            }
        }
    }
}

@Composable
private fun CardHeroSummary(
    dailyGoal: Int,
    bmr: Int,
    tdee: Int,
    estimatedDateKey: String?,
    isFloorClamped: Boolean
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = EmeraldPrimary,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(EmeraldHeroStart, EmeraldHeroEnd)))
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.LocalFireDepartment,
                    contentDescription = null,
                    tint = Color(0xFFFCD34D),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "هدف کالری روزانه پیشنهادی",
                    style = MaterialTheme.typography.titleSmall,
                    color = OnBrandWhite.copy(alpha = 0.9f)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = PersianTextUtils.formatInt(dailyGoal),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.ExtraBold,
                color = OnBrandWhite
            )
            Text(
                text = "کیلوکالری در روز",
                style = MaterialTheme.typography.bodySmall,
                color = OnBrandWhite.copy(alpha = 0.85f)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OnBrandWhite.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("سوخت‌وساز پایه (BMR)", style = MaterialTheme.typography.labelSmall, color = OnBrandWhite.copy(alpha = 0.8f))
                    Text(
                        "${PersianTextUtils.formatInt(bmr)} کالری",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = OnBrandWhite
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("مصرف کل (TDEE)", style = MaterialTheme.typography.labelSmall, color = OnBrandWhite.copy(alpha = 0.8f))
                    Text(
                        "${PersianTextUtils.formatInt(tdee)} کالری",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = OnBrandWhite
                    )
                }
            }

            if (estimatedDateKey != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Surface(
                    color = Color(0xFFF59E0B).copy(alpha = 0.22f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Speed,
                            contentDescription = null,
                            tint = Color(0xFFFDE68A),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "تخمین رسیدن به وزن هدف: ${JalaliCalendar.formatFullPersianDate(estimatedDateKey)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = OnBrandWhite,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (isFloorClamped) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "برای حفظ سلامت شما، هدف پیشنهادی روی حداقل کالری ایمن روزانه تنظیم شد.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFFDE68A),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun MacroChipBox(
    title: String,
    grams: Int,
    pct: Int,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.10f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(title, style = MaterialTheme.typography.labelMedium, color = InkMuted)
            Text(
                text = "${PersianTextUtils.formatInt(grams)} گرم",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = color
            )
            Text(
                text = "${PersianTextUtils.formatInt(pct)}٪",
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted
            )
        }
    }
}
