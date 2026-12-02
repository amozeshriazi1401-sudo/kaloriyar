package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.WeightEntryEntity
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CautionContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldLight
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
import com.example.ui.theme.WaterColor
import com.example.ui.theme.WaterContainer
import com.example.utils.ForecastStatus
import com.example.utils.JalaliCalendar
import com.example.utils.PersianTextUtils
import com.example.utils.WeightForecast
import com.example.utils.WeightForecaster
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

private data class WeightChartNode(
    val dateKey: String,
    val weightKg: Double,
    val isForecast: Boolean,
    val isGoalPoint: Boolean
)

/**
 * Interactive Weight Trajectory & 7-Day Trend Forecast Line Chart.
 * Plots recorded historical weights as a smooth emerald Bézier curve, seamlessly continuing
 * into a dashed trend forecast curve extending toward the user's target weight line.
 */
@Composable
fun WeightTrendLineChart(
    entries: List<WeightEntryEntity>,
    targetWeightKg: Double,
    forecast: WeightForecast = remember(entries, targetWeightKg) {
        WeightForecaster.forecast(entries, targetWeightKg)
    },
    modifier: Modifier = Modifier
) {
    val sorted = remember(entries) {
        entries
            .groupBy { it.dateKey }
            .values
            .map { dayLogs -> dayLogs.maxBy { it.id } }
            .sortedBy { it.dateKey }
    }

    if (sorted.isEmpty()) {
        Surface(
            color = SoftCreamVariant.copy(alpha = 0.6f),
            shape = RoundedCornerShape(16.dp),
            modifier = modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "هنوز وزنی ثبت نشده است",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "اولین وزن خود را ثبت کنید تا نمودار روند تغییرات و پیش‌بینی رسیدن به وزن هدف نمایش داده شود.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    var showForecastOverlay by remember { mutableStateOf(true) }
    val hasForecastCurve = forecast.forecastPoints.isNotEmpty()
    val displayForecast = showForecastOverlay && hasForecastCurve

    val nodes = remember(sorted, forecast, displayForecast) {
        val actualNodes = sorted.map {
            WeightChartNode(
                dateKey = it.dateKey,
                weightKg = it.weightKg,
                isForecast = false,
                isGoalPoint = false
            )
        }
        if (displayForecast) {
            actualNodes + forecast.forecastPoints.map { fp ->
                WeightChartNode(
                    dateKey = fp.dateKey,
                    weightKg = fp.weightKg,
                    isForecast = true,
                    isGoalPoint = fp.isGoalPoint
                )
            }
        } else {
            actualNodes
        }
    }

    val actualCount = sorted.size
    val defaultSelection = (actualCount - 1).coerceIn(0, nodes.lastIndex)
    var selectedIdx by remember(nodes.size, displayForecast) { mutableIntStateOf(defaultSelection) }
    val safeSelected = selectedIdx.coerceIn(0, nodes.lastIndex)
    val activeNode = nodes[safeSelected]
    val diffToTarget = activeNode.weightKg - targetWeightKg

    val forecastColor = when (forecast.status) {
        ForecastStatus.ON_TRACK -> WaterColor
        ForecastStatus.MOVING_AWAY -> WarningCrimson
        ForecastStatus.STABLE_NO_TREND -> CautionAmber
        else -> WaterColor
    }

    val allWeights = nodes.map { it.weightKg } + targetWeightKg
    val rawMin = allWeights.minOrNull() ?: targetWeightKg
    val rawMax = allWeights.maxOrNull() ?: targetWeightKg
    val span = max(2.0, rawMax - rawMin)
    val minY = (rawMin - span * 0.22).coerceAtLeast(20.0)
    val maxY = rawMax + span * 0.22
    val yRange = (maxY - minY).coerceAtLeast(1.0)

    Column(modifier = modifier.fillMaxWidth()) {
        // Forecast Toggle Row (when forecast line is available)
        if (hasForecastCurve) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "لمس یا کشیدن روی نمودار برای مشاهده جزئیات",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
                Surface(
                    color = if (showForecastOverlay) WaterContainer else SoftCreamVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = if (showForecastOverlay) BorderStroke(1.dp, WaterColor.copy(alpha = 0.45f)) else null,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { showForecastOverlay = !showForecastOverlay }
                        .testTag("weight_forecast_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoGraph,
                            contentDescription = "نمایش یا مخفی کردن خط پیش‌بینی",
                            tint = if (showForecastOverlay) WaterColor else InkMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (showForecastOverlay) "پیش‌بینی فعال" else "نمایش پیش‌بینی",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (showForecastOverlay) WaterColor else InkMuted
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Interactive Selected Point Tooltip Card
        val tooltipBg = if (activeNode.isForecast) {
            when (forecast.status) {
                ForecastStatus.MOVING_AWAY -> WarningContainer.copy(alpha = 0.7f)
                ForecastStatus.STABLE_NO_TREND -> CautionContainer.copy(alpha = 0.7f)
                else -> WaterContainer.copy(alpha = 0.75f)
            }
        } else {
            EmeraldContainer.copy(alpha = 0.55f)
        }
        val tooltipAccent = if (activeNode.isForecast) forecastColor else EmeraldPrimary

        Surface(
            color = tooltipBg,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = tooltipAccent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = when {
                                    activeNode.isGoalPoint -> "تخمین رسیدن به هدف"
                                    activeNode.isForecast -> "پیش‌بینی روند ۷ روزه"
                                    else -> "وزن ثبت‌شده"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = tooltipAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = JalaliCalendar.formatFullPersianDate(activeNode.dateKey),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                    Text(
                        text = "${PersianTextUtils.formatDecimal(activeNode.weightKg, 1)} کیلوگرم",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = tooltipAccent
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Surface(
                        color = SaffronContainer,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text(
                            text = "هدف: ${PersianTextUtils.formatDecimal(targetWeightKg, 1)} ک‌گ",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = SaffronAccent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = if (abs(diffToTarget) < 0.1 || activeNode.isGoalPoint) {
                            "دقیقاً روی وزن هدف!"
                        } else {
                            "فاصله تا هدف: ${PersianTextUtils.formatDecimal(abs(diffToTarget), 1)} ک‌گ"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Chart Area with Y-axis labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .height(200.dp)
                    .padding(end = 6.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End
            ) {
                val ticks = listOf(maxY, minY + yRange * 0.66, minY + yRange * 0.33, minY)
                ticks.forEach { tick ->
                    Text(
                        text = PersianTextUtils.formatDecimal(tick, 1),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
            }

            val chartBorderColor = WarmBorder
            val chartSaffronColor = SaffronAccent
            val chartEmeraldPrimary = EmeraldPrimary
            val chartEmeraldLight = EmeraldLight
            val chartSurfaceColor = PureWhiteSurface

            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .testTag("weight_trend_canvas")
                    .pointerInput(nodes) {
                        detectTapGestures { offset ->
                            val padX = 16.dp.toPx()
                            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                            if (nodes.size == 1) {
                                selectedIdx = 0
                            } else {
                                val step = usableW / (nodes.size - 1)
                                val idx = ((offset.x - padX) / step).roundToInt()
                                    .coerceIn(0, nodes.lastIndex)
                                selectedIdx = idx
                            }
                        }
                    }
                    .pointerInput(nodes) {
                        detectHorizontalDragGestures { change, _ ->
                            val padX = 16.dp.toPx()
                            val usableW = (size.width - padX * 2).coerceAtLeast(1f)
                            if (nodes.size > 1) {
                                val step = usableW / (nodes.size - 1)
                                val idx = ((change.position.x - padX) / step).roundToInt()
                                    .coerceIn(0, nodes.lastIndex)
                                selectedIdx = idx
                            }
                        }
                    }
            ) {
                val padX = 16.dp.toPx()
                val topPad = 14.dp.toPx()
                val bottomPad = 16.dp.toPx()
                val chartW = (size.width - padX * 2).coerceAtLeast(1f)
                val chartH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                fun yForWeight(w: Double): Float {
                    val norm = ((w - minY) / yRange).toFloat().coerceIn(0f, 1f)
                    return topPad + chartH * (1f - norm)
                }

                // Horizontal grid lines
                for (i in 0..3) {
                    val gy = topPad + chartH * (i / 3f)
                    drawLine(
                        color = chartBorderColor.copy(alpha = 0.65f),
                        start = Offset(padX / 2f, gy),
                        end = Offset(size.width - padX / 2f, gy),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                // Target Weight dashed saffron reference line
                val targetY = yForWeight(targetWeightKg)
                drawLine(
                    color = chartSaffronColor,
                    start = Offset(padX / 2f, targetY),
                    end = Offset(size.width - padX / 2f, targetY),
                    strokeWidth = 2.2.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 8f), 0f)
                )

                // Compute coordinates for all nodes (actual + forecast)
                val coords = nodes.mapIndexed { idx, item ->
                    val x = if (nodes.size == 1) {
                        size.width / 2f
                    } else {
                        padX + (chartW * idx / (nodes.size - 1))
                    }
                    Offset(x, yForWeight(item.weightKg))
                }

                // 1) Actual recorded smooth Bézier line + emerald gradient fill
                val actualCoords = coords.take(actualCount)
                if (actualCoords.size >= 2) {
                    val actualPath = Path().apply {
                        moveTo(actualCoords.first().x, actualCoords.first().y)
                        for (i in 0 until actualCoords.lastIndex) {
                            val p0 = actualCoords[i]
                            val p1 = actualCoords[i + 1]
                            val midX = (p0.x + p1.x) / 2f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(actualPath)
                        lineTo(actualCoords.last().x, topPad + chartH)
                        lineTo(actualCoords.first().x, topPad + chartH)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                chartEmeraldPrimary.copy(alpha = 0.28f),
                                chartEmeraldLight.copy(alpha = 0.03f)
                            ),
                            startY = topPad,
                            endY = topPad + chartH
                        )
                    )

                    drawPath(
                        path = actualPath,
                        color = chartEmeraldPrimary,
                        style = Stroke(
                            width = 3.2.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                }

                // 2) Forecast dashed projection path seamlessly starting at last actual point
                if (displayForecast && coords.size > actualCount) {
                    val forecastCoords = coords.drop(actualCount - 1) // starts at last actual coord
                    val forecastPath = Path().apply {
                        moveTo(forecastCoords.first().x, forecastCoords.first().y)
                        for (i in 1..forecastCoords.lastIndex) {
                            lineTo(forecastCoords[i].x, forecastCoords[i].y)
                        }
                    }

                    // Soft vertical divider marking "Today / Forecast boundary"
                    val dividerX = forecastCoords.first().x
                    drawLine(
                        color = forecastColor.copy(alpha = 0.28f),
                        start = Offset(dividerX, topPad),
                        end = Offset(dividerX, topPad + chartH),
                        strokeWidth = 1.2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(5f, 5f), 0f)
                    )

                    val forecastFill = Path().apply {
                        addPath(forecastPath)
                        lineTo(forecastCoords.last().x, topPad + chartH)
                        lineTo(forecastCoords.first().x, topPad + chartH)
                        close()
                    }

                    drawPath(
                        path = forecastFill,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                forecastColor.copy(alpha = 0.16f),
                                forecastColor.copy(alpha = 0.01f)
                            ),
                            startY = topPad,
                            endY = topPad + chartH
                        )
                    )

                    drawPath(
                        path = forecastPath,
                        color = forecastColor,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f)
                        )
                    )
                }

                // Vertical cursor guide for active selected point
                val activeCoord = coords[safeSelected]
                val activeColor = if (activeNode.isForecast) forecastColor else chartEmeraldPrimary
                drawLine(
                    color = activeColor.copy(alpha = 0.35f),
                    start = Offset(activeCoord.x, topPad),
                    end = Offset(activeCoord.x, topPad + chartH),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f)
                )

                // Draw circular data markers for actual & forecast points
                coords.forEachIndexed { idx, pt ->
                    val node = nodes[idx]
                    val isSelected = idx == safeSelected
                    val markerColor = if (node.isForecast) forecastColor else chartEmeraldPrimary

                    if (isSelected) {
                        drawCircle(
                            color = markerColor.copy(alpha = 0.22f),
                            radius = 12.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = chartSurfaceColor,
                            radius = 7.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = if (node.isGoalPoint) chartSaffronColor else markerColor,
                            radius = 4.6.dp.toPx(),
                            center = pt
                        )
                    } else if (node.isGoalPoint) {
                        // Highlighted goal arrival intersection marker
                        drawCircle(
                            color = chartSaffronColor.copy(alpha = 0.22f),
                            radius = 10.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = chartSurfaceColor,
                            radius = 6.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = chartSaffronColor,
                            radius = 4.dp.toPx(),
                            center = pt
                        )
                    } else if (node.isForecast) {
                        drawCircle(
                            color = chartSurfaceColor,
                            radius = 4.2.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = markerColor,
                            radius = 2.8.dp.toPx(),
                            center = pt,
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                    } else if (coords.size <= 24) {
                        drawCircle(
                            color = chartSurfaceColor,
                            radius = 4.5.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = chartEmeraldPrimary,
                            radius = 3.dp.toPx(),
                            center = pt
                        )
                    }
                }
            }
        }

        // X-axis Jalali Date Labels
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 36.dp, end = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (nodes.size == 1) {
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = JalaliCalendar.formatShortPersianDate(nodes.first().dateKey),
                    style = MaterialTheme.typography.labelSmall,
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.weight(1f))
            } else {
                val labelIndices = when {
                    nodes.size <= 4 -> nodes.indices.toList()
                    displayForecast && actualCount >= 2 -> listOf(0, actualCount - 1, nodes.lastIndex).distinct()
                    else -> listOf(0, nodes.size / 2, nodes.lastIndex).distinct()
                }
                labelIndices.forEach { idx ->
                    val node = nodes[idx]
                    val col = when {
                        idx == safeSelected -> if (node.isForecast) forecastColor else EmeraldPrimary
                        node.isGoalPoint -> SaffronAccent
                        node.isForecast -> forecastColor.copy(alpha = 0.85f)
                        else -> InkMuted
                    }
                    Text(
                        text = JalaliCalendar.formatShortPersianDate(node.dateKey),
                        style = MaterialTheme.typography.labelSmall,
                        color = col,
                        fontWeight = if (idx == safeSelected || node.isGoalPoint) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Legend row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegendItemDot(label = "وزن ثبت‌شده", color = EmeraldPrimary)
            if (displayForecast) {
                Spacer(modifier = Modifier.width(14.dp))
                LegendItemDash(label = "پیش‌بینی ۷ روزه", color = forecastColor)
            }
            Spacer(modifier = Modifier.width(14.dp))
            LegendItemDash(label = "وزن هدف", color = SaffronAccent)
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Dedicated 7-Day Trend Forecast & Estimated Arrival Date Panel
        WeightForecastSummaryCard(forecast = forecast)
    }
}

@Composable
private fun WeightForecastSummaryCard(forecast: WeightForecast) {
    val (bgColor, borderColor, accentColor, statusBadge, statusIcon) = when (forecast.status) {
        ForecastStatus.ON_TRACK -> ForecastCardStyle(
            bg = WaterContainer.copy(alpha = 0.55f),
            border = WaterColor.copy(alpha = 0.35f),
            accent = WaterColor,
            badge = "در مسیر هدف",
            icon = Icons.Rounded.EventAvailable
        )
        ForecastStatus.GOAL_REACHED -> ForecastCardStyle(
            bg = SuccessContainer.copy(alpha = 0.65f),
            border = SuccessGreen.copy(alpha = 0.35f),
            accent = SuccessGreen,
            badge = "به هدف رسیدید!",
            icon = Icons.Rounded.EmojiEvents
        )
        ForecastStatus.MOVING_AWAY -> ForecastCardStyle(
            bg = WarningContainer.copy(alpha = 0.6f),
            border = WarningCrimson.copy(alpha = 0.35f),
            accent = WarningCrimson,
            badge = "خلاف جهت هدف",
            icon = Icons.Rounded.WarningAmber
        )
        ForecastStatus.STABLE_NO_TREND -> ForecastCardStyle(
            bg = CautionContainer.copy(alpha = 0.6f),
            border = CautionAmber.copy(alpha = 0.45f),
            accent = SaffronAccent,
            badge = "روند ثابت",
            icon = Icons.AutoMirrored.Rounded.TrendingFlat
        )
        ForecastStatus.INSUFFICIENT_DATA -> ForecastCardStyle(
            bg = SoftCreamVariant.copy(alpha = 0.7f),
            border = WarmBorder,
            accent = InkMuted,
            badge = "نیاز به داده بیشتر",
            icon = Icons.Rounded.Info
        )
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("weight_forecast_summary_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = statusIcon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "پیش‌بینی بر اساس روند ۷ روز اخیر",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    color = accentColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = statusBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            when (forecast.status) {
                ForecastStatus.ON_TRACK -> {
                    val arrivalKey = forecast.estimatedArrivalDateKey
                    val days = forecast.estimatedDaysToGoal ?: 1
                    val weeks = days / 7.0
                    val durationText = when {
                        forecast.isHorizonCapped -> "بیش از ۲ سال با سرعت فعلی"
                        days < 7 -> "حدود ${PersianTextUtils.formatInt(days)} روز دیگر"
                        else -> "حدود ${PersianTextUtils.formatDecimal(weeks, 1)} هفته دیگر (${PersianTextUtils.formatInt(days)} روز)"
                    }

                    if (arrivalKey != null) {
                        Surface(
                            color = PureWhiteSurface.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = if (forecast.isHorizonCapped) "تخمین بلندمدت رسیدن به هدف" else "تاریخ تخمینی رسیدن به وزن هدف",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted
                                    )
                                    Text(
                                        text = if (forecast.isHorizonCapped) "بیش از ۲ سال آینده" else JalaliCalendar.formatFullPersianDate(arrivalKey),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = EmeraldPrimary
                                    )
                                }
                                Surface(
                                    color = EmeraldContainer,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = durationText,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    val rateIcon = if (forecast.weeklyRateKg < 0) {
                        Icons.AutoMirrored.Rounded.TrendingDown
                    } else {
                        Icons.AutoMirrored.Rounded.TrendingUp
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(rateIcon, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                        Text(
                            text = "نرخ فعلی: ${PersianTextUtils.formatSignedWeightDelta(forecast.weeklyRateKg)} در هفته" +
                                if (forecast.usedExact7DayWindow) {
                                    " (بر اساس ${PersianTextUtils.formatInt(forecast.windowEntriesCount)} ثبت در ۷ روز اخیر)"
                                } else {
                                    " (بر اساس آخرین تغییر وزن ثبت‌شده)"
                                },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                }

                ForecastStatus.GOAL_REACHED -> {
                    Text(
                        text = "تبریک! وزن فعلی شما با وزن هدف (${PersianTextUtils.formatDecimal(forecast.targetWeightKg, 1)} کیلوگرم) هم‌سطح است. برای حفظ نتیجه، حالت تثبیت وزن را دنبال کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                ForecastStatus.MOVING_AWAY -> {
                    Text(
                        text = "نرخ تغییر اخیر شما ${PersianTextUtils.formatSignedWeightDelta(forecast.weeklyRateKg)} در هفته و خلاف جهت وزن هدف (${PersianTextUtils.formatDecimal(forecast.targetWeightKg, 1)} ک‌گ) است. با پایبندی به کالری روزانه و افزایش فعالیت، دوباره به مسیر هدف بازگردید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                ForecastStatus.STABLE_NO_TREND -> {
                    Text(
                        text = "وزن شما در ۷ روز گذشته تقریباً ثابت مانده است (نرخ تغییر نزدیک به صفر). با ثبت وزن‌های بعدی و تداوم کسری یا مازاد کالری، تاریخ رسیدن به هدف محاسبه می‌شود.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                ForecastStatus.INSUFFICIENT_DATA -> {
                    Text(
                        text = "برای فعال شدن نمودار پیش‌بینی و تخمین تاریخ رسیدن به وزن هدف بر اساس روند ۷ روز اخیر، حداقل ۲ وزن در روزهای مختلف ثبت کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )
                }
            }
        }
    }
}

private data class ForecastCardStyle(
    val bg: Color,
    val border: Color,
    val accent: Color,
    val badge: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)

@Composable
private fun LegendItemDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
    }
}

@Composable
private fun LegendItemDash(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(13.dp)
                .height(3.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
    }
}
