package com.example.ui.components

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingFlat
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.graphics.toArgb
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDark
import com.example.ui.theme.EmeraldHeroEnd
import com.example.ui.theme.EmeraldHeroStart
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.OnBrandWhite
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.SuccessContainer
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningCrimson
import com.example.utils.BiweeklyWeighInSchedule
import com.example.utils.BiweeklyWeightScheduler
import com.example.utils.JalaliCalendar
import com.example.utils.LocalAppLanguage
import com.example.utils.NutritionCalculator
import com.example.utils.PersianTextUtils
import com.example.utils.fmtDec
import com.example.utils.fmtInt
import com.example.utils.formatLocalizedFullDate
import com.example.utils.formatLocalizedShortDate
import com.example.utils.tr
import com.example.utils.trLang
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Samsung Health-inspired Weight Check-In Dialog with an interactive horizontal ruler dial,
 * +/- 0.1 kg tactile steppers, live BMI calculation, delta comparison vs previous weight,
 * and strict non-dismissible enforcement when [isMandatory] is true (biweekly check-in).
 */
@Composable
fun SamsungHealthWeightDialog(
    initialWeightKg: Double,
    previousWeightKg: Double?,
    targetWeightKg: Double,
    heightCm: Double,
    initialDateKey: String,
    isMandatory: Boolean,
    scheduledWeekdayLabel: String = "",
    onDismiss: () -> Unit,
    onSave: (dateKey: String, weightKg: Double, note: String) -> Unit
) {
    val clampedInitial = ((initialWeightKg.coerceIn(30.0, 250.0) * 10.0).roundToInt() / 10.0)
    var weightKg by remember(initialWeightKg) { mutableDoubleStateOf(clampedInitial) }
    var selectedDateKey by remember(initialDateKey) { mutableStateOf(initialDateKey) }
    var note by remember { mutableStateOf("") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showManualTyping by remember { mutableStateOf(false) }
    var manualText by remember(clampedInitial) { mutableStateOf(clampedInitial.toString().removeSuffix(".0")) }

    val lang = LocalAppLanguage.current
    val haptic = LocalHapticFeedback.current
    val liveBmi = remember(weightKg, heightCm) {
        NutritionCalculator.calculateBmi(weightKg, heightCm)
    }
    val deltaVsPrev = previousWeightKg?.let { weightKg - it }
    val distToTarget = weightKg - targetWeightKg

    Dialog(
        onDismissRequest = { if (!isMandatory) onDismiss() },
        properties = DialogProperties(
            dismissOnBackPress = !isMandatory,
            dismissOnClickOutside = !isMandatory,
            usePlatformDefaultWidth = false
        )
    ) {
        if (isMandatory) {
            BackHandler(enabled = true) { /* Mandatory biweekly check-in cannot be skipped */ }
        }

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = PureWhiteSurface,
            tonalElevation = 8.dp,
            shadowElevation = 14.dp,
            border = BorderStroke(
                width = if (isMandatory) 1.5.dp else 1.dp,
                color = if (isMandatory) EmeraldPrimary.copy(alpha = 0.55f) else WarmBorder
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp)
                .widthIn(max = 520.dp)
                .testTag(if (isMandatory) "mandatory_weight_dialog" else "samsung_weight_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Row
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
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(listOf(EmeraldHeroStart, EmeraldHeroEnd))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MonitorWeight,
                                contentDescription = null,
                                tint = OnBrandWhite,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = if (isMandatory) {
                                    tr("ثبت وزن دوهفتگی (الزامی)", "Biweekly Weigh-In (Required)")
                                } else {
                                    tr("ثبت وزن جدید", "Record Weight")
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isMandatory) {
                                    tr(
                                        "موعد وزن‌کشی دوهفتگی ($scheduledWeekdayLabel) فرا رسیده است",
                                        "Your biweekly weigh-in ($scheduledWeekdayLabel) is due"
                                    )
                                } else {
                                    tr(
                                        "خط‌کش را بکشید یا عدد را دقیق تنظیم کنید",
                                        "Slide the ruler or fine-tune by 0.1 kg"
                                    )
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isMandatory) EmeraldPrimary else InkMuted,
                                fontWeight = if (isMandatory) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }

                    if (!isMandatory) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("weight_dialog_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = tr("بستن", "Close"),
                                tint = InkMuted
                            )
                        }
                    } else {
                        Surface(
                            color = SaffronContainer,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = tr("هر ۲ هفته", "Biweekly"),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = SaffronAccent,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                if (isMandatory) {
                    Surface(
                        color = EmeraldContainer.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr(
                                "برای پایش دقیق روند لاغری در نمودار پیشرفت و تحلیل دقیق هوش مصنوعی، ثبت وزن هر دو هفته یک‌بار الزامی است.",
                                "Logging your weight every 2 weeks keeps your progress chart and AI diet report accurate."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldDark,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                // Giant Samsung Health-style Weight Display + +/- 0.1 Steppers
                Surface(
                    color = SoftCreamVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, WarmBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp, horizontal = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = PureWhiteSurface,
                                shape = CircleShape,
                                border = BorderStroke(1.dp, WarmBorder),
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val next = (((weightKg - 0.1) * 10.0).roundToInt() / 10.0).coerceIn(30.0, 250.0)
                                        weightKg = next
                                        manualText = next.toString().removeSuffix(".0")
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    .testTag("weight_ruler_minus_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Remove,
                                        contentDescription = tr("کاهش ۰.۱ کیلوگرم", "Decrease 0.1 kg"),
                                        tint = EmeraldPrimary
                                    )
                                }
                            }

                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        manualText = weightKg.toString().removeSuffix(".0")
                                        showManualTyping = !showManualTyping
                                    }
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = if (lang.isEnglish) {
                                            String.format(java.util.Locale.US, "%.1f", weightKg)
                                        } else {
                                            PersianTextUtils.toPersianDigits(
                                                String.format(java.util.Locale.US, "%.1f", weightKg)
                                            )
                                        },
                                        fontSize = 44.sp,
                                        lineHeight = 48.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = EmeraldDark
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tr("کیلوگرم", "kg"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = InkMuted,
                                        modifier = Modifier.padding(bottom = 6.dp)
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Edit,
                                        contentDescription = null,
                                        tint = InkMuted,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = tr("برای تایپ عددی لمس کنید", "Tap to type exact weight"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted
                                    )
                                }
                            }

                            Surface(
                                color = EmeraldPrimary,
                                shape = CircleShape,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        val next = (((weightKg + 0.1) * 10.0).roundToInt() / 10.0).coerceIn(30.0, 250.0)
                                        weightKg = next
                                        manualText = next.toString().removeSuffix(".0")
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    }
                                    .testTag("weight_ruler_plus_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = tr("افزایش ۰.۱ کیلوگرم", "Increase 0.1 kg"),
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }

                        // Interactive Samsung Health-style Horizontal Ruler Dial
                        HorizontalWeightRuler(
                            weightKg = weightKg,
                            minKg = 30.0,
                            maxKg = 250.0,
                            onWeightChange = { newW ->
                                weightKg = newW
                                manualText = newW.toString().removeSuffix(".0")
                            }
                        )

                        if (showManualTyping) {
                            PersianNumericField(
                                value = manualText,
                                onValueChange = { typed ->
                                    manualText = typed
                                    val parsed = PersianTextUtils.parseDoubleOrNull(typed)
                                    if (parsed != null && parsed in 30.0..250.0) {
                                        weightKg = (parsed * 10.0).roundToInt() / 10.0
                                    }
                                },
                                label = tr("ورود عددی وزن", "Enter weight manually"),
                                suffix = tr("ک‌گ", "kg"),
                                allowDecimal = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("weight_dialog_input")
                            )
                        }
                    }
                }

                // Live Metric Pills (Delta vs Last, Live BMI, Distance to Target)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val deltaText = when {
                        deltaVsPrev == null -> tr("اولین ثبت", "First log")
                        abs(deltaVsPrev) < 0.05 -> tr("بدون تغییر", "No change")
                        else -> if (lang.isEnglish) {
                            "${if (deltaVsPrev > 0) "+" else ""}${fmtDec(deltaVsPrev, 1)} kg"
                        } else {
                            PersianTextUtils.formatSignedWeightDelta(deltaVsPrev)
                        }
                    }
                    val deltaColor = when {
                        deltaVsPrev == null || abs(deltaVsPrev) < 0.05 -> InkMuted
                        (targetWeightKg < (previousWeightKg ?: weightKg) && deltaVsPrev < 0) ||
                            (targetWeightKg > (previousWeightKg ?: weightKg) && deltaVsPrev > 0) -> SuccessGreen
                        else -> SaffronAccent
                    }

                    WeightMetricBadge(
                        label = tr("نسبت به قبل", "vs Previous"),
                        value = deltaText,
                        valueColor = deltaColor,
                        modifier = Modifier.weight(1f)
                    )
                    val bmiStatusEn = when {
                        liveBmi.value < 18.5 -> "Underweight"
                        liveBmi.value < 25.0 -> "Normal"
                        liveBmi.value < 30.0 -> "Overweight"
                        else -> "Obese"
                    }
                    WeightMetricBadge(
                        label = "BMI",
                        value = "${fmtDec(liveBmi.value, 1)} • ${if (lang.isEnglish) bmiStatusEn else liveBmi.label}",
                        valueColor = EmeraldPrimary,
                        modifier = Modifier.weight(1.15f)
                    )
                    WeightMetricBadge(
                        label = tr("تا هدف", "To Target"),
                        value = if (abs(distToTarget) < 0.1) tr("رسیدید!", "Reached!")
                        else "${fmtDec(abs(distToTarget), 1)} ${tr("ک‌گ", "kg")}",
                        valueColor = SaffronAccent,
                        modifier = Modifier.weight(0.95f)
                    )
                }

                // Date Picker Row (Locked to today when mandatory)
                Surface(
                    color = SoftCreamVariant.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !isMandatory) { showDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = if (isMandatory) tr("تاریخ ثبت (امروز)", "Date (Today)") else tr("تاریخ ثبت وزن", "Weigh-in Date"),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted
                            )
                            Text(
                                text = formatLocalizedFullDate(selectedDateKey),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = tr("انتخاب تاریخ", "Pick Date"),
                            tint = if (isMandatory) InkMuted else EmeraldPrimary
                        )
                    }
                }

                // Optional Note
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(tr("یادداشت (مثلاً: ناشتا صبح، بعد ورزش)", "Note (optional, e.g. Morning fasted)")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = WarmBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Save Button
                Button(
                    onClick = {
                        val finalNote = if (isMandatory && note.isBlank()) {
                            trLang(lang, "ثبت وزن دوهفتگی", "Biweekly weigh-in")
                        } else {
                            note.trim()
                        }
                        onSave(selectedDateKey, weightKg, finalNote)
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("weight_dialog_save_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isMandatory) {
                            tr("تأیید و ثبت وزن دوهفتگی", "Save Biweekly Weight")
                        } else {
                            tr("ذخیره وزن", "Save Weight")
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }

    if (showDatePicker && !isMandatory) {
        JalaliDatePickerDialog(
            initialDateKey = selectedDateKey,
            onDismiss = { showDatePicker = false },
            onDateSelected = { picked ->
                selectedDateKey = picked
                showDatePicker = false
            }
        )
    }
}

@Composable
private fun WeightMetricBadge(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SoftCreamVariant.copy(alpha = 0.6f),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted, maxLines = 1)
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1,
                textAlign = TextAlign.Center
            )
        }
    }
}

/**
 * Interactive Samsung Health-style horizontal scale ruler.
 * Drag left/right to smoothly scroll in 0.1 kg steps with haptic tick feedback.
 */
@Composable
fun HorizontalWeightRuler(
    weightKg: Double,
    minKg: Double = 30.0,
    maxKg: Double = 250.0,
    onWeightChange: (Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val pxPerTenthKg = with(density) { 10.dp.toPx() }
    val lang = LocalAppLanguage.current

    // Keep ruler physics strictly LTR so dragging left always increases value cleanly
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        var accumulatedWeight by remember(weightKg) { mutableDoubleStateOf(weightKg) }

        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(82.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(PureWhiteSurface)
                .pointerInput(minKg, maxKg) {
                    detectHorizontalDragGestures(
                        onDragStart = {
                            accumulatedWeight = weightKg
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val prevTenth = (accumulatedWeight * 10.0).roundToInt()
                            val deltaKg = -(dragAmount / pxPerTenthKg) * 0.1
                            accumulatedWeight = (accumulatedWeight + deltaKg).coerceIn(minKg, maxKg)
                            val newTenth = (accumulatedWeight * 10.0).roundToInt()
                            if (newTenth != prevTenth) {
                                if (newTenth % 10 == 0) {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                } else {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                onWeightChange(newTenth / 10.0)
                            }
                        }
                    )
                }
                .testTag("samsung_weight_ruler_canvas")
        ) {
            val rulerPrimary = EmeraldPrimary
            val rulerWhole = EmeraldDark
            val rulerMuted = InkMuted
            val rulerTextArgb = rulerMuted.toArgb()

            val tickPaint = remember(rulerTextArgb) {
                android.graphics.Paint().apply {
                    isAntiAlias = true
                    textAlign = android.graphics.Paint.Align.CENTER
                    textSize = 28f
                    color = rulerTextArgb
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
            }

            Canvas(modifier = Modifier.matchParentSize()) {
                val centerX = size.width / 2f
                val bottomY = size.height - 10.dp.toPx()
                val visibleHalfTenths = ((size.width / 2f) / pxPerTenthKg).toInt() + 2
                val centerTenth = (weightKg * 10.0).roundToInt()
                val minTenth = (minKg * 10.0).roundToInt()
                val maxTenth = (maxKg * 10.0).roundToInt()

                val startTenth = (centerTenth - visibleHalfTenths).coerceAtLeast(minTenth)
                val endTenth = (centerTenth + visibleHalfTenths).coerceAtMost(maxTenth)

                for (t in startTenth..endTenth) {
                    val x = centerX + (t - centerTenth) * pxPerTenthKg
                    val distRatio = (abs(x - centerX) / (size.width / 2f)).coerceIn(0f, 1f)
                    val alpha = (1f - distRatio * 0.78f).coerceIn(0.18f, 1f)

                    val isWhole = t % 10 == 0
                    val isHalf = t % 5 == 0 && !isWhole
                    val tickHeight = when {
                        isWhole -> 30.dp.toPx()
                        isHalf -> 21.dp.toPx()
                        else -> 13.dp.toPx()
                    }
                    val strokeW = when {
                        isWhole -> 2.4.dp.toPx()
                        isHalf -> 1.8.dp.toPx()
                        else -> 1.2.dp.toPx()
                    }
                    val tickColor = when {
                        t == centerTenth -> rulerPrimary
                        isWhole -> rulerWhole.copy(alpha = alpha * 0.8f)
                        else -> rulerMuted.copy(alpha = alpha * 0.55f)
                    }

                    drawLine(
                        color = tickColor,
                        start = Offset(x, bottomY - tickHeight),
                        end = Offset(x, bottomY),
                        strokeWidth = strokeW,
                        cap = StrokeCap.Round
                    )

                    if (isWhole) {
                        val kgVal = t / 10
                        val label = if (lang.isEnglish) kgVal.toString() else PersianTextUtils.formatInt(kgVal)
                        tickPaint.alpha = (alpha * 255).toInt().coerceIn(40, 255)
                        drawContext.canvas.nativeCanvas.drawText(
                            label,
                            x,
                            bottomY - tickHeight - 8.dp.toPx(),
                            tickPaint
                        )
                    }
                }

                // Glowing Center Indicator Needle
                drawLine(
                    color = rulerPrimary,
                    start = Offset(centerX, 6.dp.toPx()),
                    end = Offset(centerX, bottomY + 3.dp.toPx()),
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = rulerPrimary,
                    radius = 5.dp.toPx(),
                    center = Offset(centerX, 8.dp.toPx())
                )
            }
        }
    }
}

/**
 * Dedicated Card allowing the user to pick their Biweekly Weigh-In Weekday (شنبه..جمعه),
 * enable/disable the mandatory biweekly check-in & Android reminder notification,
 * request Android 13+ notification permission, test the notification, and log weight anytime.
 */
@Composable
fun BiweeklyWeighInScheduleCard(
    schedule: BiweeklyWeighInSchedule,
    needsNotificationRuntimePermission: Boolean,
    onSelectWeekday: (Int) -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onNotificationPermissionResult: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onOpenLogWeight: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        onNotificationPermissionResult(granted)
    }

    val weekdayShorts = if (lang.isEnglish) {
        BiweeklyWeightScheduler.WEEKDAY_SHORT_EN
    } else {
        JalaliCalendar.WEEKDAY_SHORT
    }
    val chosenWeekdayName = if (lang.isEnglish) schedule.englishWeekdayName else schedule.persianWeekdayName

    SoftCard(
        borderColor = if (schedule.isDueNow) SaffronAccent.copy(alpha = 0.65f) else EmeraldPrimary.copy(alpha = 0.25f),
        modifier = modifier.testTag("biweekly_weighin_schedule_card")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Master Toggle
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
                            .background(if (schedule.enabled) EmeraldContainer else SoftCreamVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (schedule.enabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                            contentDescription = null,
                            tint = if (schedule.enabled) EmeraldPrimary else InkMuted,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = tr("برنامه وزن‌کشی دوهفتگی", "Biweekly Weigh-In Schedule"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = tr(
                                "هر دو هفته یک‌بار • ثبت اجباری و اعلان یادآور",
                                "Every 2 weeks • Mandatory check-in & reminder"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                    }
                }
                Switch(
                    checked = schedule.enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(checkedTrackColor = EmeraldPrimary),
                    modifier = Modifier.testTag("biweekly_schedule_toggle")
                )
            }

            if (schedule.enabled) {
                // Status Countdown Banner
                val statusBg = if (schedule.isDueNow) WarningContainer else EmeraldContainer.copy(alpha = 0.55f)
                val statusFg = if (schedule.isDueNow) WarningCrimson else EmeraldDark
                Surface(
                    color = statusBg,
                    shape = RoundedCornerShape(14.dp),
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
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = statusFg,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = if (schedule.isDueNow) {
                                        tr("موعد ثبت وزن دوهفتگی فرا رسیده است!", "Biweekly weigh-in is due now!")
                                    } else if (schedule.nextDueDateKey.isNotBlank()) {
                                        tr(
                                            "وزن‌کشی بعدی: $chosenWeekdayName، ${formatLocalizedShortDate(schedule.nextDueDateKey)}",
                                            "Next weigh-in: $chosenWeekdayName, ${formatLocalizedShortDate(schedule.nextDueDateKey)}"
                                        )
                                    } else {
                                        tr("روز انتخابی: $chosenWeekdayName", "Selected day: $chosenWeekdayName")
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = statusFg
                                )
                                Text(
                                    text = if (schedule.isDueNow) {
                                        tr("لطفاً همین الان وزن خود را ثبت کنید", "Please record your weight now")
                                    } else {
                                        tr(
                                            "${fmtInt(schedule.daysUntilNext)} روز دیگر • یادآور ساعت ۰۹:۰۰ صبح",
                                            "In ${fmtInt(schedule.daysUntilNext)} days • Reminder at 09:00 AM"
                                        )
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusFg.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }

                // 7-Day Weekday Selector
                Text(
                    text = tr(
                        "روز هفته برای وزن‌کشی دوهفتگی را انتخاب کنید ($chosenWeekdayName):",
                        "Choose your biweekly weigh-in weekday ($chosenWeekdayName):"
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    weekdayShorts.forEachIndexed { idx, shortLabel ->
                        val selected = schedule.weekdayIndex == idx
                        Surface(
                            color = if (selected) EmeraldPrimary else SoftCreamVariant,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, if (selected) EmeraldPrimary else WarmBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(CircleShape)
                                .clickable { onSelectWeekday(idx) }
                                .testTag("biweekly_weekday_$idx")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = WarmBorder.copy(alpha = 0.65f))

                // Notification Permission & Quick Actions
                if (needsNotificationRuntimePermission && !schedule.hasNotificationPermission) {
                    Button(
                        onClick = {
                            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronAccent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("grant_weight_notification_button")
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr("فعال‌سازی مجوز نوتیفیکیشن یادآور وزن", "Allow Weigh-In Notification Reminders"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onOpenLogWeight,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1.25f)
                                .height(48.dp)
                                .testTag("biweekly_log_weight_now_button")
                        ) {
                            Icon(Icons.Rounded.MonitorWeight, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("ثبت وزن اکنون", "Log Weight Now"), fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onSendTestNotification,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, EmeraldPrimary.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("biweekly_test_notification_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = tr("تست اعلان", "Test Alert"),
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Compact Samsung Health-style Weight Summary & Biweekly Countdown Card for DashboardScreen.
 */
@Composable
fun DashboardWeightQuickCard(
    latestWeightKg: Double,
    previousWeightKg: Double?,
    targetWeightKg: Double,
    schedule: BiweeklyWeighInSchedule,
    onLogWeightClick: () -> Unit,
    onOpenChartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val delta = previousWeightKg?.let { latestWeightKg - it }
    val trendIcon = when {
        delta == null || abs(delta) < 0.05 -> Icons.Rounded.TrendingFlat
        delta < 0 -> Icons.Rounded.TrendingDown
        else -> Icons.Rounded.TrendingUp
    }
    val chosenWeekdayName = if (lang.isEnglish) schedule.englishWeekdayName else schedule.persianWeekdayName

    SoftCard(
        borderColor = if (schedule.isDueNow) SaffronAccent.copy(alpha = 0.6f) else WarmBorder,
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onOpenChartClick)
            .testTag("dashboard_weight_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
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
                        .background(if (schedule.isDueNow) SaffronContainer else EmeraldContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MonitorWeight,
                        contentDescription = null,
                        tint = if (schedule.isDueNow) SaffronAccent else EmeraldPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "${fmtDec(latestWeightKg, 1)} ${tr("ک‌گ", "kg")}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold
                        )
                        if (delta != null && abs(delta) >= 0.05) {
                            Surface(
                                color = SuccessContainer.copy(alpha = 0.75f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = trendIcon,
                                        contentDescription = null,
                                        tint = EmeraldDark,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Spacer(modifier = Modifier.width(2.dp))
                                    Text(
                                        text = if (lang.isEnglish) {
                                            "${if (delta > 0) "+" else ""}${fmtDec(delta, 1)}"
                                        } else {
                                            PersianTextUtils.formatSignedWeightDelta(delta)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = EmeraldDark
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = when {
                            !schedule.enabled -> tr(
                                "وزن هدف: ${fmtDec(targetWeightKg, 1)} ک‌گ • برای نمودار لمس کنید",
                                "Target: ${fmtDec(targetWeightKg, 1)} kg • Tap for chart"
                            )
                            schedule.isDueNow -> tr(
                                "امروز موعد ثبت وزن دوهفتگی است!",
                                "Biweekly weigh-in due today!"
                            )
                            else -> tr(
                                "وزن‌کشی بعدی: $chosenWeekdayName (${fmtInt(schedule.daysUntilNext)} روز دیگر)",
                                "Next weigh-in: $chosenWeekdayName (in ${fmtInt(schedule.daysUntilNext)}d)"
                            )
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (schedule.isDueNow) WarningCrimson else InkMuted,
                        fontWeight = if (schedule.isDueNow) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Button(
                onClick = onLogWeightClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (schedule.isDueNow) SaffronAccent else EmeraldPrimary
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                modifier = Modifier
                    .height(44.dp)
                    .testTag("dashboard_log_weight_button")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = tr("ثبت وزن", "Weigh In"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
