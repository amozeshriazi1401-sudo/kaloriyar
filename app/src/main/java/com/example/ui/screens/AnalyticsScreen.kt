package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.AiDietReportCard
import com.example.ui.components.BmiSpectrumBar
import com.example.ui.components.CalorieBarPoint
import com.example.ui.components.CalorieHistoryBarChart
import com.example.ui.components.JalaliDatePickerDialog
import com.example.ui.components.PersianNumericField
import com.example.ui.components.SectionTitle
import com.example.ui.components.SoftCard
import com.example.ui.components.WeeklyReportCard
import com.example.ui.components.WeightTrendLineChart
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CautionContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningCrimson
import com.example.utils.ForecastStatus
import com.example.utils.JalaliCalendar
import com.example.utils.PersianTextUtils
import com.example.utils.WeeklyReportAnalyzer
import com.example.utils.WeightForecaster
import com.example.utils.fmtDec
import com.example.utils.fmtInt
import com.example.utils.tr
import com.example.viewmodel.KaloriYarUiState
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun AnalyticsScreen(
    uiState: KaloriYarUiState,
    onLogWeight: (String, Double, String) -> Unit,
    onDeleteWeight: (Long) -> Unit,
    onOpenDateInDashboard: (String) -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    val todayKey = remember { JalaliCalendar.getTodayDateKey() }
    val todayJalali = remember(todayKey) { JalaliCalendar.dateKeyToJalali(todayKey) }

    var calYear by remember { mutableIntStateOf(todayJalali.year) }
    var calMonth by remember { mutableIntStateOf(todayJalali.month) }
    var inspectedDateKey by remember { mutableStateOf(todayKey) }
    var chartRangeDays by remember { mutableIntStateOf(7) }
    var showAddWeightDialog by remember { mutableStateOf(false) }

    val profile = uiState.profile
    val currentWeight = profile?.currentWeightKg ?: 70.0
    val startWeight = profile?.startWeightKg ?: currentWeight
    val targetWeight = profile?.targetWeightKg ?: currentWeight

    val barPoints = remember(uiState.allFoodLogs, uiState.allActivityLogs, uiState.targets, chartRangeDays) {
        JalaliCalendar.getLastNDaysKeys(chartRangeDays, todayKey).map { dateKey ->
            val daySummary = uiState.summaryForDate(dateKey)
            CalorieBarPoint(
                dateKey = dateKey,
                consumedCalories = daySummary.consumedCalories,
                goalCalories = daySummary.effectiveGoalCalories
            )
        }
    }

    val inspectedSummary = uiState.summaryForDate(inspectedDateKey)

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
                    text = tr("تاریخچه، تقویم و نمودار روندها", "History, Reports & Trends"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = EmeraldPrimary
                )
            }

            // 0. Weekly 7-Day Adherence & Motivational Report
            item {
                val weeklyReport = remember(uiState.allFoodLogs, uiState.allActivityLogs, uiState.targets, todayKey) {
                    val last7Summaries = JalaliCalendar.getLastNDaysKeys(7, todayKey).map { uiState.summaryForDate(it) }
                    WeeklyReportAnalyzer.analyze(last7Summaries, uiState.targets.effectiveBaseCalories)
                }
                WeeklyReportCard(report = weeklyReport)
            }

            // 0.5 Comprehensive Copyable AI Diet Analysis Report (7d, 10d, 1m..6m)
            item {
                AiDietReportCard(
                    uiState = uiState,
                    todayKey = todayKey,
                    onShowMessage = onShowMessage
                )
            }

            // 1. Weight Tracker & Interactive Line Chart with 7-Day Forecast
            item {
                val sortedWeights = remember(uiState.weightEntries) {
                    uiState.weightEntries.sortedBy { it.dateKey }
                }
                val weightForecast = remember(sortedWeights, targetWeight) {
                    WeightForecaster.forecast(sortedWeights, targetWeight)
                }
                val firstWeight = sortedWeights.firstOrNull()?.weightKg ?: startWeight
                val latestWeight = sortedWeights.lastOrNull()?.weightKg ?: currentWeight
                val deltaFromStart = latestWeight - firstWeight

                val totalGoalDistance = abs(targetWeight - firstWeight)
                val achievedDistance = if (targetWeight < firstWeight) {
                    (firstWeight - latestWeight).coerceAtLeast(0.0)
                } else if (targetWeight > firstWeight) {
                    (latestWeight - firstWeight).coerceAtLeast(0.0)
                } else {
                    0.0
                }
                val progressPct = if (totalGoalDistance < 0.1) 100
                else ((achievedDistance / totalGoalDistance) * 100.0).roundToInt().coerceIn(0, 100)

                SoftCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        SectionTitle(
                            title = tr("ردیاب وزن و پیش‌بینی هدف", "Weight Tracker & Forecast"),
                            subtitle = tr("نمودار تغییرات وزن و پیش‌بینی بر اساس نرخ ۷ روز اخیر", "Weight chart & 7-day trend arrival forecast"),
                            trailing = {
                                Button(
                                    onClick = { showAddWeightDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                    modifier = Modifier.testTag("analytics_add_weight_button")
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(tr("ثبت وزن", "Log Weight"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        )

                        // Interactive Weight Line Chart + 7-Day Trend Forecast Overlay
                        WeightTrendLineChart(
                            entries = sortedWeights,
                            targetWeightKg = targetWeight,
                            forecast = weightForecast
                        )

                        // Weight Stats Summary Pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WeightStatChip(
                                title = tr("وزن فعلی", "Current"),
                                value = "${fmtDec(latestWeight, 1)} ${tr("ک‌گ", "kg")}",
                                bgColor = EmeraldContainer,
                                textColor = EmeraldPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            WeightStatChip(
                                title = tr("تغییر کل", "Total Δ"),
                                value = tr(
                                    PersianTextUtils.formatSignedWeightDelta(deltaFromStart),
                                    "${if (deltaFromStart >= 0) "+" else ""}${fmtDec(deltaFromStart, 1)} kg"
                                ),
                                bgColor = SoftCreamVariant,
                                textColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1.2f)
                            )
                            WeightStatChip(
                                title = tr("پیشرفت", "Progress"),
                                value = "${fmtInt(progressPct)}${tr("٪", "%")}",
                                bgColor = SaffronContainer,
                                textColor = SaffronAccent,
                                modifier = Modifier.weight(0.9f)
                            )
                        }

                        // Goal Progress Bar
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "پیشرفت تا وزن هدف (${PersianTextUtils.formatDecimal(targetWeight, 1)} ک‌گ)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                                val preferredEstKey = if (weightForecast.status == ForecastStatus.ON_TRACK && !weightForecast.isHorizonCapped) {
                                    weightForecast.estimatedArrivalDateKey
                                } else {
                                    uiState.targets.estimatedGoalDateKey
                                }
                                preferredEstKey?.let { estKey ->
                                    Text(
                                        text = "تخمین: ${JalaliCalendar.formatShortPersianDate(estKey)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            LinearProgressIndicator(
                                progress = { progressPct / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                color = EmeraldPrimary,
                                trackColor = SoftCreamVariant,
                                strokeCap = StrokeCap.Round
                            )
                        }

                        HorizontalDivider(color = WarmBorder.copy(alpha = 0.7f))

                        // BMI Visual Spectrum
                        BmiSpectrumBar(bmi = uiState.targets.bmi)

                        // Recent Weight History Log
                        if (sortedWeights.isNotEmpty()) {
                            HorizontalDivider(color = WarmBorder.copy(alpha = 0.7f))
                            Text(
                                text = "آخرین وزن‌های ثبت‌شده",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            sortedWeights.asReversed().take(5).forEach { entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.MonitorWeight,
                                            contentDescription = null,
                                            tint = EmeraldPrimary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "${PersianTextUtils.formatDecimal(entry.weightKg, 1)} کیلوگرم",
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = JalaliCalendar.formatFullPersianDate(entry.dateKey) +
                                                    if (entry.note.isNotBlank()) " • ${entry.note}" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkMuted
                                            )
                                        }
                                    }
                                    if (sortedWeights.size > 1) {
                                        IconButton(onClick = { onDeleteWeight(entry.id) }) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "حذف رکورد وزن",
                                                tint = WarningCrimson.copy(alpha = 0.8f),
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

            // 2. Calorie Consumption Bar Chart (7 Days / 30 Days)
            item {
                SoftCard {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionTitle(
                            title = tr("نمودار کالری مصرفی", "Calorie History Chart"),
                            subtitle = tr("مقایسه مصرف روزانه با خط هدف", "Daily intake vs calorie target"),
                            trailing = {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    RangeChip(
                                        label = tr("۷ روز", "7d"),
                                        selected = chartRangeDays == 7,
                                        onClick = { chartRangeDays = 7 }
                                    )
                                    RangeChip(
                                        label = tr("۳۰ روز", "30d"),
                                        selected = chartRangeDays == 30,
                                        onClick = { chartRangeDays = 30 }
                                    )
                                }
                            }
                        )

                        CalorieHistoryBarChart(
                            points = barPoints,
                            dailyGoal = uiState.targets.effectiveBaseCalories
                        )
                    }
                }
            }

            // 3. Interactive Monthly Jalali Calendar
            item {
                val daysInMonth = JalaliCalendar.getJalaliMonthLength(calYear, calMonth)
                val firstDayKey = JalaliCalendar.jalaliToDateKey(calYear, calMonth, 1)
                val startOffset = JalaliCalendar.getPersianWeekdayIndex(firstDayKey)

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
                            IconButton(onClick = {
                                if (calMonth == 1) {
                                    calYear -= 1
                                    calMonth = 12
                                } else {
                                    calMonth -= 1
                                }
                            }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "ماه قبل")
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "تقویم شمسی عملکرد",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                                Text(
                                    text = JalaliCalendar.formatMonthYear(calYear, calMonth),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            IconButton(onClick = {
                                if (calMonth == 12) {
                                    calYear += 1
                                    calMonth = 1
                                } else {
                                    calMonth += 1
                                }
                            }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "ماه بعد")
                            }
                        }

                        // Weekday headers
                        Row(modifier = Modifier.fillMaxWidth()) {
                            JalaliCalendar.WEEKDAY_SHORT.forEach { d ->
                                Text(
                                    text = d,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = InkMuted
                                )
                            }
                        }

                        // Calendar Grid
                        val totalCells = startOffset + daysInMonth
                        val rows = (totalCells + 6) / 7
                        for (r in 0 until rows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                for (c in 0 until 7) {
                                    val cellIdx = r * 7 + c
                                    val dayNum = cellIdx - startOffset + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val cellKey = JalaliCalendar.jalaliToDateKey(calYear, calMonth, dayNum)
                                        val daySum = uiState.summaryForDate(cellKey)
                                        val hasLogs = daySum.consumedCalories > 0
                                        val statusBg = when {
                                            !hasLogs -> SoftCreamVariant.copy(alpha = 0.45f)
                                            daySum.consumedCalories > daySum.effectiveGoalCalories * 1.05 -> WarningContainer
                                            daySum.consumedCalories >= daySum.effectiveGoalCalories * 0.90 -> CautionContainer
                                            else -> SuccessContainer
                                        }
                                        val statusText = when {
                                            !hasLogs -> MaterialTheme.colorScheme.onSurface
                                            daySum.consumedCalories > daySum.effectiveGoalCalories * 1.05 -> WarningCrimson
                                            daySum.consumedCalories >= daySum.effectiveGoalCalories * 0.90 -> SaffronAccent
                                            else -> SuccessGreen
                                        }
                                        val isInspected = cellKey == inspectedDateKey

                                        Surface(
                                            color = statusBg,
                                            shape = RoundedCornerShape(10.dp),
                                            border = if (isInspected) BorderStroke(2.dp, EmeraldPrimary) else null,
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable { inspectedDateKey = cellKey }
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = PersianTextUtils.formatInt(dayNum),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = if (hasLogs || isInspected) FontWeight.Bold else FontWeight.Normal,
                                                    color = statusText
                                                )
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        // Color Legend
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            LegendDot("در محدوده هدف", SuccessGreen)
                            LegendDot("نزدیک به سقف", CautionAmber)
                            LegendDot("بالاتر از هدف", WarningCrimson)
                        }

                        HorizontalDivider(color = WarmBorder.copy(alpha = 0.7f))

                        // Selected Calendar Day Breakdown
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "جزئیات ${JalaliCalendar.formatFullPersianDate(inspectedDateKey)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = { onOpenDateInDashboard(inspectedDateKey) }) {
                                    Text("ویرایش در داشبورد", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                                }
                            }

                            if (inspectedSummary.foodLogs.isEmpty() && inspectedSummary.activityLogs.isEmpty()) {
                                Text(
                                    text = "در این تاریخ وعده غذایی یا ورزشی ثبت نشده است.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            } else {
                                Surface(
                                    color = SoftCreamVariant.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceAround
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("مصرفی", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                            Text(
                                                "${PersianTextUtils.formatInt(inspectedSummary.consumedCalories)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("ورزش", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                            Text(
                                                "${PersianTextUtils.formatInt(inspectedSummary.burnedCalories)}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = EmeraldPrimary
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("آب", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                            Text(
                                                "${PersianTextUtils.formatInt(inspectedSummary.waterGlasses)} لیوان",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                inspectedSummary.foodLogs.forEach { log ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("• ${log.foodName}", style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "${PersianTextUtils.formatInt(log.calories)} کالری",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = SaffronAccent
                                        )
                                    }
                                }
                                inspectedSummary.activityLogs.forEach { act ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("🏃 ${act.name}", style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "+${PersianTextUtils.formatInt(act.caloriesBurned)} کالری",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldPrimary
                                        )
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

    if (showAddWeightDialog) {
        AddWeightDialog(
            initialWeight = currentWeight,
            initialDateKey = todayKey,
            onDismiss = { showAddWeightDialog = false },
            onSave = { dateKey, weight, note ->
                onLogWeight(dateKey, weight, note)
                showAddWeightDialog = false
            }
        )
    }
}

@Composable
private fun WeightStatChip(
    title: String,
    value: String,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = InkMuted)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = textColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun RangeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) EmeraldPrimary else SoftCreamVariant,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = if (selected) PureWhiteSurface else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        )
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
    }
}

@Composable
private fun AddWeightDialog(
    initialWeight: Double,
    initialDateKey: String,
    onDismiss: () -> Unit,
    onSave: (String, Double, String) -> Unit
) {
    var weightText by remember { mutableStateOf(initialWeight.toString().removeSuffix(".0")) }
    var selectedDateKey by remember { mutableStateOf(initialDateKey) }
    var note by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhiteSurface,
        shape = RoundedCornerShape(22.dp),
        title = { Text("ثبت وزن جدید", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    color = SoftCreamVariant,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { showDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("تاریخ شمسی", style = MaterialTheme.typography.labelSmall, color = InkMuted)
                            Text(
                                text = JalaliCalendar.formatFullPersianDate(selectedDateKey),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = "تغییر تاریخ", tint = EmeraldPrimary)
                    }
                }

                PersianNumericField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = "وزن جدید",
                    suffix = "کیلوگرم",
                    allowDecimal = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weight_dialog_input")
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("یادداشت (اختیاری)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val w = PersianTextUtils.parseDoubleOrNull(weightText)
                    if (w != null && w in 25.0..300.0) {
                        onSave(selectedDateKey, w, note)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("weight_dialog_save_button")
            ) {
                Text("ذخیره وزن")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = InkMuted) }
        }
    )

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialDateKey = selectedDateKey,
            onDismiss = { showDatePicker = false },
            onDateSelected = { picked ->
                selectedDateKey = picked
                showDatePicker = false
            }
        )
    }
}
