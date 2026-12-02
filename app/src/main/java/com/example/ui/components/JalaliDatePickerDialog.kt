package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.PureWhiteSurface
import com.example.utils.JalaliCalendar
import com.example.utils.PersianTextUtils

@Composable
fun JalaliDatePickerDialog(
    initialDateKey: String,
    onDismiss: () -> Unit,
    onDateSelected: (String) -> Unit
) {
    val initialJalali = remember(initialDateKey) { JalaliCalendar.dateKeyToJalali(initialDateKey) }
    var viewYear by remember { mutableIntStateOf(initialJalali.year) }
    var viewMonth by remember { mutableIntStateOf(initialJalali.month) }
    val todayKey = remember { JalaliCalendar.getTodayDateKey() }

    val daysInMonth = JalaliCalendar.getJalaliMonthLength(viewYear, viewMonth)
    val firstDayKey = JalaliCalendar.jalaliToDateKey(viewYear, viewMonth, 1)
    val startOffset = JalaliCalendar.getPersianWeekdayIndex(firstDayKey)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhiteSurface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = {
                    if (viewMonth == 1) {
                        viewYear -= 1
                        viewMonth = 12
                    } else {
                        viewMonth -= 1
                    }
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = "ماه قبل"
                    )
                }
                Text(
                    text = JalaliCalendar.formatMonthYear(viewYear, viewMonth),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = {
                    if (viewMonth == 12) {
                        viewYear += 1
                        viewMonth = 1
                    } else {
                        viewMonth += 1
                    }
                }) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = "ماه بعد"
                    )
                }
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    JalaliCalendar.WEEKDAY_SHORT.forEach { dayName ->
                        Text(
                            text = dayName,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = InkMuted
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                val totalCells = startOffset + daysInMonth
                val rows = (totalCells + 6) / 7
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        for (c in 0 until 7) {
                            val cellIndex = r * 7 + c
                            val dayNum = cellIndex - startOffset + 1
                            if (dayNum in 1..daysInMonth) {
                                val cellKey = JalaliCalendar.jalaliToDateKey(viewYear, viewMonth, dayNum)
                                val isSelected = cellKey == initialDateKey
                                val isToday = cellKey == todayKey
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .aspectRatio(1f)
                                        .padding(2.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSelected -> EmeraldPrimary
                                                isToday -> EmeraldContainer
                                                else -> Color.Transparent
                                            }
                                        )
                                        .clickable { onDateSelected(cellKey) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = PersianTextUtils.formatInt(dayNum),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                            isToday -> EmeraldPrimary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onDateSelected(todayKey) }) {
                Text("برو به امروز", color = EmeraldPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = InkMuted)
            }
        }
    )
}
