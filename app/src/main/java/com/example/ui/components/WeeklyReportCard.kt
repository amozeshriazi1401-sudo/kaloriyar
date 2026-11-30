package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CautionAmber
import com.example.ui.theme.CautionContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningCrimson
import com.example.utils.DayAdherenceStatus
import com.example.utils.PersianTextUtils
import com.example.utils.WeeklyReport

@Composable
fun WeeklyReportCard(
    report: WeeklyReport,
    modifier: Modifier = Modifier
) {
    val animatedAdherence by animateFloatAsState(
        targetValue = (report.adherencePercent / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "weekly_adherence_bar"
    )

    val tierAccent = when (report.tier) {
        3 -> SuccessGreen
        2 -> EmeraldPrimary
        1 -> SaffronAccent
        else -> InkMuted
    }

    val tierBg = when (report.tier) {
        3 -> SuccessContainer
        2 -> EmeraldContainer
        1 -> SaffronContainer
        else -> SoftCreamVariant
    }

    SoftCard(
        modifier = modifier.testTag("weekly_report_card"),
        borderColor = tierAccent.copy(alpha = 0.28f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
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
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tierBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (report.tier == 3) Icons.Rounded.EmojiEvents else Icons.Rounded.Insights,
                            contentDescription = null,
                            tint = tierAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "گزارش هفتگی (۷ روز گذشته)",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = report.statusTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = tierAccent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    color = tierBg,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = "${PersianTextUtils.formatInt(report.adherencePercent)}٪ پایبندی",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = tierAccent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Key Metrics: 7-Day Average Calories & Adherence Days
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = SoftCreamVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = SaffronAccent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "میانگین کالری",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (report.loggedDaysCount > 0) {
                                "${PersianTextUtils.formatInt(report.averageCalories)} کالری"
                            } else {
                                "—"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "هدف: ${PersianTextUtils.formatInt(report.averageGoalCalories)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                }

                Surface(
                    color = SoftCreamVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "روزهای منطبق با هدف",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${PersianTextUtils.formatInt(report.onTargetDaysCount)} از ${PersianTextUtils.formatInt(report.loggedDaysCount)} روز",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = tierAccent
                        )
                        Text(
                            text = "ثبت‌شده در هفته: ${PersianTextUtils.formatInt(report.loggedDaysCount)} روز",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                }
            }

            // Adherence Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                LinearProgressIndicator(
                    progress = { animatedAdherence },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = tierAccent,
                    trackColor = SoftCreamVariant,
                    strokeCap = StrokeCap.Round
                )
            }

            // 7-Day Visual Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                report.days.forEach { day ->
                    val (bg, fg) = when (day.status) {
                        DayAdherenceStatus.ON_TARGET -> SuccessContainer to SuccessGreen
                        DayAdherenceStatus.NEAR_LIMIT -> CautionContainer to SaffronAccent
                        DayAdherenceStatus.OVER_LIMIT -> WarningContainer to WarningCrimson
                        DayAdherenceStatus.NO_DATA -> SoftCreamVariant.copy(alpha = 0.7f) to InkMuted
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(bg),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = day.shortWeekday,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = fg
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(
                                    when (day.status) {
                                        DayAdherenceStatus.ON_TARGET -> SuccessGreen
                                        DayAdherenceStatus.NEAR_LIMIT -> CautionAmber
                                        DayAdherenceStatus.OVER_LIMIT -> WarningCrimson
                                        DayAdherenceStatus.NO_DATA -> Color.Transparent
                                    }
                                )
                        )
                    }
                }
            }

            // Tailored Motivational Message Box
            Surface(
                color = tierBg.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = tierAccent,
                        modifier = Modifier
                            .padding(top = 2.dp)
                            .size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = report.motivationalMessage,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Start
                    )
                }
            }
        }
    }
}
