package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Gender
import com.example.data.MicronutrientTotals
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningCrimson
import com.example.utils.JalaliCalendar
import com.example.utils.LocalAppLanguage
import com.example.utils.MicronutrientHelper
import com.example.utils.MicronutrientTarget
import com.example.utils.NutrientGroup
import com.example.utils.PersianTextUtils
import com.example.utils.fmtInt
import com.example.utils.formatLocalizedShortDate
import com.example.utils.tr
import com.example.viewmodel.KaloriYarUiState
import kotlin.math.roundToInt

private val KEY_DEFAULT_KEYS = setOf(
    "salt", "calcium", "iron", "magnesium", "potassium", "sodium", "zinc",
    "vitaminA", "vitaminC", "vitaminD", "vitaminB9", "vitaminB12"
)

private enum class DailyNeedsRange(val days: Int, val labelFa: String, val labelEn: String) {
    DAY_1(1, "۱ روز", "1d"),
    DAYS_7(7, "۷ روز", "7d"),
    DAYS_10(10, "۱۰ روز", "10d"),
    MONTH_1(30, "۱ ماه", "30d")
}

@Composable
fun DailyNeedsCard(
    uiState: KaloriYarUiState,
    todayDateKey: String,
    gender: Gender,
    age: Int,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var showAll by remember { mutableStateOf(false) }
    var selectedRange by remember { mutableStateOf(DailyNeedsRange.DAY_1) }
    var activeDateKey by remember(uiState.selectedDateKey) { mutableStateOf(uiState.selectedDateKey) }
    var showDatePicker by remember { mutableStateOf(false) }

    val allTargets = remember(gender, age) {
        MicronutrientHelper.dailyTargets(gender, age)
    }

    val saltTargets = remember(allTargets) { allTargets.filter { it.group == NutrientGroup.SALT } }
    val mineralTargets = remember(allTargets) { allTargets.filter { it.group == NutrientGroup.MINERAL } }
    val vitaminTargets = remember(allTargets) { allTargets.filter { it.group == NutrientGroup.VITAMIN } }

    val displayedMinerals = if (showAll) mineralTargets else mineralTargets.filter { it.key in KEY_DEFAULT_KEYS }
    val displayedVitamins = if (showAll) vitaminTargets else vitaminTargets.filter { it.key in KEY_DEFAULT_KEYS }

    val isMultiDay = selectedRange != DailyNeedsRange.DAY_1

    val rangeData = remember(
        uiState.allFoodLogs,
        uiState.allFoods,
        activeDateKey,
        selectedRange
    ) {
        val dateKeys = JalaliCalendar.getLastNDaysKeys(selectedRange.days, activeDateKey)
        val summaries = dateKeys.map { uiState.summaryForDate(it) }
        val loggedDays = if (selectedRange == DailyNeedsRange.DAY_1) {
            summaries
        } else {
            summaries.filter { it.consumedCalories > 0 }
        }
        val dayTotals = if (selectedRange == DailyNeedsRange.DAY_1) {
            listOf(summaries.first().micronutrients)
        } else {
            loggedDays.map { it.micronutrients }
        }
        val effectiveTotals = when {
            selectedRange == DailyNeedsRange.DAY_1 -> summaries.first().micronutrients
            loggedDays.isNotEmpty() -> {
                val sum = loggedDays.fold(MicronutrientTotals()) { acc, d -> acc + d.micronutrients }
                sum / loggedDays.size.toDouble()
            }
            else -> MicronutrientTotals()
        }
        Triple(
            dateKeys.first(),
            if (selectedRange == DailyNeedsRange.DAY_1) (if (summaries.first().consumedCalories > 0) 1 else 0) else loggedDays.size,
            Pair(effectiveTotals, dayTotals)
        )
    }

    val startDateKey = rangeData.first
    val loggedDaysCount = rangeData.second
    val totals = rangeData.third.first
    val dayTotalsList = rangeData.third.second

    val fulfillment = remember(totals, gender, age) {
        MicronutrientHelper.summarizeFulfillment(totals, gender, age)
    }

    val shortActiveDate = formatLocalizedShortDate(activeDateKey)
    val shortStartDate = formatLocalizedShortDate(startDateKey)
    val activeDayTitle = when (activeDateKey) {
        todayDateKey -> tr("امروز • $shortActiveDate", "Today • $shortActiveDate")
        JalaliCalendar.addDays(todayDateKey, -1) -> tr("دیروز • $shortActiveDate", "Yesterday • $shortActiveDate")
        else -> if (lang.isEnglish) shortActiveDate else JalaliCalendar.formatFullPersianDate(activeDateKey)
    }
    val dateBarTitle = if (isMultiDay) {
        tr("$shortStartDate تا $shortActiveDate", "$shortStartDate – $shortActiveDate")
    } else {
        activeDayTitle
    }
    val dateBarSubtitle = if (isMultiDay) {
        if (loggedDaysCount > 0) {
            tr(
                "میانگین روزانه از ${fmtInt(loggedDaysCount)} روز ثبت‌شده",
                "Daily avg across $loggedDaysCount logged days"
            )
        } else {
            tr("در این بازه غذایی ثبت نشده است", "No foods logged in this range")
        }
    } else {
        tr("برای انتخاب روز خاص روی تقویم بزنید", "Tap to pick any date")
    }

    SoftCard(modifier = modifier.testTag("daily_needs_card")) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("نیاز روزانه", "Daily Needs"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = EmeraldPrimary
                    )
                    Text(
                        text = tr(
                            "نمک، مواد معدنی و ویتامین‌ها در مقایسه با نیاز بدن",
                            "Salt, minerals & vitamins vs daily body target"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
                if (activeDateKey != todayDateKey) {
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { activeDateKey = todayDateKey }
                            .testTag("daily_needs_today_button")
                    ) {
                        Text(
                            text = tr("امروز", "Today"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = OnEmeraldContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            // Period Selector (1 day / 7d / 10d / 30d)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DailyNeedsRange.entries.forEach { range ->
                    val selected = range == selectedRange
                    Surface(
                        color = if (selected) EmeraldPrimary else SoftCreamVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = if (selected) null else BorderStroke(1.dp, WarmBorder),
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { selectedRange = range }
                            .testTag("daily_needs_range_${range.days}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = if (lang.isEnglish) range.labelEn else range.labelFa,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Date Navigation & Jalali Calendar Picker Bar
            Surface(
                color = SoftCreamVariant,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, WarmBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = {
                            val step = if (isMultiDay) -selectedRange.days else -1
                            activeDateKey = JalaliCalendar.addDays(activeDateKey, step)
                        },
                        modifier = Modifier.testTag("daily_needs_prev_day")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = if (isMultiDay) tr("بازه قبل", "Previous range") else tr("روز قبل", "Previous day"),
                            tint = EmeraldPrimary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showDatePicker = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .testTag("daily_needs_date_picker_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = tr("انتخاب تاریخ از تقویم", "Open calendar"),
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = dateBarTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = dateBarSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            val step = if (isMultiDay) selectedRange.days else 1
                            val next = JalaliCalendar.addDays(activeDateKey, step)
                            activeDateKey = if (next > todayDateKey) todayDateKey else next
                        },
                        enabled = activeDateKey < todayDateKey,
                        modifier = Modifier.testTag("daily_needs_next_day")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = if (isMultiDay) tr("بازه بعد", "Next range") else tr("روز بعد", "Next day"),
                            tint = if (activeDateKey < todayDateKey) EmeraldPrimary else InkMuted
                        )
                    }
                }
            }

            // Overall Fulfillment Summary Strip
            if (fulfillment.hasData) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = tr("تأمین میانگین", "Avg Coverage"),
                                style = MaterialTheme.typography.labelSmall,
                                color = OnEmeraldContainer,
                                maxLines = 1
                            )
                            Text(
                                text = "${fmtInt(fulfillment.avgFulfillmentPercent)}${tr("٪", "%")}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = EmeraldPrimary
                            )
                        }
                    }
                    Surface(
                        color = SaffronContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = tr("تأمین مناسب (≥۸۰٪)", "Met (≥80%)"),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                                maxLines = 1
                            )
                            Text(
                                text = tr(
                                    "${fmtInt(fulfillment.metTargetCount)} از ${fmtInt(fulfillment.totalEssentialCount)}",
                                    "${fulfillment.metTargetCount}/${fulfillment.totalEssentialCount}"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = SaffronAccent
                            )
                        }
                    }
                    val saltHigh = fulfillment.saltRatio > 1.0 || fulfillment.sodiumRatio > 1.0
                    Surface(
                        color = if (saltHigh) WarningContainer else PureWhiteSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (saltHigh) WarningCrimson else WarmBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = tr("نمک و سدیم", "Salt/Na"),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                                maxLines = 1
                            )
                            Text(
                                text = if (saltHigh) tr("بالا", "High") else tr("متعادل", "OK"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (saltHigh) WarningCrimson else EmeraldPrimary
                            )
                        }
                    }
                }
            }

            // Salt (Upper Limit Section)
            saltTargets.forEach { target ->
                MicronutrientProgressRow(
                    target = target,
                    consumed = target.selector(totals),
                    isEnglish = lang.isEnglish,
                    isMultiDay = isMultiDay,
                    dayTotalsList = dayTotalsList
                )
            }

            HorizontalDivider(color = WarmBorder)

            // Minerals Section
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Science,
                    contentDescription = null,
                    tint = SaffronAccent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = tr("مواد معدنی", "Minerals"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr("(${fmtInt(mineralTargets.size)} مورد)", "(${mineralTargets.size})"),
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                displayedMinerals.forEach { target ->
                    MicronutrientProgressRow(
                        target = target,
                        consumed = target.selector(totals),
                        isEnglish = lang.isEnglish,
                        isMultiDay = isMultiDay,
                        dayTotalsList = dayTotalsList
                    )
                }
            }

            HorizontalDivider(color = WarmBorder)

            // Vitamins Section
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Spa,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = tr("ویتامین‌ها", "Vitamins"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = tr("(${fmtInt(vitaminTargets.size)} مورد)", "(${vitaminTargets.size})"),
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                displayedVitamins.forEach { target ->
                    MicronutrientProgressRow(
                        target = target,
                        consumed = target.selector(totals),
                        isEnglish = lang.isEnglish,
                        isMultiDay = isMultiDay,
                        dayTotalsList = dayTotalsList
                    )
                }
            }

            AnimatedVisibility(visible = !totals.hasAnyMicronutrients() && totals.saltG <= 0.0) {
                Surface(
                    color = SoftCreamVariant,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isMultiDay) {
                            tr(
                                "در این بازه زمانی هنوز غذایی با اطلاعات ریزمغذی ثبت نشده است.",
                                "No foods with micronutrient info logged in this range."
                            )
                        } else {
                            tr(
                                "در این تاریخ هنوز غذایی با اطلاعات ریزمغذی ثبت نشده است.",
                                "No foods with micronutrient info logged on this date."
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // Expand / Collapse all 25 items
            Surface(
                color = SoftCreamVariant,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, WarmBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showAll = !showAll }
                    .testTag("daily_needs_toggle_all_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showAll) {
                            tr("نمایش خلاصه", "Show Summary")
                        } else {
                            tr("نمایش کامل نمک، ۱۱ ماده معدنی و ۱۳ ویتامین", "Show All 11 Minerals & 13 Vitamins")
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = if (showAll) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (showDatePicker) {
        JalaliDatePickerDialog(
            initialDateKey = activeDateKey,
            onDismiss = { showDatePicker = false },
            onDateSelected = { pickedKey ->
                activeDateKey = pickedKey
                showDatePicker = false
            }
        )
    }
}

@Composable
private fun MicronutrientProgressRow(
    target: MicronutrientTarget,
    consumed: Double,
    isEnglish: Boolean,
    isMultiDay: Boolean,
    dayTotalsList: List<MicronutrientTotals>
) {
    val ratio = if (target.dailyNeed > 0.0) (consumed / target.dailyNeed) else 0.0
    val pct = (ratio * 100.0).roundToInt()
    val progress = ratio.toFloat().coerceIn(0f, 1f)

    val barColor: Color
    val badgeBg: Color
    val badgeText: Color
    when {
        target.isUpperLimit && ratio > 1.0 -> {
            barColor = WarningCrimson
            badgeBg = WarningContainer
            badgeText = WarningCrimson
        }
        target.isUpperLimit && ratio >= 0.75 -> {
            barColor = CautionAmber
            badgeBg = SaffronContainer
            badgeText = SaffronAccent
        }
        target.group == NutrientGroup.MINERAL -> {
            barColor = SaffronAccent
            badgeBg = SaffronContainer
            badgeText = SaffronAccent
        }
        else -> {
            barColor = EmeraldPrimary
            badgeBg = EmeraldContainer
            badgeText = OnEmeraldContainer
        }
    }

    val label = if (isEnglish) target.labelEn else target.labelFa
    val unit = if (isEnglish) target.unitEn else target.unitFa
    val consumedStr = if (isEnglish) {
        String.format(java.util.Locale.US, "%.${target.decimals}f", consumed)
    } else {
        PersianTextUtils.formatDecimal(consumed, target.decimals)
    }
    val needStr = if (isEnglish) {
        String.format(java.util.Locale.US, "%.${if (target.dailyNeed % 1.0 == 0.0) 0 else target.decimals}f", target.dailyNeed)
    } else {
        PersianTextUtils.formatDecimal(target.dailyNeed, if (target.dailyNeed % 1.0 == 0.0) 0 else target.decimals)
    }
    val prefix = if (target.isUpperLimit) tr("حداکثر ", "max ") else ""
    val avgPrefix = if (isMultiDay) tr("میانگین ", "avg ") else ""

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (target.isUpperLimit && ratio > 1.0) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = WarningCrimson,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "$avgPrefix$consumedStr / $prefix$needStr $unit",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                    fontWeight = FontWeight.SemiBold
                )
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${fmtInt(pct)}${tr("٪", "%")}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeText,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(8.dp)),
            color = barColor,
            trackColor = SoftCreamVariant,
            strokeCap = StrokeCap.Round
        )
        if (isMultiDay && dayTotalsList.isNotEmpty()) {
            val totalDays = dayTotalsList.size
            val caption = if (target.isUpperLimit) {
                val overDays = dayTotalsList.count { t ->
                    target.dailyNeed > 0.0 && (target.selector(t) / target.dailyNeed) > 1.0
                }
                if (overDays > 0) {
                    tr("بالاتر از سقف مجاز در ${fmtInt(overDays)} از ${fmtInt(totalDays)} روز", "Over limit on $overDays/$totalDays days")
                } else {
                    tr("در محدوده مجاز در همه ${fmtInt(totalDays)} روز", "Within limit on all $totalDays days")
                }
            } else {
                val metDays = dayTotalsList.count { t ->
                    target.dailyNeed > 0.0 && (target.selector(t) / target.dailyNeed) >= 0.80
                }
                tr("تأمین‌شده (≥۸۰٪) در ${fmtInt(metDays)} از ${fmtInt(totalDays)} روز", "Met (≥80%) on $metDays/$totalDays days")
            }
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = if (target.isUpperLimit && dayTotalsList.any { target.dailyNeed > 0.0 && (target.selector(it) / target.dailyNeed) > 1.0 }) WarningCrimson else InkMuted
            )
        }
    }
}
