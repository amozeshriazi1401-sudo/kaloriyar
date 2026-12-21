package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.Gender
import com.example.data.MicronutrientTotals
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.OnEmeraldContainer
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
import com.example.utils.tr
import kotlin.math.roundToInt

private val KEY_DEFAULT_KEYS = setOf(
    "salt", "calcium", "iron", "magnesium", "potassium", "sodium", "zinc",
    "vitaminA", "vitaminC", "vitaminD", "vitaminB9", "vitaminB12"
)

@Composable
fun DailyNeedsCard(
    dateKey: String,
    todayDateKey: String,
    gender: Gender,
    age: Int,
    totals: MicronutrientTotals,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var showAll by remember { mutableStateOf(false) }
    val allTargets = remember(gender, age) {
        MicronutrientHelper.dailyTargets(gender, age)
    }

    val saltTargets = remember(allTargets) { allTargets.filter { it.group == NutrientGroup.SALT } }
    val mineralTargets = remember(allTargets) { allTargets.filter { it.group == NutrientGroup.MINERAL } }
    val vitaminTargets = remember(allTargets) { allTargets.filter { it.group == NutrientGroup.VITAMIN } }

    val displayedMinerals = if (showAll) mineralTargets else mineralTargets.filter { it.key in KEY_DEFAULT_KEYS }
    val displayedVitamins = if (showAll) vitaminTargets else vitaminTargets.filter { it.key in KEY_DEFAULT_KEYS }

    val dateLabel = when (dateKey) {
        todayDateKey -> tr("امروز", "Today")
        JalaliCalendar.addDays(todayDateKey, -1) -> tr("دیروز", "Yesterday")
        else -> JalaliCalendar.formatShortPersianDate(dateKey)
    }

    SoftCard(modifier = modifier.testTag("daily_needs_card")) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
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
                            "نمک، مواد معدنی و ویتامین‌های مصرف‌شده در مقایسه با نیاز بدن",
                            "Salt, minerals & vitamins consumed vs daily target"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = EmeraldContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = OnEmeraldContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Salt (Upper Limit Section)
            saltTargets.forEach { target ->
                MicronutrientProgressRow(
                    target = target,
                    consumed = target.selector(totals),
                    isEnglish = lang.isEnglish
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
                        isEnglish = lang.isEnglish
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
                        isEnglish = lang.isEnglish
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
                        text = tr(
                            "در این تاریخ هنوز غذایی با اطلاعات ریزمغذی ثبت نشده است.",
                            "No foods with micronutrient info logged on this date."
                        ),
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
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showAll = !showAll }
                    .testTag("daily_needs_toggle_all_button")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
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
}

@Composable
private fun MicronutrientProgressRow(
    target: MicronutrientTarget,
    consumed: Double,
    isEnglish: Boolean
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
                    text = "$consumedStr / $prefix$needStr $unit",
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
    }
}
