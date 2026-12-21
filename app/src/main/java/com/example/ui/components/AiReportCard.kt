package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ProteinColor
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningCrimson
import com.example.ui.theme.WaterColor
import com.example.ui.theme.WaterContainer
import com.example.utils.BiweeklyWeighInSchedule
import com.example.utils.DietReportGenerator
import com.example.utils.JalaliCalendar
import com.example.utils.LocalAppLanguage
import com.example.utils.MovementAnalyzer
import com.example.utils.PersianTextUtils
import com.example.utils.ReportPeriod
import com.example.utils.fmtDec
import com.example.utils.fmtInt
import com.example.utils.formatLocalizedShortDate
import com.example.utils.tr
import com.example.viewmodel.KaloriYarUiState
import kotlin.math.abs
import kotlinx.coroutines.delay

/**
 * Interactive Text Report Exporter card inside AnalyticsScreen.
 * Lets the user choose 7d, 10d, or 1..6 month periods, preview the structured report,
 * copy it with one tap to paste into an AI assistant for diet diagnosis, or share as text.
 */
@Composable
fun AiDietReportCard(
    uiState: KaloriYarUiState,
    todayKey: String,
    selectedDateKey: String = uiState.selectedDateKey,
    weighInSchedule: BiweeklyWeighInSchedule? = null,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var selectedPeriod by remember { mutableStateOf(ReportPeriod.DAY_1) }
    var reportTimestamp by remember { mutableStateOf(System.currentTimeMillis()) }
    var showPreview by remember { mutableStateOf(false) }
    var justCopied by remember { mutableStateOf(false) }

    LaunchedEffect(justCopied) {
        if (justCopied) {
            delay(2200)
            justCopied = false
        }
    }

    val isSelectedToday = selectedDateKey == todayKey
    val isSelectedYesterday = remember(selectedDateKey, todayKey) {
        selectedDateKey == JalaliCalendar.addDays(todayKey, -1)
    }
    val shortSelectedDate = formatLocalizedShortDate(selectedDateKey)
    val effectiveEndDateKey = if (selectedPeriod == ReportPeriod.DAY_1) selectedDateKey else todayKey

    val singleDayChipLabelFa = when {
        isSelectedToday -> "۱ روزه (امروز)"
        isSelectedYesterday -> "۱ روزه (دیروز)"
        else -> "۱ روزه ($shortSelectedDate)"
    }
    val singleDayChipLabelEn = when {
        isSelectedToday -> "Today (1d)"
        isSelectedYesterday -> "Yesterday (1d)"
        else -> "1d ($shortSelectedDate)"
    }
    val activePeriodLabel = if (selectedPeriod == ReportPeriod.DAY_1) {
        if (lang.isEnglish) singleDayChipLabelEn else singleDayChipLabelFa
    } else {
        if (lang.isEnglish) {
            when (selectedPeriod) {
                ReportPeriod.DAY_1 -> singleDayChipLabelEn
                ReportPeriod.DAYS_7 -> "7d"
                ReportPeriod.DAYS_10 -> "10d"
                ReportPeriod.MONTH_1 -> "1 mo"
                ReportPeriod.MONTH_2 -> "2 mo"
                ReportPeriod.MONTH_3 -> "3 mo"
                ReportPeriod.MONTH_4 -> "4 mo"
                ReportPeriod.MONTH_5 -> "5 mo"
                ReportPeriod.MONTH_6 -> "6 mo"
            }
        } else selectedPeriod.shortLabel
    }

    val report = remember(
        uiState.profile,
        uiState.targets,
        uiState.allFoods,
        uiState.allFoodLogs,
        uiState.allActivityLogs,
        uiState.allWaterLogs,
        uiState.weightEntries,
        weighInSchedule,
        selectedPeriod,
        effectiveEndDateKey,
        todayKey,
        reportTimestamp
    ) {
        DietReportGenerator.generate(
            uiState = uiState,
            period = selectedPeriod,
            endDateKey = effectiveEndDateKey,
            weighInSchedule = weighInSchedule,
            generatedAtMillis = reportTimestamp,
            todayDateKey = todayKey
        )
    }

    SoftCard(modifier = modifier.testTag("ai_diet_report_card")) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = EmeraldContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("گزارش متنی جامع برای هوش مصنوعی", "Copyable AI Diet Report"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = tr(
                            "خوراک، ماکروها، نیاز روزانه (نمک، مواد معدنی و ویتامین‌ها)، آب، ورزش و روند وزن را کپی کنید",
                            "Copy meals, macros, daily needs (salt, minerals & vitamins), water, workouts & weight trend"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
            }

            // Period Selector Strip (1d Selected Day from Home, 7d, 10d, 1m..6m)
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(ReportPeriod.entries) { period ->
                    val selected = period == selectedPeriod
                    val periodLabel = if (period == ReportPeriod.DAY_1) {
                        if (lang.isEnglish) singleDayChipLabelEn else singleDayChipLabelFa
                    } else if (lang.isEnglish) {
                        when (period) {
                            ReportPeriod.DAY_1 -> singleDayChipLabelEn
                            ReportPeriod.DAYS_7 -> "7d"
                            ReportPeriod.DAYS_10 -> "10d"
                            ReportPeriod.MONTH_1 -> "1 mo"
                            ReportPeriod.MONTH_2 -> "2 mo"
                            ReportPeriod.MONTH_3 -> "3 mo"
                            ReportPeriod.MONTH_4 -> "4 mo"
                            ReportPeriod.MONTH_5 -> "5 mo"
                            ReportPeriod.MONTH_6 -> "6 mo"
                        }
                    } else period.shortLabel
                    Surface(
                        color = if (selected) EmeraldPrimary else SoftCreamVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = if (selected) null else BorderStroke(1.dp, WarmBorder),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                selectedPeriod = period
                                reportTimestamp = System.currentTimeMillis()
                                justCopied = false
                            }
                            .testTag("report_period_${period.days}")
                    ) {
                        Text(
                            text = periodLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 9.dp)
                        )
                    }
                }
            }

            val isSingleDay = selectedPeriod == ReportPeriod.DAY_1
            val generatedClockStr = MovementAnalyzer.formatClockTime(report.generatedAtMillis, lang)

            // Date / Live Time Range Label
            Surface(
                color = if (isSingleDay && !isSelectedToday) SaffronContainer else SoftCreamVariant,
                shape = RoundedCornerShape(12.dp),
                border = if (isSingleDay && !isSelectedToday) BorderStroke(1.dp, SaffronAccent.copy(alpha = 0.4f)) else null,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isSingleDay) {
                            when {
                                isSelectedToday -> tr(
                                    "امروز ($shortSelectedDate) • ۰۰:۰۰ تا $generatedClockStr",
                                    "Today ($shortSelectedDate) • 00:00 – $generatedClockStr"
                                )
                                isSelectedYesterday -> tr(
                                    "دیروز ($shortSelectedDate) • گزارش کامل روز",
                                    "Yesterday ($shortSelectedDate) • Full Day Report"
                                )
                                else -> tr(
                                    "روز انتخاب‌شده از خانه: $shortSelectedDate • کل روز",
                                    "Selected from Home: $shortSelectedDate • Full Day"
                                )
                            }
                        } else {
                            tr(
                                "بازه: ${formatLocalizedShortDate(report.startDateKey)} تا ${formatLocalizedShortDate(report.endDateKey)}",
                                "Range: ${formatLocalizedShortDate(report.startDateKey)} – ${formatLocalizedShortDate(report.endDateKey)}"
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (isSingleDay) {
                            val rem = report.remainingCaloriesToday
                            if (rem >= 0) {
                                tr("${fmtInt(rem)} باقیمانده", "${fmtInt(rem)} left")
                            } else {
                                tr("${fmtInt(abs(rem))} مازاد", "${fmtInt(abs(rem))} over")
                            }
                        } else {
                            tr(
                                "${fmtInt(report.loggedDaysCount)} روز ثبت‌شده",
                                "${fmtInt(report.loggedDaysCount)} logged days"
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (isSingleDay && report.remainingCaloriesToday < 0) WarningCrimson else EmeraldPrimary
                    )
                }
            }

            // Compact 4-Metric Preview Strip
            val singleDayCalLabel = when {
                isSelectedToday -> tr("کالری امروز", "Today kcal")
                isSelectedYesterday -> tr("کالری دیروز", "Yest. kcal")
                else -> tr("کالری آن روز", "Day kcal")
            }
            val singleDayProteinLabel = when {
                isSelectedToday -> tr("پروتئین امروز", "Protein")
                isSelectedYesterday -> tr("پروتئین دیروز", "Protein")
                else -> tr("پروتئین", "Protein")
            }
            val singleDayWaterLabel = when {
                isSelectedToday -> tr("آب امروز", "Water")
                isSelectedYesterday -> tr("آب دیروز", "Water")
                else -> tr("آب", "Water")
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportMiniStat(
                    label = if (isSingleDay) singleDayCalLabel else tr("میانگین کالری", "Avg kcal"),
                    value = if (isSingleDay) fmtInt(report.avgCalories) else if (report.loggedDaysCount > 0) fmtInt(report.avgCalories) else "—",
                    bg = SaffronContainer,
                    fg = SaffronAccent,
                    modifier = Modifier.weight(1f)
                )
                ReportMiniStat(
                    label = if (isSingleDay) singleDayProteinLabel else tr("پروتئین/روز", "Protein/d"),
                    value = if (isSingleDay) "${fmtDec(report.avgProteinGrams, 0)} ${tr("گ", "g")}" else if (report.loggedDaysCount > 0) "${fmtDec(report.avgProteinGrams, 0)} ${tr("گ", "g")}" else "—",
                    bg = EmeraldContainer,
                    fg = ProteinColor,
                    modifier = Modifier.weight(1f)
                )
                ReportMiniStat(
                    label = if (isSingleDay) singleDayWaterLabel else tr("آب/روز", "Water/d"),
                    value = "${fmtDec(report.avgWaterGlasses, if (isSingleDay) 0 else 1)} ${tr("لیوان", "gl")}",
                    bg = WaterContainer,
                    fg = WaterColor,
                    modifier = Modifier.weight(1f)
                )
                if (isSingleDay) {
                    val isOver = report.remainingCaloriesToday < 0
                    ReportMiniStat(
                        label = if (isOver) tr("مازاد", "Over") else tr("باقیمانده", "Left"),
                        value = fmtInt(abs(report.remainingCaloriesToday)),
                        bg = if (isOver) WarningContainer else EmeraldContainer.copy(alpha = 0.65f),
                        fg = if (isOver) WarningCrimson else EmeraldPrimary,
                        modifier = Modifier.weight(1.1f)
                    )
                } else {
                    ReportMiniStat(
                        label = tr("تغییر وزن", "Weight Δ"),
                        value = report.periodWeightChangeKg?.let {
                            if (lang.isEnglish) "${if (it >= 0) "+" else ""}${fmtDec(it, 1)} kg"
                            else PersianTextUtils.formatSignedWeightDelta(it)
                        } ?: "—",
                        bg = SoftCreamVariant,
                        fg = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1.1f)
                    )
                }
            }

            // Daily Needs Fulfillment Summary Strip inside the Comprehensive Report
            val needs = report.dailyNeedsFulfillment
            if (needs.hasData) {
                val saltHigh = needs.saltRatio > 1.0 || needs.sodiumRatio > 1.0
                Surface(
                    color = SoftCreamVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, WarmBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ai_report_daily_needs_summary")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isSingleDay) {
                                    tr("نیاز روزانه این روز", "Daily Needs (This Day)")
                                } else {
                                    tr("نیاز روزانه در این بازه", "Daily Needs (Period Avg)")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldPrimary
                            )
                            Text(
                                text = tr(
                                    "تأمین میانگین ${fmtInt(needs.avgFulfillmentPercent)}٪ • ${fmtInt(needs.metTargetCount)} از ${fmtInt(needs.totalEssentialCount)} مورد ≥۸۰٪",
                                    "Avg ${needs.avgFulfillmentPercent}% • ${needs.metTargetCount}/${needs.totalEssentialCount} met (≥80%)"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = if (saltHigh) WarningContainer else EmeraldContainer,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (saltHigh) tr("نمک بالا", "High Salt") else tr("نمک متعادل", "Salt OK"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (saltHigh) WarningCrimson else EmeraldPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            // Expandable Full Text Preview
            Surface(
                color = PureWhiteSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, WarmBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showPreview = !showPreview }
                            .padding(horizontal = 14.dp, vertical = 11.dp)
                            .testTag("toggle_report_preview_button"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (showPreview) tr("بستن پیش‌نمایش متن گزارش", "Hide Full Report Preview")
                            else tr("مشاهده متن کامل گزارش ($activePeriodLabel)", "Preview Full Report ($activePeriodLabel)"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = EmeraldPrimary
                        )
                        Icon(
                            imageVector = if (showPreview) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "باز یا بسته کردن پیش‌نمایش",
                            tint = EmeraldPrimary
                        )
                    }

                    AnimatedVisibility(visible = showPreview) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 140.dp, max = 300.dp)
                                .padding(start = 12.dp, end = 12.dp, bottom = 12.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            SelectionContainer {
                                Text(
                                    text = report.formattedText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Copy & Share Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        val now = System.currentTimeMillis()
                        reportTimestamp = now
                        val freshReport = DietReportGenerator.generate(
                            uiState = uiState,
                            period = selectedPeriod,
                            endDateKey = effectiveEndDateKey,
                            weighInSchedule = weighInSchedule,
                            generatedAtMillis = now,
                            todayDateKey = todayKey
                        )
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(
                            ClipData.newPlainText("گزارش رژیم کالری‌یار", freshReport.formattedText)
                        )
                        justCopied = true
                        onShowMessage(
                            if (lang.isEnglish) {
                                "$activePeriodLabel report copied! Paste it into your AI assistant."
                            } else {
                                "گزارش $activePeriodLabel کپی شد؛ حالا در هوش مصنوعی جای‌گذاری (Paste) کنید!"
                            }
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1.45f)
                        .testTag("copy_ai_report_button")
                ) {
                    Icon(
                        imageVector = if (justCopied) Icons.Rounded.Check else Icons.Rounded.ContentCopy,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (justCopied) tr("کپی شد!", "Copied!") else tr("کپی گزارش $activePeriodLabel", "Copy Report"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = {
                        val now = System.currentTimeMillis()
                        reportTimestamp = now
                        val freshReport = DietReportGenerator.generate(
                            uiState = uiState,
                            period = selectedPeriod,
                            endDateKey = effectiveEndDateKey,
                            weighInSchedule = weighInSchedule,
                            generatedAtMillis = now,
                            todayDateKey = todayKey
                        )
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "KaloriYar Diet Report ($activePeriodLabel)")
                            putExtra(Intent.EXTRA_TEXT, freshReport.formattedText)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Report"))
                    },
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(vertical = 13.dp, horizontal = 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("share_ai_report_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = tr("اشتراک‌گذاری", "Share"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = EmeraldPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun ReportMiniStat(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = bg,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = fg,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}
