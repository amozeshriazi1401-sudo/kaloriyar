package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.ActivityLogEntity
import com.example.data.KaloriYarRepository
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldHeroEnd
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
import com.example.utils.JalaliCalendar
import com.example.utils.LocalAppLanguage
import com.example.utils.MovementAnalyzer
import com.example.utils.MovementType
import com.example.utils.fmtDec
import com.example.utils.fmtInt
import com.example.utils.formatLocalizedFullDate
import com.example.utils.tr
import kotlin.math.roundToInt

private enum class BurnEntryCategory {
    WALKING,
    RUNNING,
    WORKOUT
}

private data class BurnTimelineItem(
    val id: String,
    val logId: Long?,
    val title: String,
    val timeLabel: String,
    val detailLabel: String,
    val calories: Int,
    val category: BurnEntryCategory,
    val sortTimestamp: Long,
    val badgeText: String
)

/**
 * Samsung Health-inspired interactive Daily Burned Calories Breakdown Dialog.
 * Opens when tapping "Calories Burned Today" on ActivityScreen or DashboardScreen,
 * showing every walking bout, running session, and workout with clock times, duration, and calories.
 */
@Composable
fun DailyBurnedBreakdownDialog(
    dateKey: String,
    activityLogs: List<ActivityLogEntity>,
    autoStepState: AutoStepState,
    weightKg: Double,
    heightCm: Double,
    onDeleteActivityLog: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val todayKey = JalaliCalendar.getTodayDateKey()
    val isViewingToday = dateKey == todayKey
    val hasDetailedAutoSessions = isViewingToday && autoStepState.sessions.isNotEmpty()

    // Build chronological Samsung Health timeline without double-counting aggregate auto-step row
    val timelineItems = buildList {
        if (hasDetailedAutoSessions) {
            autoStepState.sessions.forEachIndexed { idx, session ->
                val cals = MovementAnalyzer.calculateSessionCalories(
                    steps = session.steps,
                    durationSeconds = session.durationSeconds,
                    type = session.movementType,
                    weightKg = weightKg,
                    heightCm = heightCm
                )
                val distKm = (session.steps * MovementAnalyzer.strideMeters(heightCm, session.movementType)) / 1000.0
                val durLabel = MovementAnalyzer.formatDurationReadable(session.durationSeconds, lang)
                val timeRange = MovementAnalyzer.formatClockRange(session.startMillis, session.endMillis, lang)
                val cat = if (session.movementType.isRunning) BurnEntryCategory.RUNNING else BurnEntryCategory.WALKING
                val title = if (lang.isEnglish) {
                    "Auto ${session.movementType.labelEn}"
                } else {
                    "${session.movementType.labelFa} خودکار"
                }
                val detail = if (lang.isEnglish) {
                    "$durLabel • ${session.steps} steps • ${String.format(java.util.Locale.US, "%.1f", distKm)} km"
                } else {
                    "$durLabel • ${com.example.utils.PersianTextUtils.formatInt(session.steps)} قدم • ${com.example.utils.PersianTextUtils.formatDecimal(distKm, 1)} کیلومتر"
                }
                add(
                    BurnTimelineItem(
                        id = "auto_session_$idx",
                        logId = null,
                        title = title,
                        timeLabel = timeRange,
                        detailLabel = detail,
                        calories = cals,
                        category = cat,
                        sortTimestamp = session.endMillis,
                        badgeText = if (lang.isEnglish) "Auto Sensor" else "تشخیص خودکار"
                    )
                )
            }
        }

        activityLogs.forEach { log ->
            if (hasDetailedAutoSessions && log.activityId == KaloriYarRepository.AUTO_STEP_ACTIVITY_ID) {
                return@forEach
            }
            val cat = classifyActivityLog(log)
            val clockLabel = if (lang.isEnglish) {
                "at ${MovementAnalyzer.formatClockTime(log.timestamp, lang)}"
            } else {
                "ساعت ${MovementAnalyzer.formatClockTime(log.timestamp, lang)}"
            }
            val details = buildList {
                if (log.minutes > 0) {
                    add(
                        if (lang.isEnglish) "${log.minutes} min"
                        else "${com.example.utils.PersianTextUtils.formatInt(log.minutes)} دقیقه"
                    )
                }
                if (log.steps > 0) {
                    add(
                        if (lang.isEnglish) "${log.steps} steps"
                        else "${com.example.utils.PersianTextUtils.formatInt(log.steps)} قدم"
                    )
                }
                if (log.met > 0.0) {
                    add("MET ${if (lang.isEnglish) String.format(java.util.Locale.US, "%.1f", log.met) else com.example.utils.PersianTextUtils.formatDecimal(log.met, 1)}")
                }
            }.joinToString(" • ").ifEmpty {
                if (lang.isEnglish) "Custom activity" else "فعالیت ثبت‌شده"
            }
            val badge = when (cat) {
                BurnEntryCategory.RUNNING -> if (lang.isEnglish) "Running" else "دویدن"
                BurnEntryCategory.WALKING -> if (lang.isEnglish) "Walking" else "پیاده‌روی"
                BurnEntryCategory.WORKOUT -> if (lang.isEnglish) "Workout" else "ورزش"
            }
            add(
                BurnTimelineItem(
                    id = "log_${log.id}",
                    logId = log.id,
                    title = log.name,
                    timeLabel = clockLabel,
                    detailLabel = details,
                    calories = log.caloriesBurned,
                    category = cat,
                    sortTimestamp = log.timestamp,
                    badgeText = badge
                )
            )
        }
    }.sortedByDescending { it.sortTimestamp }

    val totalBurned = activityLogs.sumOf { it.caloriesBurned }.coerceAtLeast(
        timelineItems.sumOf { it.calories }
    )
    val totalMinutes = activityLogs.sumOf { it.minutes }.coerceAtLeast(
        if (isViewingToday) autoStepState.activeDurationMinutes else 0
    )
    val totalSteps = activityLogs.sumOf { it.steps }.coerceAtLeast(
        if (isViewingToday) autoStepState.todaySteps else 0
    )

    val walkCals = timelineItems.filter { it.category == BurnEntryCategory.WALKING }.sumOf { it.calories }
    val runCals = timelineItems.filter { it.category == BurnEntryCategory.RUNNING }.sumOf { it.calories }
    val workoutCals = timelineItems.filter { it.category == BurnEntryCategory.WORKOUT }.sumOf { it.calories }
    val categorySum = (walkCals + runCals + workoutCals).coerceAtLeast(1)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = PureWhiteSurface,
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, WarmBorder),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 22.dp)
                .widthIn(max = 540.dp)
                .testTag("daily_burned_breakdown_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("جزئیات کالری سوزانده‌شده", "Daily Activity Burn Breakdown"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = formatLocalizedFullDate(dateKey),
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("burned_breakdown_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr("بستن", "Close"),
                            tint = InkMuted
                        )
                    }
                }

                // Samsung Health Hero Total Burn Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ExerciseColor,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(ExerciseColor, EmeraldHeroEnd)))
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(OnBrandWhite.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = OnBrandWhite,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = tr("مجموع کالری سوزانده‌شده", "Total Calories Burned"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = OnBrandWhite.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = "${fmtInt(totalBurned)} ${tr("کیلوکالری", "kcal")}",
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = OnBrandWhite
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(OnBrandWhite.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            BurnHeroStat(
                                label = tr("زمان فعال", "Active Time"),
                                value = "${fmtInt(totalMinutes)} ${tr("دقیقه", "min")}"
                            )
                            BurnHeroStat(
                                label = tr("کل قدم‌ها", "Total Steps"),
                                value = fmtInt(totalSteps)
                            )
                            BurnHeroStat(
                                label = tr("تعداد فعالیت", "Sessions"),
                                value = fmtInt(timelineItems.size)
                            )
                        }
                    }
                }

                // Category Split Strip (Walking / Running / Sports)
                if (timelineItems.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CategoryBurnPill(
                            label = tr("پیاده‌روی", "Walking"),
                            calories = walkCals,
                            pct = ((walkCals * 100.0) / categorySum).roundToInt(),
                            bg = EmeraldContainer.copy(alpha = 0.7f),
                            fg = EmeraldPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        CategoryBurnPill(
                            label = tr("دویدن", "Running"),
                            calories = runCals,
                            pct = ((runCals * 100.0) / categorySum).roundToInt(),
                            bg = SaffronContainer.copy(alpha = 0.8f),
                            fg = SaffronAccent,
                            modifier = Modifier.weight(1f)
                        )
                        CategoryBurnPill(
                            label = tr("ورزش", "Workouts"),
                            calories = workoutCals,
                            pct = ((workoutCals * 100.0) / categorySum).roundToInt(),
                            bg = ExerciseContainer.copy(alpha = 0.8f),
                            fg = ExerciseColor,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                HorizontalDivider(color = WarmBorder.copy(alpha = 0.7f))

                // Activity Timeline List
                Text(
                    text = tr("فعالیت‌های انجام‌شده در طول روز", "Daily Activity Timeline"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )

                if (timelineItems.isEmpty()) {
                    Surface(
                        color = SoftCreamVariant.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsWalk,
                                contentDescription = null,
                                tint = InkMuted,
                                modifier = Modifier.size(32.dp)
                            )
                            Text(
                                text = tr(
                                    "هنوز فعالیتی در این روز ثبت نشده است.",
                                    "No activities recorded for this day yet."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = InkMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        timelineItems.forEach { item ->
                            TimelineActivityRow(
                                item = item,
                                onDelete = item.logId?.let { id -> { onDeleteActivityLog(id) } }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BurnHeroStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = OnBrandWhite
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = OnBrandWhite.copy(alpha = 0.82f)
        )
    }
}

@Composable
private fun CategoryBurnPill(
    label: String,
    calories: Int,
    pct: Int,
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
            Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted, maxLines = 1)
            Text(
                text = "${fmtInt(calories)} ${tr("کالری", "kcal")}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = fg,
                maxLines = 1
            )
            Text(
                text = "${fmtInt(pct)}${tr("٪", "%")}",
                style = MaterialTheme.typography.labelSmall,
                color = fg.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun TimelineActivityRow(
    item: BurnTimelineItem,
    onDelete: (() -> Unit)?
) {
    val (icon: ImageVector, iconBg: Color, iconTint: Color) = when (item.category) {
        BurnEntryCategory.WALKING -> Triple(Icons.Rounded.DirectionsWalk, EmeraldContainer, EmeraldPrimary)
        BurnEntryCategory.RUNNING -> Triple(Icons.Rounded.DirectionsRun, SaffronContainer, SaffronAccent)
        BurnEntryCategory.WORKOUT -> Triple(Icons.Rounded.FitnessCenter, ExerciseContainer, ExerciseColor)
    }

    Surface(
        color = SoftCreamVariant.copy(alpha = 0.55f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, WarmBorder.copy(alpha = 0.7f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Surface(
                            color = iconBg,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = item.badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = iconTint,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = InkMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = item.timeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldDark
                        )
                    }
                    Text(
                        text = item.detailLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = ExerciseContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "+${fmtInt(item.calories)}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = ExerciseColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
                if (onDelete != null) {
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
    }
}

private fun classifyActivityLog(log: ActivityLogEntity): BurnEntryCategory {
    val idLower = log.activityId.lowercase()
    val nameLower = log.name.lowercase()
    return when {
        idLower.contains("run") || nameLower.contains("دویدن") || nameLower.contains("running") ||
            nameLower.contains("jog") || (log.steps > 0 && log.met >= 7.0) -> BurnEntryCategory.RUNNING
        idLower.contains("walk") || idLower.contains("step") || nameLower.contains("پیاده‌روی") ||
            nameLower.contains("پیاده روی") || nameLower.contains("قدم") || nameLower.contains("walk") -> BurnEntryCategory.WALKING
        else -> BurnEntryCategory.WORKOUT
    }
}
