package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FoodItem
import com.example.data.FoodUnit
import com.example.data.MealType
import com.example.ui.theme.CarbsColor
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.FatColor
import com.example.ui.theme.InkMuted
import com.example.ui.theme.ProteinColor
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningCrimson
import com.example.utils.LocalAppLanguage
import com.example.utils.MealSuggester
import com.example.utils.MealSuggestion
import com.example.utils.PersianTextUtils
import com.example.utils.fmtInt
import com.example.utils.localizedLabel
import com.example.utils.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealSuggestionCard(
    foods: List<FoodItem>,
    remainingCalories: Int,
    remainingProteinGrams: Double,
    mealBudgets: Map<MealType, Int>,
    consumedByMeal: Map<MealType, Int>,
    onQuickLogSuggestion: (FoodItem, MealType, FoodUnit, Double) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedMeal by remember { mutableStateOf(MealSuggester.defaultMealForCurrentHour()) }
    var pageOffset by remember(selectedMeal, remainingCalories) { mutableIntStateOf(0) }
    var showAllSheet by remember { mutableStateOf(false) }

    val selectedMealGoal = mealBudgets[selectedMeal] ?: 400
    val selectedMealConsumed = consumedByMeal[selectedMeal] ?: 0
    val selectedMealRemaining = selectedMealGoal - selectedMealConsumed

    // Target budget for suggestions: honor both daily remaining and this meal's remaining budget
    val suggestionBudget = when {
        remainingCalories <= 0 -> 0
        selectedMealRemaining >= 80 -> minOf(remainingCalories, selectedMealRemaining)
        else -> remainingCalories
    }

    val allSuggestions = remember(foods, suggestionBudget, selectedMeal, remainingProteinGrams) {
        if (suggestionBudget > 0) {
            MealSuggester.suggestMeals(
                foods = foods,
                remainingCalories = suggestionBudget,
                mealType = selectedMeal,
                remainingProteinGrams = remainingProteinGrams
            )
        } else {
            MealSuggester.suggestUltraLightPicks(foods)
        }
    }

    val displayedSuggestions = remember(allSuggestions, pageOffset) {
        if (allSuggestions.size <= 3) {
            allSuggestions
        } else {
            val start = (pageOffset * 3) % allSuggestions.size
            (0 until 3).map { i -> allSuggestions[(start + i) % allSuggestions.size] }
        }
    }

    SoftCard(
        modifier = modifier.testTag("meal_suggestion_card"),
        borderColor = EmeraldPrimary.copy(alpha = 0.28f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header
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
                            .background(SaffronContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = SaffronAccent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    val lang = LocalAppLanguage.current
                    Column {
                        Text(
                            text = tr("پیشنهاد وعده هوشمند", "Smart Meal Suggestions"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (remainingCalories > 0) {
                                tr(
                                    "سهم مناسب هر وعده و غذاهای متناسب با کالری باقیمانده",
                                    "Per-meal targets & foods matching your remaining calories"
                                )
                            } else {
                                tr("سقف کالری امروز تکمیل شده؛ گزینه‌های بسیار سبک:", "Daily calorie goal reached; ultra-light picks:")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (remainingCalories > 0) EmeraldPrimary else WarningCrimson,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (allSuggestions.size > 3) {
                    IconButton(
                        onClick = { pageOffset += 1 },
                        modifier = Modifier.testTag("meal_suggestion_refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = tr("پیشنهادهای جدید", "Refresh suggestions"),
                            tint = EmeraldPrimary
                        )
                    }
                }
            }

            // Meal Selector Pills with per-meal recommended calorie target displayed right on each bar
            val activeLang = LocalAppLanguage.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MealType.entries.forEach { meal ->
                    val active = selectedMeal == meal
                    val mealTarget = mealBudgets[meal] ?: 0
                    val mealUsed = consumedByMeal[meal] ?: 0
                    val isMealFull = mealUsed >= mealTarget && mealTarget > 0

                    Surface(
                        color = if (active) EmeraldPrimary else SoftCreamVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = if (!active && isMealFull) BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { selectedMeal = meal }
                            .testTag("suggestion_meal_${meal.key}")
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = meal.localizedLabel(activeLang),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${fmtInt(mealTarget)} ${tr("کالری", "kcal")}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f) else EmeraldPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Selected Meal Recommended Calorie Breakdown & Progress Bar
            val mealRatio = (selectedMealConsumed.toFloat() / selectedMealGoal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
            val animatedMealProgress by animateFloatAsState(
                targetValue = mealRatio,
                animationSpec = spring(stiffness = Spring.StiffnessLow),
                label = "selected_meal_budget_bar"
            )
            val isOverMeal = selectedMealConsumed > selectedMealGoal
            val selectedMealName = selectedMeal.localizedLabel(activeLang)

            Surface(
                color = if (isOverMeal) WarningContainer.copy(alpha = 0.55f) else EmeraldContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(
                                "سهم پیشنهادی $selectedMealName: ${fmtInt(selectedMealGoal)} کالری",
                                "$selectedMealName Target: ${fmtInt(selectedMealGoal)} kcal"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isOverMeal) WarningCrimson else EmeraldPrimary
                        )
                        Text(
                            text = if (selectedMealRemaining > 0) {
                                tr("${fmtInt(selectedMealRemaining)} باقیمانده", "${fmtInt(selectedMealRemaining)} left")
                            } else {
                                tr("تکمیل شده", "Done")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isOverMeal) WarningCrimson else SaffronAccent
                        )
                    }
                    LinearProgressIndicator(
                        progress = { animatedMealProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        color = if (isOverMeal) WarningCrimson else EmeraldPrimary,
                        trackColor = PureWhiteSurface.copy(alpha = 0.8f),
                        strokeCap = StrokeCap.Round
                    )
                    Text(
                        text = tr(
                            "مصرف‌شده در $selectedMealName: ${fmtInt(selectedMealConsumed)} از ${fmtInt(selectedMealGoal)} کالری",
                            "Logged for $selectedMealName: ${fmtInt(selectedMealConsumed)} / ${fmtInt(selectedMealGoal)} kcal"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )
                }
            }

            if (remainingCalories <= 0) {
                Surface(
                    color = WarningContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "به سقف کالری روزانه رسیده‌اید. در صورت احساس گرسنگی می‌توانید یکی از این خوراکی‌های کم‌کالری را انتخاب کنید.",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarningCrimson,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            // Suggestion Rows
            if (displayedSuggestions.isEmpty()) {
                Surface(
                    color = SoftCreamVariant.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "برای این مقدار کالری باقیمانده پیشنهادی یافت نشد. می‌توانید از تب ثبت غذا مقدار دلخواه (مثلاً بر حسب گرم) وارد کنید.",
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    displayedSuggestions.forEach { item ->
                        SuggestionItemRow(
                            suggestion = item,
                            onLogClick = {
                                onQuickLogSuggestion(item.food, selectedMeal, item.unit, item.quantity)
                            }
                        )
                    }
                }

                if (allSuggestions.size > 3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(
                                "${fmtInt(allSuggestions.size)} غذای متناسب برای $selectedMealName",
                                "${fmtInt(allSuggestions.size)} picks for $selectedMealName"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
                        )
                        TextButton(
                            onClick = { showAllSheet = true },
                            modifier = Modifier.testTag("meal_suggestion_see_all_button")
                        ) {
                            Text(
                                text = tr("مشاهده همه", "See All"),
                                color = EmeraldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    // Full Matching Suggestions ModalBottomSheet
    if (showAllSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        var filterText by remember { mutableStateOf("") }

        val filteredList = remember(allSuggestions, filterText) {
            val norm = PersianTextUtils.normalizePersian(filterText)
            if (norm.isEmpty()) allSuggestions
            else allSuggestions.filter {
                PersianTextUtils.normalizePersian(it.food.name).contains(norm) ||
                    PersianTextUtils.normalizePersian(it.food.category).contains(norm)
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showAllSheet = false },
            sheetState = sheetState,
            containerColor = PureWhiteSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "پیشنهادهای ${selectedMeal.label}",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = EmeraldPrimary
                        )
                        Text(
                            text = if (suggestionBudget > 0) {
                                "${PersianTextUtils.formatInt(filteredList.size)} غذا تا سقف ${PersianTextUtils.formatInt(suggestionBudget)} کالری (سهم ${selectedMeal.label}: ${PersianTextUtils.formatInt(selectedMealGoal)})"
                            } else {
                                "گزینه‌های بسیار سبک و کم‌کالری"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted
                        )
                    }
                    IconButton(onClick = { showAllSheet = false }) {
                        Icon(Icons.Rounded.Close, contentDescription = "بستن")
                    }
                }

                // Meal Switcher inside Sheet with calorie budgets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MealType.entries.forEach { meal ->
                        val active = selectedMeal == meal
                        val target = mealBudgets[meal] ?: 0
                        Surface(
                            color = if (active) EmeraldPrimary else SoftCreamVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedMeal = meal }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = meal.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = PersianTextUtils.formatInt(target),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f) else EmeraldPrimary
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = filterText,
                    onValueChange = { filterText = it },
                    placeholder = { Text("فیلتر در پیشنهادها (مثلاً مرغ، آش، سالاد...)") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = EmeraldPrimary) },
                    trailingIcon = {
                        if (filterText.isNotEmpty()) {
                            IconButton(onClick = { filterText = "" }) {
                                Icon(Icons.Rounded.Close, contentDescription = "پاک کردن")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = WarmBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 24.dp)
                ) {
                    items(filteredList, key = { "${it.food.id}_${it.quantity}" }) { item ->
                        SuggestionItemRow(
                            suggestion = item,
                            onLogClick = {
                                onQuickLogSuggestion(item.food, selectedMeal, item.unit, item.quantity)
                                showAllSheet = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionItemRow(
    suggestion: MealSuggestion,
    onLogClick: () -> Unit
) {
    val badgeBg = when (suggestion.fitBadge) {
        "پروتئین بالا" -> EmeraldContainer
        "پیشنهاد عالی" -> SaffronContainer
        else -> SoftCreamVariant
    }
    val badgeText = when (suggestion.fitBadge) {
        "پروتئین بالا" -> ProteinColor
        "پیشنهاد عالی" -> SaffronAccent
        else -> InkMuted
    }

    Surface(
        color = SoftCreamVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, WarmBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = suggestion.food.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        color = badgeBg,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = suggestion.fitBadge,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeText,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = "${PersianTextUtils.formatDecimal(suggestion.quantity, 1)} ${suggestion.unit.label} • ${PersianTextUtils.formatInt(suggestion.calories)} کالری",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = EmeraldPrimary
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "پروتئین ${PersianTextUtils.formatDecimal(suggestion.protein, 1)}گ",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = ProteinColor
                    )
                    Text(
                        text = "کربو ${PersianTextUtils.formatDecimal(suggestion.carbs, 1)}گ",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = CarbsColor
                    )
                    Text(
                        text = "چربی ${PersianTextUtils.formatDecimal(suggestion.fat, 1)}گ",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = FatColor
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Surface(
                color = EmeraldPrimary,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onLogClick)
                    .testTag("suggestion_log_${suggestion.food.id}")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "ثبت ${suggestion.food.name}",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = tr("ثبت", "Log"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}
