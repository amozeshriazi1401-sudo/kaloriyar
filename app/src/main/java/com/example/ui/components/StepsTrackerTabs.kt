package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Sensors
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDark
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
import com.example.utils.AutoStepState
import com.example.utils.LocalAppLanguage
import com.example.utils.MovementAnalysis
import com.example.utils.MovementAnalyzer
import com.example.utils.MovementType
import com.example.utils.PersianTextUtils
import com.example.utils.fmtDec
import com.example.utils.fmtInt
import com.example.utils.tr

/**
 * Tab 1 ("قدم‌های طی‌شده"): Full Samsung Health-style hardware step counter card showing:
 * - Total auto-counted steps
 * - Exact active duration (walking + running time)
 * - Calories burned & estimated distance
 * - Automatic Walk vs Run detection breakdown & timed movement sessions
 */
@Composable
fun TrackedStepsOverviewCard(
    autoStepState: AutoStepState,
    weightKg: Double,
    heightCm: Double,
    onRequestPermission: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onOpenBreakdown: () -> Unit,
    onSwitchToManualTab: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val dailyGoalSteps = 8000
    val autoKcal = MovementAnalyzer.calculateAutoStepsTotalCalories(
        walkingSteps = autoStepState.walkingSteps,
        walkingDurationSeconds = autoStepState.walkingDurationSeconds,
        runningSteps = autoStepState.runningSteps,
        runningDurationSeconds = autoStepState.runningDurationSeconds,
        weightKg = weightKg,
        heightCm = heightCm
    )
    val distanceKm = MovementAnalyzer.estimateDistanceKm(
        walkingSteps = autoStepState.walkingSteps,
        runningSteps = autoStepState.runningSteps,
        heightCm = heightCm
    )
    val durationText = MovementAnalyzer.formatDurationReadable(
        totalSeconds = if (autoStepState.activeDurationSeconds > 0) autoStepState.activeDurationSeconds
        else autoStepState.activeDurationMinutes * 60,
        lang = lang
    )
    val progress = (autoStepState.todaySteps.toFloat() / dailyGoalSteps.toFloat()).coerceIn(0f, 1f)

    SoftCard(
        borderColor = EmeraldPrimary.copy(alpha = 0.3f),
        modifier = modifier.testTag("auto_step_counter_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Sensor Header + Toggle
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
                            text = tr("قدم‌های طی‌شده خودکار", "Auto-Tracked Steps"),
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
                                    "Activity recognition permission required for auto tracking"
                                )
                                autoStepState.isEnabled && autoStepState.isListening -> tr(
                                    "فعال • تشخیص خودکار پیاده‌روی و دویدن",
                                    "Active • Auto Walk vs Run detection"
                                )
                                else -> tr("موقتاً متوقف شده", "Paused")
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
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = InkMuted, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = tr(
                                        "این دستگاه سنسور سخت‌افزاری قدم‌شمار ندارد. می‌توانید قدم‌ها یا مسافت و زمان خود را در تب «ثبت دستی قدم‌ها» ثبت کنید تا برنامه نوع فعالیت (پیاده‌روی یا دویدن) را تشخیص دهد.",
                                        "This device lacks a hardware step sensor. Use the 'Manual Steps' tab to log steps or distance + duration with automatic Walk/Run detection."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = InkMuted
                                )
                            }
                            OutlinedButton(
                                onClick = onSwitchToManualTab,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.2.dp, EmeraldPrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = tr("رفتن به ثبت دستی قدم‌ها و مسافت", "Go to Manual Steps & Distance"),
                                    color = EmeraldPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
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
                            .height(50.dp)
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
                    // Main Steps Progress Box
                    Surface(
                        color = EmeraldContainer.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Bottom
                            ) {
                                Column {
                                    Text(
                                        text = tr("تعداد قدم‌های امروز", "Today's Steps"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted
                                    )
                                    Text(
                                        text = "${fmtInt(autoStepState.todaySteps)} ${tr("قدم", "steps")}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = EmeraldDark
                                    )
                                }
                                Surface(
                                    color = if (autoStepState.currentMovementType.isRunning) SaffronContainer else PureWhiteSurface,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (autoStepState.currentMovementType.isRunning) Icons.Rounded.DirectionsRun else Icons.Rounded.DirectionsWalk,
                                            contentDescription = null,
                                            tint = if (autoStepState.currentMovementType.isRunning) SaffronAccent else EmeraldPrimary,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = autoStepState.currentMovementType.label(lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (autoStepState.currentMovementType.isRunning) SaffronAccent else EmeraldPrimary
                                        )
                                    }
                                }
                            }

                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(9.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                                color = EmeraldPrimary,
                                trackColor = PureWhiteSurface,
                                strokeCap = StrokeCap.Round
                            )

                            // 3 Key Metrics: Duration, Calories Burned, Distance
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AutoMetricTile(
                                    icon = Icons.Rounded.Schedule,
                                    label = tr("مدت زمان طی‌شده", "Active Time"),
                                    value = if (autoStepState.todaySteps > 0) durationText else tr("۰ دقیقه", "0 min"),
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                AutoMetricTile(
                                    icon = Icons.Rounded.LocalFireDepartment,
                                    label = tr("کالری سوزانده‌شده", "Burned"),
                                    value = "${fmtInt(autoKcal)} ${tr("کالری", "kcal")}",
                                    tint = ExerciseColor,
                                    modifier = Modifier.weight(1f)
                                )
                                AutoMetricTile(
                                    icon = Icons.Rounded.Route,
                                    label = tr("مسافت تخمینی", "Distance"),
                                    value = "${fmtDec(distanceKm, 2)} ${tr("ک‌م", "km")}",
                                    tint = SaffronAccent,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Walk vs Run Split Breakdown
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            color = SoftCreamVariant.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.DirectionsWalk, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(tr("پیاده‌روی", "Walking"), style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                    Text(
                                        text = "${fmtInt(autoStepState.walkingSteps)} ${tr("قدم", "steps")}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = MovementAnalyzer.formatDurationReadable(autoStepState.walkingDurationSeconds, lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldPrimary
                                    )
                                }
                            }
                        }

                        Surface(
                            color = SaffronContainer.copy(alpha = 0.55f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(11.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.DirectionsRun, contentDescription = null, tint = SaffronAccent, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(tr("دویدن", "Running"), style = MaterialTheme.typography.labelSmall, color = InkMuted)
                                    Text(
                                        text = "${fmtInt(autoStepState.runningSteps)} ${tr("قدم", "steps")}",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = MovementAnalyzer.formatDurationReadable(autoStepState.runningDurationSeconds, lang),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SaffronAccent
                                    )
                                }
                            }
                        }
                    }

                    // Auto-Detected Movement Sessions Timeline
                    if (autoStepState.sessions.isNotEmpty()) {
                        HorizontalDivider(color = WarmBorder.copy(alpha = 0.65f))
                        Text(
                            text = tr("بخش‌های تشخیص داده‌شده امروز", "Auto-Detected Sessions Today"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        autoStepState.sessions.asReversed().take(6).forEach { session ->
                            val cals = MovementAnalyzer.calculateSessionCalories(
                                steps = session.steps,
                                durationSeconds = session.durationSeconds,
                                type = session.movementType,
                                weightKg = weightKg,
                                heightCm = heightCm
                            )
                            val isRun = session.movementType.isRunning
                            Surface(
                                color = SoftCreamVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(13.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = if (isRun) Icons.Rounded.DirectionsRun else Icons.Rounded.DirectionsWalk,
                                            contentDescription = null,
                                            tint = if (isRun) SaffronAccent else EmeraldPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = "${session.movementType.label(lang)} • ${MovementAnalyzer.formatClockRange(session.startMillis, session.endMillis, lang)}",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${fmtInt(session.steps)} ${tr("قدم", "steps")} • ${MovementAnalyzer.formatDurationReadable(session.durationSeconds, lang)}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = InkMuted
                                            )
                                        }
                                    }
                                    Text(
                                        text = "+${fmtInt(cals)} ${tr("کالری", "kcal")}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = ExerciseColor
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenBreakdown,
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(1.2.dp, ExerciseColor.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("tracked_steps_view_breakdown_button")
                    ) {
                        Icon(Icons.Rounded.LocalFireDepartment, contentDescription = null, tint = ExerciseColor, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr("مشاهده ریز فعالیت‌ها و کالری سوزانده‌شده امروز", "View Full Daily Burn Timeline"),
                            color = ExerciseColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoMetricTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = PureWhiteSurface,
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(17.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = InkMuted,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

/**
 * Tab 2 ("ثبت دستی قدم‌ها"): Supports logging by EITHER Step Count OR Distance (km/m)
 * PLUS Duration (minutes), with real-time Walk vs Run auto-detection & MET calorie preview!
 */
@Composable
fun ManualStepsDistanceCard(
    weightKg: Double,
    heightCm: Double,
    onLogManualMovement: (analysis: MovementAnalysis, enteredByDistance: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    var inputMode by remember { mutableIntStateOf(0) } // 0 = Steps, 1 = Distance
    var distanceUnitKm by remember { mutableStateOf(true) } // true = km, false = meters

    var stepsText by remember { mutableStateOf("5000") }
    var distanceText by remember { mutableStateOf("3.5") }
    var durationText by remember { mutableStateOf("40") }

    val parsedDuration = (PersianTextUtils.parseIntOrNull(durationText) ?: 0).coerceAtLeast(0)
    val parsedSteps = (PersianTextUtils.parseIntOrNull(stepsText) ?: 0).coerceAtLeast(0)
    val parsedDistRaw = (PersianTextUtils.parseDoubleOrNull(distanceText) ?: 0.0).coerceAtLeast(0.0)
    val distanceKm = if (distanceUnitKm) parsedDistRaw else parsedDistRaw / 1000.0

    val analysis = remember(inputMode, parsedSteps, distanceKm, parsedDuration, weightKg, heightCm) {
        if (inputMode == 0) {
            MovementAnalyzer.analyzeFromSteps(
                steps = parsedSteps,
                durationMinutes = parsedDuration,
                weightKg = weightKg,
                heightCm = heightCm
            )
        } else {
            MovementAnalyzer.analyzeFromDistance(
                distanceKm = distanceKm,
                durationMinutes = parsedDuration,
                weightKg = weightKg,
                heightCm = heightCm
            )
        }
    }

    val isValid = if (inputMode == 0) parsedSteps > 0 else distanceKm > 0.01
    val detectedIsRun = analysis.type == MovementType.RUNNING
    val detectedBg = if (detectedIsRun) SaffronContainer else EmeraldContainer.copy(alpha = 0.65f)
    val detectedFg = if (detectedIsRun) SaffronAccent else EmeraldDark

    SoftCard(modifier = modifier.testTag("manual_steps_distance_card")) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionTitle(
                title = tr("ثبت دستی قدم‌ها یا مسافت", "Log Steps or Distance Manually"),
                subtitle = tr(
                    "با وارد کردن قدم یا مسافت به همراه مدت زمان، برنامه خودکار پیاده‌روی یا دویدن شما را تشخیص می‌دهد",
                    "Enter steps or distance + duration — we automatically detect Walking vs Running"
                )
            )

            // Input Mode Switch: Steps vs Distance
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SmallSegmentPill(
                    label = tr("بر اساس تعداد قدم", "By Steps"),
                    selected = inputMode == 0,
                    onClick = { inputMode = 0 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("manual_mode_steps")
                )
                SmallSegmentPill(
                    label = tr("بر اساس مسافت", "By Distance"),
                    selected = inputMode == 1,
                    onClick = { inputMode = 1 },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("manual_mode_distance")
                )
            }

            if (inputMode == 0) {
                PersianNumericField(
                    value = stepsText,
                    onValueChange = { stepsText = it },
                    label = tr("تعداد قدم", "Step Count"),
                    suffix = tr("قدم", "steps"),
                    allowDecimal = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activity_steps_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(3000, 5000, 8000, 10000).forEach { preset ->
                        PresetChip(
                            label = fmtInt(preset),
                            onClick = { stepsText = preset.toString() },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PersianNumericField(
                        value = distanceText,
                        onValueChange = { distanceText = it },
                        label = tr("مسافت طی‌شده", "Distance Covered"),
                        suffix = if (distanceUnitKm) tr("کیلومتر", "km") else tr("متر", "m"),
                        allowDecimal = distanceUnitKm,
                        modifier = Modifier
                            .weight(1.4f)
                            .testTag("activity_distance_input")
                    )
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(0.65f)
                    ) {
                        SmallSegmentPill(
                            label = tr("کیلومتر", "km"),
                            selected = distanceUnitKm,
                            onClick = {
                                if (!distanceUnitKm) {
                                    distanceUnitKm = true
                                    distanceText = if (parsedDistRaw > 0) {
                                        String.format(java.util.Locale.US, "%.2f", parsedDistRaw / 1000.0).trimEnd('0').trimEnd('.')
                                    } else "3"
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                        SmallSegmentPill(
                            label = tr("متر", "m"),
                            selected = !distanceUnitKm,
                            onClick = {
                                if (distanceUnitKm) {
                                    distanceUnitKm = false
                                    distanceText = if (parsedDistRaw > 0) {
                                        (parsedDistRaw * 1000.0).toInt().toString()
                                    } else "1500"
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val presets = if (distanceUnitKm) listOf("1", "2", "3.5", "5") else listOf("500", "1000", "2000", "3000")
                    presets.forEach { preset ->
                        val disp = if (lang.isEnglish) {
                            if (distanceUnitKm) "$preset km" else "$preset m"
                        } else {
                            val pFa = PersianTextUtils.toPersianDigits(preset)
                            if (distanceUnitKm) "$pFa ک‌م" else "$pFa م"
                        }
                        PresetChip(
                            label = disp,
                            onClick = { distanceText = preset },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Duration Input (Crucial for Walk vs Run Detection!)
            PersianNumericField(
                value = durationText,
                onValueChange = { durationText = it },
                label = tr("مدت زمان طی‌شده", "Duration Taken"),
                suffix = tr("دقیقه", "min"),
                allowDecimal = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("activity_manual_duration_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(15, 30, 45, 60).forEach { minsPreset ->
                    PresetChip(
                        label = "${fmtInt(minsPreset)} ${tr("د", "m")}",
                        onClick = { durationText = minsPreset.toString() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Live Auto-Detection Result Preview Card
            if (isValid) {
                Surface(
                    color = detectedBg,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, detectedFg.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_movement_detection_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(detectedFg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (detectedIsRun) Icons.Rounded.DirectionsRun else Icons.Rounded.DirectionsWalk,
                                        contentDescription = null,
                                        tint = OnBrandWhite,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = tr("تشخیص هوشمند نوع فعالیت", "Auto-Detected Activity"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted
                                    )
                                    Text(
                                        text = if (lang.isEnglish) {
                                            "${analysis.type.labelEn} Detected"
                                        } else {
                                            "${analysis.type.labelFa} شناسایی شد"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = detectedFg
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "+${fmtInt(analysis.caloriesBurned)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = ExerciseColor
                                )
                                Text(
                                    text = tr("کیلوکالری", "kcal"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkMuted
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(PureWhiteSurface.copy(alpha = 0.75f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            DetectionMiniStat(
                                icon = Icons.Rounded.Speed,
                                text = "${fmtDec(analysis.speedKmH, 1)} ${tr("ک‌م/س", "km/h")}"
                            )
                            DetectionMiniStat(
                                icon = Icons.Rounded.Route,
                                text = if (inputMode == 0) {
                                    "${fmtDec(analysis.distanceKm, 2)} ${tr("ک‌م", "km")}"
                                } else {
                                    "~${fmtInt(analysis.steps)} ${tr("قدم", "steps")}"
                                }
                            )
                            DetectionMiniStat(
                                icon = Icons.Rounded.Schedule,
                                text = "${fmtInt(analysis.durationMinutes)} ${tr("دقیقه", "min")}"
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    if (isValid) {
                        onLogManualMovement(analysis, inputMode == 1)
                    }
                },
                enabled = isValid,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (detectedIsRun) SaffronAccent else EmeraldPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("activity_log_steps_button")
            ) {
                Icon(
                    imageVector = if (detectedIsRun) Icons.Rounded.DirectionsRun else Icons.Rounded.DirectionsWalk,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isValid) {
                        tr(
                            "ثبت ${analysis.type.labelFa} (${fmtInt(analysis.caloriesBurned)} کالری)",
                            "Log ${analysis.type.labelEn} (${fmtInt(analysis.caloriesBurned)} kcal)"
                        )
                    } else {
                        tr("ثبت فعالیت", "Log Activity")
                    },
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

@Composable
private fun SmallSegmentPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) EmeraldPrimary else SoftCreamVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, if (selected) EmeraldPrimary else WarmBorder),
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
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

@Composable
private fun PresetChip(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SoftCreamVariant,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun DetectionMiniStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = InkMuted, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
