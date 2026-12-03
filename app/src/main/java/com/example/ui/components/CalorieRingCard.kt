package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CarbsColor
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExerciseColor
import com.example.ui.theme.ExerciseContainer
import com.example.ui.theme.FatColor
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ProteinColor
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SaffronLight
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningCrimson
import com.example.ui.theme.WarningLight
import com.example.utils.fmtDec
import com.example.utils.fmtInt
import com.example.utils.tr
import com.example.viewmodel.DailySummary
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun CalorieRingCard(
    summary: DailySummary,
    addExerciseToGoal: Boolean,
    proteinGoalGrams: Int,
    carbsGoalGrams: Int,
    fatGoalGrams: Int,
    onBurnedCaloriesClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isOverLimit = summary.remainingCalories < 0
    val safeGoal = summary.effectiveGoalCalories.coerceAtLeast(1)
    val rawProgress = (summary.consumedCalories.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)

    val animatedSweep by animateFloatAsState(
        targetValue = rawProgress * 360f,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioNoBouncy),
        label = "calorie_ring_sweep"
    )

    val ringPrimaryColor = when {
        isOverLimit -> WarningCrimson
        rawProgress >= 0.90f -> SaffronAccent
        else -> EmeraldPrimary
    }

    val ringSecondaryColor = when {
        isOverLimit -> WarningLight
        rawProgress >= 0.90f -> SaffronLight
        else -> EmeraldLight
    }
    val ringTrackColor = SoftCreamVariant

    SoftCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("تراز کالری روزانه", "Daily Calorie Balance"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = if (isOverLimit) WarningContainer else EmeraldContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (isOverLimit) tr("عبور از سقف مجاز", "Over Limit") else tr("در محدوده هدف", "On Target"),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isOverLimit) WarningCrimson else EmeraldPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Physical Left: Total Goal Calories | Center: Remaining Ring | Physical Right: Consumed Calories
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calorie_ring_hero_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Left Side: Total Daily Calories (number + label only, no progress bar)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = 6.dp)
                            .testTag("calorie_hero_total_goal"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = fmtInt(summary.effectiveGoalCalories),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldPrimary,
                            maxLines = 1
                        )
                        Text(
                            text = tr("کل کالری", "Total"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = InkMuted,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }

                    // Center: Remaining Calories Ring
                    Box(
                        modifier = Modifier.size(168.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeWidth = 17.dp.toPx()
                            val diameter = size.minDimension - strokeWidth
                            val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                            val arcSize = Size(diameter, diameter)

                            // Soft background track
                            drawArc(
                                color = ringTrackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                            )

                            // Active gradient sweep
                            if (animatedSweep > 0.5f) {
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        colors = listOf(ringPrimaryColor, ringSecondaryColor, ringPrimaryColor)
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = animatedSweep,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                            }
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isOverLimit) tr("مازاد مصرف", "Over Budget") else tr("کالری باقیمانده", "Remaining"),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOverLimit) WarningCrimson else InkMuted
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = fmtInt(abs(summary.remainingCalories)),
                                style = MaterialTheme.typography.headlineLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isOverLimit) WarningCrimson else EmeraldPrimary
                            )
                            Text(
                                text = tr("کیلوکالری", "kcal"),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                    }

                    // Right Side: Consumed Calories (number + label only, no progress bar)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 6.dp)
                            .testTag("calorie_hero_consumed"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = fmtInt(summary.consumedCalories),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (isOverLimit) WarningCrimson else SaffronAccent,
                            maxLines = 1
                        )
                        Text(
                            text = tr("مصرف‌شده", "Consumed"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = InkMuted,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Animated filling Macro Progress Bars directly under the Calorie Circle
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calorie_ring_macro_bars"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedMacroBarItem(
                    label = tr("پروتئین", "Protein"),
                    consumedGrams = summary.proteinGrams,
                    goalGrams = proteinGoalGrams,
                    color = ProteinColor
                )
                AnimatedMacroBarItem(
                    label = tr("کربوهیدرات", "Carbs"),
                    consumedGrams = summary.carbsGrams,
                    goalGrams = carbsGoalGrams,
                    color = CarbsColor
                )
                AnimatedMacroBarItem(
                    label = tr("چربی", "Fat"),
                    consumedGrams = summary.fatGrams,
                    goalGrams = fatGoalGrams,
                    color = FatColor
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(color = WarmBorder.copy(alpha = 0.65f))
            Spacer(modifier = Modifier.height(12.dp))

            // Transparent formula pills: Base + Exercise - Food = Remaining
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SoftCreamVariant.copy(alpha = 0.65f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FormulaMetricPill(
                    label = tr("هدف پایه", "Base Goal"),
                    value = fmtInt(summary.baseGoalCalories),
                    accentColor = EmeraldPrimary,
                    badgeBg = EmeraldContainer
                )
                Text(
                    text = if (addExerciseToGoal) "+" else "•",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkMuted
                )
                FormulaMetricPill(
                    label = if (addExerciseToGoal) tr("ورزش ▾", "Exercise ▾") else tr("ورزش (جدا) ▾", "Exercise ▾"),
                    value = fmtInt(summary.burnedCalories),
                    accentColor = ExerciseColor,
                    badgeBg = ExerciseContainer,
                    onClick = onBurnedCaloriesClick,
                    modifier = Modifier.testTag("dashboard_burned_calories_pill")
                )
                Text(
                    text = "−",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = InkMuted
                )
                FormulaMetricPill(
                    label = tr("مصرفی غذا", "Food"),
                    value = fmtInt(summary.consumedCalories),
                    accentColor = if (isOverLimit) WarningCrimson else SaffronAccent,
                    badgeBg = if (isOverLimit) WarningContainer else SaffronContainer
                )
            }
        }
    }
}

@Composable
private fun AnimatedMacroBarItem(
    label: String,
    consumedGrams: Double,
    goalGrams: Int,
    color: Color
) {
    val safeGoal = goalGrams.coerceAtLeast(1)
    val rawRatio = (consumedGrams / safeGoal).toFloat().coerceIn(0f, 1f)
    val isOver = consumedGrams > safeGoal * 1.05
    val percent = ((consumedGrams / safeGoal) * 100.0).roundToInt()
    val animatedProgress by animateFloatAsState(
        targetValue = rawRatio,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "macro_bar_$label"
    )
    val activeColor = if (isOver) WarningCrimson else color

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(activeColor)
                )
                Spacer(modifier = Modifier.width(7.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = tr(
                        "${fmtDec(consumedGrams, 1)} از ${fmtInt(goalGrams)} گرم",
                        "${fmtDec(consumedGrams, 1)} / ${fmtInt(goalGrams)} g"
                    ),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    color = activeColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(7.dp)
                ) {
                    Text(
                        text = "${fmtInt(percent)}${tr("٪", "%")}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = activeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        LinearProgressIndicator(
            progress = { animatedProgress },
            modifier = Modifier
                .fillMaxWidth()
                .height(9.dp)
                .clip(RoundedCornerShape(8.dp)),
            color = activeColor,
            trackColor = SoftCreamVariant,
            strokeCap = StrokeCap.Round
        )
    }
}

@Composable
private fun FormulaMetricPill(
    label: String,
    value: String,
    accentColor: Color,
    badgeBg: Color,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 4.dp, vertical = 2.dp)
    ) {
        Surface(
            color = badgeBg,
            shape = RoundedCornerShape(10.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (onClick != null) accentColor else InkMuted,
            fontWeight = if (onClick != null) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.Center
        )
    }
}
