package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarningCrimson
import com.example.ui.theme.WaterColor
import com.example.utils.BmiResult
import com.example.utils.JalaliCalendar
import com.example.utils.PersianTextUtils
import kotlin.math.max
import kotlin.math.roundToInt

data class CalorieBarPoint(
    val dateKey: String,
    val consumedCalories: Int,
    val goalCalories: Int
)

/**
 * Interactive 7-day / 30-day calorie consumption bar chart with a dashed daily goal reference line.
 */
@Composable
fun CalorieHistoryBarChart(
    points: List<CalorieBarPoint>,
    dailyGoal: Int,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return

    var selectedIdx by remember(points.size) { mutableIntStateOf(points.lastIndex) }
    val safeSelected = selectedIdx.coerceIn(0, points.lastIndex)
    val activePoint = points[safeSelected]

    val maxCal = max(dailyGoal, points.maxOfOrNull { it.consumedCalories } ?: dailyGoal)
        .coerceAtLeast(1200)
    val chartTopValue = (maxCal * 1.15f).roundToInt()

    Column(modifier = modifier.fillMaxWidth()) {
        // Active bar detail banner
        Surface(
            color = SoftCreamVariant.copy(alpha = 0.7f),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = JalaliCalendar.formatFullPersianDate(activePoint.dateKey),
                        style = MaterialTheme.typography.labelMedium,
                        color = InkMuted
                    )
                    Text(
                        text = "${PersianTextUtils.formatInt(activePoint.consumedCalories)} کیلوکالری مصرفی",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            activePoint.consumedCalories == 0 -> InkMuted
                            activePoint.consumedCalories > activePoint.goalCalories -> WarningCrimson
                            else -> EmeraldPrimary
                        }
                    )
                }
                Surface(
                    color = SaffronContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "هدف: ${PersianTextUtils.formatInt(dailyGoal)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = SaffronAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        val gridBorderColor = WarmBorder
        val warnBarColor = WarningCrimson
        val saffronBarColor = SaffronAccent
        val emeraldBarColor = EmeraldPrimary

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(190.dp)
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(points) {
                        detectTapGestures { offset ->
                            val leftPad = 12.dp.toPx()
                            val rightPad = 12.dp.toPx()
                            val usableW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                            val relX = (offset.x - leftPad).coerceIn(0f, usableW)
                            val idx = ((relX / usableW) * points.size).toInt()
                                .coerceIn(0, points.lastIndex)
                            selectedIdx = idx
                        }
                    }
            ) {
                val leftPad = 12.dp.toPx()
                val rightPad = 12.dp.toPx()
                val topPad = 12.dp.toPx()
                val bottomPad = 14.dp.toPx()
                val chartW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                // Horizontal reference gridlines
                for (i in 0..3) {
                    val y = topPad + (chartH * i / 3f)
                    drawLine(
                        color = gridBorderColor.copy(alpha = 0.6f),
                        start = Offset(leftPad, y),
                        end = Offset(size.width - rightPad, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Draw bars (chronological left-to-right for natural chart reading)
                val slotW = chartW / points.size
                val barW = (slotW * (if (points.size <= 7) 0.52f else 0.68f)).coerceAtLeast(3.dp.toPx())

                points.forEachIndexed { index, pt ->
                    val ratio = (pt.consumedCalories.toFloat() / chartTopValue.toFloat()).coerceIn(0f, 1f)
                    val barH = max(if (pt.consumedCalories > 0) 4.dp.toPx() else 2.dp.toPx(), chartH * ratio)
                    val x = leftPad + index * slotW + (slotW - barW) / 2f
                    val y = topPad + chartH - barH

                    val isSelected = index == safeSelected
                    val barColor = when {
                        pt.consumedCalories == 0 -> gridBorderColor
                        pt.consumedCalories > pt.goalCalories * 1.05 -> warnBarColor
                        pt.consumedCalories >= pt.goalCalories * 0.90 -> saffronBarColor
                        else -> emeraldBarColor
                    }

                    if (isSelected) {
                        drawRoundRect(
                            color = barColor.copy(alpha = 0.14f),
                            topLeft = Offset(leftPad + index * slotW + 1.dp.toPx(), topPad),
                            size = Size(slotW - 2.dp.toPx(), chartH),
                            cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                        )
                    }

                    drawRoundRect(
                        color = if (isSelected) barColor else barColor.copy(alpha = 0.78f),
                        topLeft = Offset(x, y),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }

                // Dashed goal line
                val goalRatio = (dailyGoal.toFloat() / chartTopValue.toFloat()).coerceIn(0f, 1f)
                val goalY = topPad + chartH - (chartH * goalRatio)
                drawLine(
                    color = saffronBarColor,
                    start = Offset(leftPad, goalY),
                    end = Offset(size.width - rightPad, goalY),
                    strokeWidth = 2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f)
                )
            }
        }

        // X-Axis Labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (points.size <= 7) {
                points.forEachIndexed { idx, pt ->
                    val j = JalaliCalendar.dateKeyToJalali(pt.dateKey)
                    Text(
                        text = PersianTextUtils.toPersianDigits("${j.day}/${j.month}"),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (idx == safeSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (idx == safeSelected) EmeraldPrimary else InkMuted
                    )
                }
            } else {
                val sampleIndices = listOf(0, points.size / 3, (points.size * 2) / 3, points.lastIndex)
                sampleIndices.forEach { idx ->
                    val pt = points[idx]
                    Text(
                        text = JalaliCalendar.formatShortPersianDate(pt.dateKey),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
            }
        }
    }
}

@Composable
fun BmiSpectrumBar(
    bmi: BmiResult,
    modifier: Modifier = Modifier
) {
    val clampedPos = ((bmi.value - 15.0) / (35.0 - 15.0)).toFloat().coerceIn(0.02f, 0.98f)
    val badgeColor = when (bmi.categoryIndex) {
        0 -> WaterColor
        1 -> SuccessGreen
        2 -> SaffronAccent
        else -> WarningCrimson
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "شاخص توده بدنی (BMI)",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = PersianTextUtils.formatDecimal(bmi.value, 1),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeColor
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = badgeColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = bmi.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        val segWater = WaterColor
        val segSuccess = SuccessGreen
        val segCaution = CautionAmber
        val segWarning = WarningCrimson
        val markerRingBg = PureWhiteSurface

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val barH = 10.dp.toPx()
                val topY = (size.height - barH) / 2f
                val w = size.width

                // 4 color segments: <18.5 (0..0.175), 18.5..25 (0.175..0.50), 25..30 (0.50..0.75), 30..35 (0.75..1.0)
                val segments = listOf(
                    Triple(0f, 0.175f, segWater),
                    Triple(0.175f, 0.50f, segSuccess),
                    Triple(0.50f, 0.75f, segCaution),
                    Triple(0.75f, 1.0f, segWarning)
                )
                segments.forEach { (start, end, col) ->
                    drawRoundRect(
                        color = col,
                        topLeft = Offset(w * start, topY),
                        size = Size(w * (end - start) - 2.dp.toPx(), barH),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }

                // Pointer dot
                val markerX = w * clampedPos
                drawCircle(
                    color = markerRingBg,
                    radius = 9.dp.toPx(),
                    center = Offset(markerX, size.height / 2f)
                )
                drawCircle(
                    color = badgeColor,
                    radius = 6.dp.toPx(),
                    center = Offset(markerX, size.height / 2f)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("کم‌وزن", style = MaterialTheme.typography.labelSmall, color = InkMuted)
            Text("نرمال", style = MaterialTheme.typography.labelSmall, color = InkMuted)
            Text("اضافه‌وزن", style = MaterialTheme.typography.labelSmall, color = InkMuted)
            Text("چاقی", style = MaterialTheme.typography.labelSmall, color = InkMuted)
        }
    }
}
