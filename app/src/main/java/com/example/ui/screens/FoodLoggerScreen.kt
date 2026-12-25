package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.CustomFoodInput
import com.example.data.FOOD_CATEGORIES
import com.example.data.FoodItem
import com.example.data.FoodUnit
import com.example.data.MealType
import com.example.ui.components.FoodJsonEditDialog
import com.example.ui.components.MicronutrientDraft
import com.example.ui.components.MicronutrientFieldsSection
import com.example.ui.components.PersianNumericField
import com.example.ui.components.SmartFoodImportDialog
import com.example.ui.components.SoftCard
import com.example.ui.theme.CarbsColor
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.FatColor
import com.example.ui.theme.InkMuted
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.ProteinColor
import com.example.ui.theme.PureWhiteSurface
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SaffronContainer
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.WarmBorder
import com.example.ui.theme.WarningContainer
import com.example.ui.theme.WarningCrimson
import com.example.utils.FoodExportHelper
import com.example.utils.LocalAppLanguage
import com.example.utils.MealSuggester
import com.example.utils.MealSuggestion
import com.example.utils.NutritionCalculator
import com.example.utils.PersianTextUtils
import com.example.utils.fmtInt
import com.example.utils.localizedLabel
import com.example.utils.tr
import com.example.viewmodel.KaloriYarUiState
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class FoodSubTab(val labelFa: String, val labelEn: String) {
    ALL("همه غذاها", "All"),
    SMART("پیشنهاد هوشمند", "Smart"),
    FAVORITES("محبوب‌ها", "Favorites"),
    MINE("غذاهای من", "My Foods")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodLoggerScreen(
    uiState: KaloriYarUiState,
    selectedMeal: MealType,
    onSelectMeal: (MealType) -> Unit,
    onLogFood: (FoodItem, MealType, FoodUnit, Double) -> Unit,
    onLogQuickAdd: (String, MealType, Int, Double, Double, Double) -> Unit,
    onSaveCustomFood: (CustomFoodInput) -> Unit,
    onSaveSmartFoods: (List<CustomFoodInput>, MealType?) -> Unit = { list, _ -> list.forEach(onSaveCustomFood) },
    onUpdateFoodItem: (String, CustomFoodInput) -> Unit = { _, _ -> },
    onResetBuiltInFood: (String) -> Unit = {},
    onDeleteCustomFood: (String) -> Unit,
    onDeleteBuiltInFood: (String) -> Unit = {},
    onRestoreDeletedBuiltInFoods: () -> Unit = {},
    onToggleFavorite: (String) -> Unit,
    onCopyFromYesterday: (MealType?) -> Unit,
    onShowMessage: (String) -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("همه") }
    var activeSubTab by remember { mutableStateOf(FoodSubTab.ALL) }
    var activeFoodForModal by remember { mutableStateOf<FoodItem?>(null) }
    var editingFoodForJson by remember { mutableStateOf<FoodItem?>(null) }
    var pendingDeleteFood by remember { mutableStateOf<FoodItem?>(null) }
    var showQuickAddDialog by remember { mutableStateOf(false) }
    var showCustomFoodDialog by remember { mutableStateOf(false) }
    var showSmartAiImportDialog by remember { mutableStateOf(false) }
    var smartDialogInitialTab by remember { mutableStateOf(0) }
    var smartDialogAutoPickFile by remember { mutableStateOf(false) }
    var showCopyDialog by remember { mutableStateOf(false) }
    var pendingExportFoods by remember { mutableStateOf<List<FoodItem>>(emptyList()) }

    val screenContext = LocalContext.current
    val screenLang = LocalAppLanguage.current
    val coroutineScope = rememberCoroutineScope()

    val exportFoodsFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val foodsToSave = pendingExportFoods
        if (uri != null && foodsToSave.isNotEmpty()) {
            coroutineScope.launch {
                val saved = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = FoodExportHelper.exportFoodsToJson(foodsToSave)
                        screenContext.contentResolver.openOutputStream(uri)?.use { stream ->
                            stream.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("OutputStream was null")
                        true
                    }.getOrDefault(false)
                }
                if (saved) {
                    onShowMessage(
                        if (screenLang.isEnglish) {
                            "Exported ${foodsToSave.size} foods with full nutrition info as JSON"
                        } else {
                            "فایل کامل ${PersianTextUtils.formatInt(foodsToSave.size)} غذا با کل اطلاعات غذایی ذخیره شد"
                        }
                    )
                } else {
                    onShowMessage(
                        if (screenLang.isEnglish) "Could not save food export file"
                        else "خطا در ذخیره فایل خروجی غذاها"
                    )
                }
            }
        }
    }

    val summary = uiState.selectedDaySummary
    val mealBudgets = remember(summary.effectiveGoalCalories) {
        NutritionCalculator.calculateMealBudgets(summary.effectiveGoalCalories)
    }
    val consumedByMeal = remember(summary.foodLogs) {
        MealType.entries.associateWith { meal ->
            summary.foodLogs.filter { it.mealType == meal.key }.sumOf { it.calories }
        }
    }
    val selectedMealGoal = mealBudgets[selectedMeal] ?: 400
    val selectedMealConsumed = consumedByMeal[selectedMeal] ?: 0
    val selectedMealRemaining = selectedMealGoal - selectedMealConsumed
    val dailyProteinGoal = summary.proteinGoalGrams.takeIf { it > 0 } ?: uiState.targets.proteinGrams
    val remainingProtein = (dailyProteinGoal - summary.proteinGrams).coerceAtLeast(0.0)
    val suggestionBudget = when {
        summary.remainingCalories <= 0 -> 0
        selectedMealRemaining >= 80 -> minOf(summary.remainingCalories, selectedMealRemaining)
        else -> summary.remainingCalories
    }

    val smartSuggestions = remember(
        uiState.allFoods,
        suggestionBudget,
        selectedMeal,
        remainingProtein,
        searchQuery,
        selectedCategory
    ) {
        val baseSuggestions = if (suggestionBudget > 0) {
            MealSuggester.suggestMeals(
                foods = uiState.allFoods,
                remainingCalories = suggestionBudget,
                mealType = selectedMeal,
                remainingProteinGrams = remainingProtein,
                onlyPreferredCategories = selectedCategory == "همه"
            )
        } else {
            MealSuggester.suggestUltraLightPicks(uiState.allFoods)
        }

        val normalizedQuery = PersianTextUtils.normalizePersian(searchQuery)
        baseSuggestions.filter { item ->
            val catOk = selectedCategory == "همه" || item.food.category == selectedCategory
            val queryOk = normalizedQuery.isEmpty() ||
                PersianTextUtils.normalizePersian(item.food.name).contains(normalizedQuery) ||
                PersianTextUtils.normalizePersian(item.food.category).contains(normalizedQuery)
            catOk && queryOk
        }
    }

    val filteredFoods = remember(
        uiState.allFoods,
        uiState.favoriteFoodIds,
        searchQuery,
        selectedCategory,
        activeSubTab
    ) {
        val baseList = when (activeSubTab) {
            FoodSubTab.ALL -> uiState.allFoods
            FoodSubTab.SMART -> emptyList()
            FoodSubTab.FAVORITES -> uiState.allFoods.filter { uiState.favoriteFoodIds.contains(it.id) }
            FoodSubTab.MINE -> uiState.customFoods
        }

        val normalizedQuery = PersianTextUtils.normalizePersian(searchQuery)
        baseList.filter { food ->
            val catOk = selectedCategory == "همه" || food.category == selectedCategory
            val queryOk = normalizedQuery.isEmpty() ||
                PersianTextUtils.normalizePersian(food.name).contains(normalizedQuery) ||
                PersianTextUtils.normalizePersian(food.category).contains(normalizedQuery)
            catOk && queryOk
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header & Utility Actions
            val lang = LocalAppLanguage.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("ثبت غذای ایرانی", "Log Food"),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = EmeraldPrimary
                )
                Text(
                    text = "${fmtInt(uiState.allFoods.size)} ${tr("غذا", "foods")}",
                    style = MaterialTheme.typography.labelMedium,
                    color = InkMuted
                )
            }

            // Meal Selector Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                MealType.entries.forEach { meal ->
                    val active = meal == selectedMeal
                    Surface(
                        color = if (active) EmeraldPrimary else PureWhiteSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (active) EmeraldPrimary else WarmBorder),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectMeal(meal) }
                            .testTag("food_meal_selector_${meal.key}")
                    ) {
                        Text(
                            text = meal.localizedLabel(lang),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    }
                }
            }

            // Smart AI Link Import & Direct Batch JSON File Import Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    color = SaffronContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SaffronAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            smartDialogInitialTab = 0
                            smartDialogAutoPickFile = false
                            showSmartAiImportDialog = true
                        }
                        .testTag("food_smart_ai_import_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = SaffronAccent,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("ثبت هوشمند (AI)", "Smart AI Link"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tr("از لینک سایت و پرامپت", "URL link → prompt"),
                                style = MaterialTheme.typography.labelSmall,
                                color = InkMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Surface(
                    color = EmeraldContainer,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                            smartDialogInitialTab = 1
                            smartDialogAutoPickFile = true
                            showSmartAiImportDialog = true
                        }
                        .testTag("food_batch_json_file_import_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.UploadFile,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(7.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("ورود فایل JSON", "Import JSON File"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = OnEmeraldContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = tr("افزودن گروهی از فایل", "Bulk add from file"),
                                style = MaterialTheme.typography.labelSmall,
                                color = OnEmeraldContainer.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Quick Action Pills: Quick Add, Custom Food, Copy Yesterday
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                UtilityPillButton(
                    label = tr("ثبت سریع", "Quick Add"),
                    icon = Icons.Rounded.Bolt,
                    onClick = { showQuickAddDialog = true },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("food_quick_add_button")
                )
                UtilityPillButton(
                    label = tr("غذای سفارشی", "Custom Food"),
                    icon = Icons.Rounded.Add,
                    onClick = { showCustomFoodDialog = true },
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("food_custom_create_button")
                )
                UtilityPillButton(
                    label = tr("خروجی / کپی", "Export / Copy"),
                    icon = Icons.Rounded.Download,
                    onClick = { showCopyDialog = true },
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("food_copy_names_button")
                )
            }

            // Search Bar with Persian Normalization
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        tr(
                            "جستجوی غذا و میوه (قورمه‌سبزی، سیب‌پلو، انبه، سنگک...)",
                            "Search foods & fruits (Sib-Polo, Mango, Sangak...)"
                        )
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = EmeraldPrimary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = tr("پاک کردن جستجو", "Clear search"))
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = WarmBorder,
                    focusedContainerColor = PureWhiteSurface,
                    unfocusedContainerColor = PureWhiteSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("food_search_input")
            )

            // Sub-tabs: All / Smart Suggestions / Recent / Favorites / My Foods
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(FoodSubTab.entries) { tab ->
                    val selected = activeSubTab == tab
                    val isSmartTab = tab == FoodSubTab.SMART
                    val selectedBg = if (isSmartTab) EmeraldContainer else SaffronContainer
                    val selectedFg = if (isSmartTab) EmeraldPrimary else SaffronAccent
                    Surface(
                        color = if (selected) selectedBg else PureWhiteSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            width = if (selected) 1.3.dp else 1.dp,
                            color = if (selected) selectedFg else WarmBorder
                        ),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { activeSubTab = tab }
                            .testTag("food_subtab_${tab.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 9.dp, horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            if (isSmartTab) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (selected) EmeraldPrimary else SaffronAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                            } else if (tab == FoodSubTab.FAVORITES) {
                                Icon(
                                    imageVector = Icons.Rounded.Star,
                                    contentDescription = null,
                                    tint = SaffronAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                            Text(
                                text = if (lang.isEnglish) tab.labelEn else tab.labelFa,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) selectedFg else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Category Filter Chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(FOOD_CATEGORIES) { category ->
                    val selected = selectedCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = category },
                        label = {
                            Text(
                                text = category,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldPrimary
                        )
                    )
                }
            }

            // Food List or Smart Meal Suggestions
            if (activeSubTab == FoodSubTab.SMART) {
                val selectedMealLabel = selectedMeal.localizedLabel(lang)
                val mealRatio = (selectedMealConsumed.toFloat() / selectedMealGoal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                val isOverMeal = selectedMealConsumed > selectedMealGoal

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    // Meal Budget Summary Card
                    item(key = "smart_meal_budget_header") {
                        SoftCard(
                            containerColor = if (summary.remainingCalories <= 0 || isOverMeal) WarningContainer else EmeraldContainer,
                            borderColor = if (summary.remainingCalories <= 0 || isOverMeal) WarningCrimson.copy(alpha = 0.35f) else EmeraldPrimary.copy(alpha = 0.3f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tr(
                                            "پیشنهادهای هوشمند برای $selectedMealLabel",
                                            "Smart Picks for $selectedMealLabel"
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (summary.remainingCalories <= 0 || isOverMeal) WarningCrimson else OnEmeraldContainer
                                    )
                                    Surface(
                                        color = PureWhiteSurface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, WarmBorder)
                                    ) {
                                        Text(
                                            text = if (selectedMealRemaining > 0) {
                                                tr("${fmtInt(selectedMealRemaining)} کالری مانده", "${fmtInt(selectedMealRemaining)} left")
                                            } else {
                                                tr("سهم تکمیل شد", "Goal reached")
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isOverMeal) WarningCrimson else EmeraldPrimary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }

                                LinearProgressIndicator(
                                    progress = { mealRatio },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(6.dp)),
                                    color = if (isOverMeal) WarningCrimson else EmeraldPrimary,
                                    trackColor = PureWhiteSurface,
                                    strokeCap = StrokeCap.Round
                                )

                                Text(
                                    text = if (summary.remainingCalories > 0) {
                                        tr(
                                            "سهم $selectedMealLabel: ${fmtInt(selectedMealConsumed)} از ${fmtInt(selectedMealGoal)} کالری • باقیمانده کل روز: ${fmtInt(summary.remainingCalories)} کالری",
                                            "$selectedMealLabel: ${fmtInt(selectedMealConsumed)} / ${fmtInt(selectedMealGoal)} kcal • Daily left: ${fmtInt(summary.remainingCalories)} kcal"
                                        )
                                    } else {
                                        tr(
                                            "سقف کالری امروز تکمیل شده؛ گزینه‌های بسیار سبک و کم‌کالری نمایش داده می‌شوند:",
                                            "Daily calorie limit reached; showing ultra-light picks:"
                                        )
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (summary.remainingCalories <= 0) WarningCrimson else OnEmeraldContainer
                                )
                            }
                        }
                    }

                    if (smartSuggestions.isEmpty()) {
                        item(key = "smart_meal_empty") {
                            SoftCard(modifier = Modifier.padding(top = 4.dp)) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = InkMuted,
                                        modifier = Modifier.size(34.dp)
                                    )
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = tr(
                                            "پیشنهادی با این فیلتر یافت نشد",
                                            "No smart suggestions match this filter"
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = tr(
                                            "فیلتر دسته یا متن جستجو را پاک کنید، یا از تب «همه غذاها» مقدار دلخواه بر حسب گرم وارد کنید.",
                                            "Clear the search or category filter, or switch to All Foods to log a custom portion."
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkMuted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(smartSuggestions, key = { "smart_${it.food.id}_${it.quantity}" }) { suggestion ->
                            SmartLoggerSuggestionCard(
                                suggestion = suggestion,
                                isFavorite = uiState.favoriteFoodIds.contains(suggestion.food.id),
                                onCardClick = { activeFoodForModal = suggestion.food },
                                onEditJsonClick = { editingFoodForJson = suggestion.food },
                                onQuickLogClick = {
                                    onLogFood(suggestion.food, selectedMeal, suggestion.unit, suggestion.quantity)
                                },
                                onToggleFavorite = { onToggleFavorite(suggestion.food.id) }
                            )
                        }
                    }
                }
            } else if (filteredFoods.isEmpty()) {
                SoftCard(modifier = Modifier.padding(top = 8.dp)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestaurantMenu,
                            contentDescription = null,
                            tint = InkMuted,
                            modifier = Modifier.size(36.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "غذایی مطابق فیلتر شما یافت نشد",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "می‌توانید عبارت دیگری جستجو کنید یا از «غذای سفارشی» و «ثبت سریع» استفاده کنید.",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(filteredFoods, key = { it.id }) { food ->
                        val isFav = uiState.favoriteFoodIds.contains(food.id)
                        val isEditedBuiltIn = uiState.editedBuiltInFoodIds.contains(food.id)
                        val defaultUnit = food.units.firstOrNull { it.label == food.defaultUnit } ?: food.units.first()
                        val isGramDefault = defaultUnit.label == "گرم"
                        val displayCals = if (isGramDefault) {
                            food.per100g.calories.roundToInt()
                        } else {
                            ((food.per100g.calories * defaultUnit.grams) / 100.0).roundToInt()
                        }
                        val subtitleUnit = if (isGramDefault) {
                            "${food.category} • هر ۱۰۰ گرم"
                        } else {
                            "${food.category} • هر ۱ ${defaultUnit.label} (${PersianTextUtils.formatDecimal(defaultUnit.grams, 0)} گرم)"
                        }

                        SoftCard(
                            modifier = Modifier
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { activeFoodForModal = food }
                                .testTag("food_item_${food.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = food.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (isEditedBuiltIn) {
                                            Surface(
                                                color = SaffronContainer,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = tr("ویرایش‌شده", "Edited"),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = SaffronAccent,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                        Surface(
                                            color = EmeraldContainer,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .clickable { editingFoodForJson = food }
                                                .testTag("edit_food_json_${food.id}")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = tr("ویرایش JSON غذا", "Edit Food JSON"),
                                                    tint = EmeraldPrimary,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = subtitleUnit,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkMuted
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Surface(
                                        color = EmeraldContainer,
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(
                                            text = "${PersianTextUtils.formatInt(displayCals)} کالری",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldPrimary,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                        )
                                    }

                                    IconButton(onClick = { onToggleFavorite(food.id) }) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            contentDescription = "علاقه‌مندی",
                                            tint = if (isFav) SaffronAccent else InkMuted
                                        )
                                    }

                                    IconButton(
                                        onClick = { pendingDeleteFood = food },
                                        modifier = Modifier.testTag("delete_food_${food.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = if (food.isCustom) {
                                                tr("حذف غذای سفارشی", "Delete Custom Food")
                                            } else {
                                                tr("حذف غذای پیش‌فرض", "Delete Default Food")
                                            },
                                            tint = WarningCrimson
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Food Detail & Unit Quantity Logging ModalBottomSheet
    activeFoodForModal?.let { food ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { activeFoodForModal = null },
            sheetState = sheetState,
            containerColor = PureWhiteSurface
        ) {
            FoodLogDetailSheetContent(
                food = food,
                initialMeal = selectedMeal,
                isFavorite = uiState.favoriteFoodIds.contains(food.id),
                onToggleFavorite = { onToggleFavorite(food.id) },
                onEditJson = {
                    activeFoodForModal = null
                    editingFoodForJson = food
                },
                onConfirm = { meal, unit, qty ->
                    onLogFood(food, meal, unit, qty)
                    activeFoodForModal = null
                }
            )
        }
    }

    editingFoodForJson?.let { foodToEdit ->
        FoodJsonEditDialog(
            food = foodToEdit,
            isEditedBuiltIn = uiState.editedBuiltInFoodIds.contains(foodToEdit.id),
            onDismiss = { editingFoodForJson = null },
            onSave = { foodId, updatedInput ->
                onUpdateFoodItem(foodId, updatedInput)
            },
            onResetToDefault = { foodId ->
                onResetBuiltInFood(foodId)
            },
            onShowMessage = onShowMessage
        )
    }

    pendingDeleteFood?.let { targetFood ->
        AlertDialog(
            onDismissRequest = { pendingDeleteFood = null },
            containerColor = PureWhiteSurface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = tr("حذف غذا از لیست؟", "Delete Food from List?"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (targetFood.isCustom) {
                        tr(
                            "«${targetFood.name}» از غذاهای ثبت‌شده شما حذف می‌شود.",
                            "\"${targetFood.name}\" will be removed from your custom foods."
                        )
                    } else {
                        tr(
                            "«${targetFood.name}» از لیست غذاهای پیش‌فرض حذف می‌شود. هر زمان خواستید می‌توانید از منوی خروجی/مدیریت غذاها دوباره آن را بازگردانی کنید.",
                            "\"${targetFood.name}\" will be hidden from the default food list. You can restore it anytime from the Food Export dialog."
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (targetFood.isCustom) {
                            onDeleteCustomFood(targetFood.id)
                        } else {
                            onDeleteBuiltInFood(targetFood.id)
                        }
                        pendingDeleteFood = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WarningCrimson),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("confirm_delete_food_button")
                ) {
                    Text(tr("حذف", "Delete"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteFood = null }) {
                    Text(tr("انصراف", "Cancel"), color = InkMuted)
                }
            }
        )
    }

    if (showQuickAddDialog) {
        QuickAddCalorieDialog(
            initialMeal = selectedMeal,
            onDismiss = { showQuickAddDialog = false },
            onConfirm = { title, meal, cals, p, c, f ->
                onLogQuickAdd(title, meal, cals, p, c, f)
                showQuickAddDialog = false
            }
        )
    }

    if (showCustomFoodDialog) {
        CreateCustomFoodDialog(
            onDismiss = { showCustomFoodDialog = false },
            onSave = { input ->
                onSaveCustomFood(input)
                showCustomFoodDialog = false
            }
        )
    }

    if (showSmartAiImportDialog) {
        val existingNormalizedNames = remember(uiState.allFoods) {
            uiState.allFoods.map { PersianTextUtils.normalizePersian(it.name) }.toSet()
        }
        SmartFoodImportDialog(
            selectedMeal = selectedMeal,
            onDismiss = {
                showSmartAiImportDialog = false
                smartDialogAutoPickFile = false
            },
            onSaveFoods = { inputs, alsoLogMeal ->
                onSaveSmartFoods(inputs, alsoLogMeal)
            },
            onShowMessage = onShowMessage,
            initialTab = smartDialogInitialTab,
            autoLaunchFilePicker = smartDialogAutoPickFile,
            existingNormalizedFoodNames = existingNormalizedNames
        )
    }

    if (showCopyDialog) {
        val context = LocalContext.current
        val lang = LocalAppLanguage.current
        val allFoodsList = uiState.allFoods
        val customFoodsList = uiState.customFoods

        fun copyTextToClipboard(clipLabel: String, text: String, successMsg: String) {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            clipboard?.setPrimaryClip(ClipData.newPlainText(clipLabel, text))
            onShowMessage(successMsg)
            showCopyDialog = false
        }

        fun shareFoodsJsonFile(foods: List<FoodItem>, onlyCustom: Boolean) {
            if (foods.isEmpty()) {
                onShowMessage(
                    if (lang.isEnglish) "No foods available to share"
                    else "غذایی برای اشتراک‌گذاری وجود ندارد"
                )
                return
            }
            coroutineScope.launch {
                val uri = withContext(Dispatchers.IO) {
                    runCatching {
                        val json = FoodExportHelper.exportFoodsToJson(foods)
                        val exportDir = File(context.cacheDir, "backups").apply { mkdirs() }
                        val fileName = FoodExportHelper.buildExportFilename(onlyCustom)
                        val file = File(exportDir, fileName)
                        file.writeText(json, Charsets.UTF_8)
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                    }.getOrNull()
                }
                if (uri != null) {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "application/json"
                        putExtra(Intent.EXTRA_STREAM, uri)
                        putExtra(
                            Intent.EXTRA_SUBJECT,
                            if (lang.isEnglish) "KaloriYar Foods Export" else "خروجی کامل غذاهای کالری‌یار"
                        )
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    runCatching {
                        context.startActivity(
                            Intent.createChooser(
                                shareIntent,
                                if (lang.isEnglish) "Share Foods JSON File" else "اشتراک‌گذاری فایل کامل غذاها"
                            )
                        )
                    }.onFailure {
                        onShowMessage(
                            if (lang.isEnglish) "No app found to share the file"
                            else "برنامه‌ای برای اشتراک‌گذاری فایل پیدا نشد"
                        )
                    }
                    showCopyDialog = false
                } else {
                    onShowMessage(
                        if (lang.isEnglish) "Could not prepare export file"
                        else "خطا در آماده‌سازی فایل خروجی"
                    )
                }
            }
        }

        AlertDialog(
            onDismissRequest = { showCopyDialog = false },
            containerColor = PureWhiteSurface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = tr("خروجی و کپی اطلاعات غذاها", "Export & Copy Food Data"),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = tr(
                            "می‌توانید کل اطلاعات غذایی (کالری، پروتئین، کربوهیدرات، چربی، قند، نمک و واحدها) را به صورت فایل JSON ذخیره یا ارسال کنید، یا متن آن را کپی نمایید:",
                            "Export complete nutrition info (calories, macros, units) as a JSON file, share it, or copy to clipboard:"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkMuted
                    )

                    FoodExportGroupCard(
                        title = tr("کل غذاهای برنامه", "All App Foods"),
                        count = allFoodsList.size,
                        containerColor = EmeraldContainer,
                        accentColor = EmeraldPrimary,
                        titleColor = OnEmeraldContainer,
                        saveTag = "export_all_foods_json_file_button",
                        shareTag = "share_all_foods_json_file_button",
                        copyJsonTag = "copy_all_foods_json_button",
                        copyNamesTag = "copy_all_app_food_names_button",
                        onSaveJsonFile = {
                            if (allFoodsList.isEmpty()) {
                                onShowMessage(if (lang.isEnglish) "No foods available" else "غذایی در برنامه موجود نیست")
                            } else {
                                pendingExportFoods = allFoodsList
                                showCopyDialog = false
                                exportFoodsFileLauncher.launch(FoodExportHelper.buildExportFilename(onlyCustom = false))
                            }
                        },
                        onShareJsonFile = { shareFoodsJsonFile(allFoodsList, onlyCustom = false) },
                        onCopyFullJson = {
                            if (allFoodsList.isEmpty()) {
                                onShowMessage(if (lang.isEnglish) "No foods available" else "غذایی در برنامه موجود نیست")
                            } else {
                                coroutineScope.launch {
                                    val json = withContext(Dispatchers.Default) {
                                        FoodExportHelper.exportFoodsToJson(allFoodsList)
                                    }
                                    copyTextToClipboard(
                                        clipLabel = "All KaloriYar Foods JSON",
                                        text = json,
                                        successMsg = if (lang.isEnglish) {
                                            "Copied full JSON info for ${allFoodsList.size} foods"
                                        } else {
                                            "کل اطلاعات ${PersianTextUtils.formatInt(allFoodsList.size)} غذای برنامه (JSON) کپی شد"
                                        }
                                    )
                                }
                            }
                        },
                        onCopyNamesOnly = {
                            val names = allFoodsList.map { it.name }.distinct()
                            if (names.isEmpty()) {
                                onShowMessage(if (lang.isEnglish) "No foods available" else "غذایی در برنامه موجود نیست")
                            } else {
                                copyTextToClipboard(
                                    clipLabel = "All KaloriYar Food Names",
                                    text = names.joinToString("\n"),
                                    successMsg = if (lang.isEnglish) {
                                        "Copied ${names.size} app food names"
                                    } else {
                                        "نام ${PersianTextUtils.formatInt(names.size)} غذای برنامه کپی شد"
                                    }
                                )
                            }
                        }
                    )

                    FoodExportGroupCard(
                        title = tr("غذاهای ثبت‌شده من", "My Added Foods"),
                        count = customFoodsList.size,
                        containerColor = SaffronContainer,
                        accentColor = SaffronAccent,
                        titleColor = MaterialTheme.colorScheme.onSurface,
                        saveTag = "export_custom_foods_json_file_button",
                        shareTag = "share_custom_foods_json_file_button",
                        copyJsonTag = "copy_custom_foods_json_button",
                        copyNamesTag = "copy_my_custom_food_names_button",
                        onSaveJsonFile = {
                            if (customFoodsList.isEmpty()) {
                                onShowMessage(
                                    if (lang.isEnglish) "You haven't added any custom foods yet"
                                    else "هنوز غذایی به صورت شخصی ثبت نکرده‌اید"
                                )
                            } else {
                                pendingExportFoods = customFoodsList
                                showCopyDialog = false
                                exportFoodsFileLauncher.launch(FoodExportHelper.buildExportFilename(onlyCustom = true))
                            }
                        },
                        onShareJsonFile = { shareFoodsJsonFile(customFoodsList, onlyCustom = true) },
                        onCopyFullJson = {
                            if (customFoodsList.isEmpty()) {
                                onShowMessage(
                                    if (lang.isEnglish) "You haven't added any custom foods yet"
                                    else "هنوز غذایی به صورت شخصی ثبت نکرده‌اید"
                                )
                            } else {
                                coroutineScope.launch {
                                    val json = withContext(Dispatchers.Default) {
                                        FoodExportHelper.exportFoodsToJson(customFoodsList)
                                    }
                                    copyTextToClipboard(
                                        clipLabel = "My KaloriYar Foods JSON",
                                        text = json,
                                        successMsg = if (lang.isEnglish) {
                                            "Copied full JSON info for ${customFoodsList.size} custom foods"
                                        } else {
                                            "کل اطلاعات ${PersianTextUtils.formatInt(customFoodsList.size)} غذای ثبت‌شده شما (JSON) کپی شد"
                                        }
                                    )
                                }
                            }
                        },
                        onCopyNamesOnly = {
                            val names = customFoodsList.map { it.name }.distinct()
                            if (names.isEmpty()) {
                                onShowMessage(
                                    if (lang.isEnglish) "You haven't added any custom foods yet"
                                    else "هنوز غذایی به صورت شخصی ثبت نکرده‌اید"
                                )
                            } else {
                                copyTextToClipboard(
                                    clipLabel = "My Custom Food Names",
                                    text = names.joinToString("\n"),
                                    successMsg = if (lang.isEnglish) {
                                        "Copied ${names.size} custom food names"
                                    } else {
                                        "نام ${PersianTextUtils.formatInt(names.size)} غذای ثبت‌شده شما کپی شد"
                                    }
                                )
                            }
                        }
                    )

                    if (uiState.deletedBuiltInFoodIds.isNotEmpty()) {
                        Surface(
                            color = SoftCreamVariant,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, WarmBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    onRestoreDeletedBuiltInFoods()
                                    showCopyDialog = false
                                }
                                .testTag("restore_deleted_builtin_foods_button")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.UploadFile,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = tr(
                                        "بازگردانی غذاهای پیش‌فرض حذف‌شده (${PersianTextUtils.formatInt(uiState.deletedBuiltInFoodIds.size)})",
                                        "Restore Deleted Default Foods (${uiState.deletedBuiltInFoodIds.size})"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldPrimary
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showCopyDialog = false }) {
                    Text(tr("بستن", "Close"), color = InkMuted)
                }
            }
        )
    }
}

@Composable
private fun FoodExportGroupCard(
    title: String,
    count: Int,
    containerColor: Color,
    accentColor: Color,
    titleColor: Color,
    saveTag: String,
    shareTag: String,
    copyJsonTag: String,
    copyNamesTag: String,
    onSaveJsonFile: () -> Unit,
    onShareJsonFile: () -> Unit,
    onCopyFullJson: () -> Unit,
    onCopyNamesOnly: () -> Unit
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = PureWhiteSurface,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "${fmtInt(count)} ${tr("مورد", "items")}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExportActionChip(
                    label = tr("ذخیره فایل JSON", "Save JSON"),
                    icon = Icons.Rounded.Download,
                    accentColor = accentColor,
                    onClick = onSaveJsonFile,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(saveTag)
                )
                ExportActionChip(
                    label = tr("اشتراک‌گذاری", "Share File"),
                    icon = Icons.Rounded.Share,
                    accentColor = accentColor,
                    onClick = onShareJsonFile,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(shareTag)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExportActionChip(
                    label = tr("کپی کل اطلاعات", "Copy Full JSON"),
                    icon = Icons.Rounded.DataObject,
                    accentColor = accentColor,
                    onClick = onCopyFullJson,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(copyJsonTag)
                )
                ExportActionChip(
                    label = tr("کپی فقط نام‌ها", "Copy Names"),
                    icon = Icons.Rounded.FormatListBulleted,
                    accentColor = InkMuted,
                    onClick = onCopyNamesOnly,
                    modifier = Modifier
                        .weight(1f)
                        .testTag(copyNamesTag)
                )
            }
        }
    }
}

@Composable
private fun ExportActionChip(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = PureWhiteSurface,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, WarmBorder),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SmartLoggerSuggestionCard(
    suggestion: MealSuggestion,
    isFavorite: Boolean,
    onCardClick: () -> Unit,
    onEditJsonClick: () -> Unit,
    onQuickLogClick: () -> Unit,
    onToggleFavorite: () -> Unit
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

    SoftCard(
        modifier = Modifier
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onCardClick)
            .testTag("smart_food_item_${suggestion.food.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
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
                        color = EmeraldContainer,
                        shape = CircleShape,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onEditJsonClick)
                            .testTag("smart_edit_food_json_${suggestion.food.id}")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = tr("ویرایش JSON غذا", "Edit Food JSON"),
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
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

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "علاقه‌مندی",
                        tint = if (isFavorite) SaffronAccent else InkMuted
                    )
                }
                Surface(
                    color = EmeraldPrimary,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onQuickLogClick)
                        .testTag("smart_food_quick_log_${suggestion.food.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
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
}

@Composable
private fun UtilityPillButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = PureWhiteSurface,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, WarmBorder),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun FoodLogDetailSheetContent(
    food: FoodItem,
    initialMeal: MealType,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onEditJson: () -> Unit,
    onConfirm: (MealType, FoodUnit, Double) -> Unit
) {
    var meal by remember { mutableStateOf(initialMeal) }
    var selectedUnit by remember {
        mutableStateOf(food.units.firstOrNull { it.label == food.defaultUnit } ?: food.units.first())
    }
    var qtyText by remember { mutableStateOf(if (selectedUnit.label == "گرم") "100" else "1") }

    val qty = (PersianTextUtils.parseDoubleOrNull(qtyText) ?: 0.0).coerceAtLeast(0.0)
    val totalGrams = selectedUnit.grams * qty
    val factor = totalGrams / 100.0
    val previewCals = (food.per100g.calories * factor).roundToInt()
    val previewP = food.per100g.protein * factor
    val previewC = food.per100g.carbs * factor
    val previewF = food.per100g.fat * factor

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(food.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                Text(food.category, style = MaterialTheme.typography.bodySmall, color = InkMuted)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEditJson,
                    modifier = Modifier.testTag("sheet_edit_food_json_${food.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = tr("ویرایش JSON غذا", "Edit Food JSON"),
                        tint = EmeraldPrimary
                    )
                }
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = "علاقه‌مندی",
                        tint = if (isFavorite) SaffronAccent else InkMuted
                    )
                }
            }
        }

        // Meal Selection
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MealType.entries.forEach { m ->
                val active = meal == m
                Surface(
                    color = if (active) EmeraldPrimary else SoftCreamVariant,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { meal = m }
                ) {
                    Text(
                        text = m.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(vertical = 9.dp)
                    )
                }
            }
        }

        // Unit Selection
        Text("انتخاب واحد اندازه‌گیری", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(food.units) { unit ->
                val active = selectedUnit.label == unit.label
                FilterChip(
                    selected = active,
                    onClick = {
                        selectedUnit = unit
                        qtyText = if (unit.label == "گرم") "100" else "1"
                    },
                    label = {
                        Text(
                            text = if (unit.label == "گرم") "گرم" else "${unit.label} (${PersianTextUtils.formatDecimal(unit.grams, 0)} گرم)"
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = EmeraldContainer,
                        selectedLabelColor = EmeraldPrimary
                    )
                )
            }
        }

        // Quantity Stepper + Decimal Input
        val step = if (selectedUnit.label == "گرم") 25.0 else 0.5
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = SoftCreamVariant,
                shape = CircleShape,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        val next = (qty - step).coerceAtLeast(if (selectedUnit.label == "گرم") 10.0 else 0.5)
                        qtyText = next.toString().removeSuffix(".0")
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Remove, contentDescription = "کاهش مقدار")
                }
            }

            PersianNumericField(
                value = qtyText,
                onValueChange = { qtyText = it },
                label = "مقدار (${selectedUnit.label})",
                allowDecimal = true,
                modifier = Modifier
                    .weight(1f)
                    .testTag("food_sheet_quantity_input")
            )

            Surface(
                color = EmeraldPrimary,
                shape = CircleShape,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable {
                        val next = qty + step
                        qtyText = next.toString().removeSuffix(".0")
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.Add, contentDescription = "افزایش مقدار", tint = MaterialTheme.colorScheme.onPrimary)
                }
            }
        }

        // Real-time Macro Preview Card
        Surface(
            color = SoftCreamVariant.copy(alpha = 0.7f),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("پیش‌نمایش تغذیه‌ای (${PersianTextUtils.formatDecimal(totalGrams, 0)} گرم)", style = MaterialTheme.typography.labelMedium, color = InkMuted)
                    Text(
                        text = "${PersianTextUtils.formatInt(previewCals)} کیلوکالری",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = EmeraldPrimary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    PreviewMacroPill("پروتئین", previewP, ProteinColor)
                    PreviewMacroPill("کربوهیدرات", previewC, CarbsColor)
                    PreviewMacroPill("چربی", previewF, FatColor)
                }

                val previewSugar = food.per100g.sugar * factor
                val previewSalt = food.per100g.salt * factor
                val previewTrans = food.per100g.transFat * factor
                if (food.per100g.sugar > 0.0 || food.per100g.salt > 0.0 || food.per100g.transFat > 0.0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        if (food.per100g.sugar > 0.0) {
                            PreviewMacroPill("قند", previewSugar, SaffronAccent)
                        }
                        if (food.per100g.salt > 0.0) {
                            PreviewMacroPill("نمک", previewSalt, InkMuted)
                        }
                        if (food.per100g.transFat > 0.0) {
                            PreviewMacroPill("چربی ترانس", previewTrans, WarningCrimson)
                        }
                    }
                }
            }
        }

        Button(
            onClick = { if (qty > 0.0) onConfirm(meal, selectedUnit, qty) },
            enabled = qty > 0.0,
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("food_sheet_confirm_button")
        ) {
            Text(
                text = "ثبت در ${meal.label}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
    }
}

@Composable
private fun PreviewMacroPill(label: String, grams: Double, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "${PersianTextUtils.formatDecimal(grams, 1)} گرم",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = color
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = InkMuted)
    }
}

@Composable
private fun QuickAddCalorieDialog(
    initialMeal: MealType,
    onDismiss: () -> Unit,
    onConfirm: (String, MealType, Int, Double, Double, Double) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var caloriesText by remember { mutableStateOf("") }
    var proteinText by remember { mutableStateOf("") }
    var carbsText by remember { mutableStateOf("") }
    var fatText by remember { mutableStateOf("") }
    var meal by remember { mutableStateOf(initialMeal) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhiteSurface,
        shape = RoundedCornerShape(22.dp),
        title = { Text("ثبت سریع کالری", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "مناسب برای خوراکی‌های بسته‌بندی‌شده یا ثبت مستقیم عدد کالری",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkMuted
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان (مثلاً بیسکویت ساقه‌طلایی)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                PersianNumericField(
                    value = caloriesText,
                    onValueChange = { caloriesText = it },
                    label = "مقدار کالری *",
                    suffix = "کالری",
                    allowDecimal = false,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PersianNumericField(
                        value = proteinText,
                        onValueChange = { proteinText = it },
                        label = "پروتئین",
                        allowDecimal = true,
                        modifier = Modifier.weight(1f)
                    )
                    PersianNumericField(
                        value = carbsText,
                        onValueChange = { carbsText = it },
                        label = "کربو",
                        allowDecimal = true,
                        modifier = Modifier.weight(1f)
                    )
                    PersianNumericField(
                        value = fatText,
                        onValueChange = { fatText = it },
                        label = "چربی",
                        allowDecimal = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MealType.entries.forEach { m ->
                        val active = meal == m
                        Surface(
                            color = if (active) EmeraldPrimary else SoftCreamVariant,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { meal = m }
                        ) {
                            Text(
                                text = m.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cal = PersianTextUtils.parseIntOrNull(caloriesText) ?: 0
                    if (cal > 0) {
                        onConfirm(
                            title,
                            meal,
                            cal,
                            PersianTextUtils.parseDoubleOrNull(proteinText) ?: 0.0,
                            PersianTextUtils.parseDoubleOrNull(carbsText) ?: 0.0,
                            PersianTextUtils.parseDoubleOrNull(fatText) ?: 0.0
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
            ) {
                Text("ثبت کالری")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = InkMuted) }
        }
    )
}

@Composable
private fun CreateCustomFoodDialog(
    onDismiss: () -> Unit,
    onSave: (CustomFoodInput) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("دسر و شیرینی") }
    var caloriesPer100g by remember { mutableStateOf("") }
    var proteinPer100g by remember { mutableStateOf("") }
    var carbsPer100g by remember { mutableStateOf("") }
    var fatPer100g by remember { mutableStateOf("") }
    var sugarPer100g by remember { mutableStateOf("") }
    var saltPer100g by remember { mutableStateOf("") }
    var transFatPer100g by remember { mutableStateOf("") }
    var customUnitLabel by remember { mutableStateOf("") }
    var customUnitGrams by remember { mutableStateOf("") }
    var microDraft by remember { mutableStateOf(MicronutrientDraft()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PureWhiteSurface,
        shape = RoundedCornerShape(22.dp),
        title = {
            Column {
                Text("افزودن ماده غذایی جدید", fontWeight = FontWeight.Bold)
                Text(
                    text = "مقادیر روی جدول ارزش غذایی (در ۱۰۰ گرم) را وارد کنید",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("نام ماده غذایی * (مثلاً بیسکویت ساقه‌طلایی)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_food_name_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FOOD_CATEGORIES.drop(1)) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                PersianNumericField(
                    value = caloriesPer100g,
                    onValueChange = { caloriesPer100g = it },
                    label = "کالری در ۱۰۰ گرم *",
                    suffix = "کالری",
                    allowDecimal = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("custom_food_calories_input")
                )

                Text(
                    text = "ارزش‌های غذایی اختیاری در ۱۰۰ گرم (در صورت خالی بودن صفر ثبت می‌شود):",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                    fontWeight = FontWeight.SemiBold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PersianNumericField(
                        value = proteinPer100g,
                        onValueChange = { proteinPer100g = it },
                        label = "پروتئین (گ)",
                        allowDecimal = true,
                        modifier = Modifier.weight(1f)
                    )
                    PersianNumericField(
                        value = carbsPer100g,
                        onValueChange = { carbsPer100g = it },
                        label = "کربو (گ)",
                        allowDecimal = true,
                        modifier = Modifier.weight(1f)
                    )
                    PersianNumericField(
                        value = fatPer100g,
                        onValueChange = { fatPer100g = it },
                        label = "چربی (گ)",
                        allowDecimal = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PersianNumericField(
                        value = sugarPer100g,
                        onValueChange = { sugarPer100g = it },
                        label = "قند (گ)",
                        allowDecimal = true,
                        modifier = Modifier.weight(1f)
                    )
                    PersianNumericField(
                        value = saltPer100g,
                        onValueChange = { saltPer100g = it },
                        label = "نمک (گ)",
                        allowDecimal = true,
                        modifier = Modifier.weight(1f)
                    )
                    PersianNumericField(
                        value = transFatPer100g,
                        onValueChange = { transFatPer100g = it },
                        label = "ترانس (گ)",
                        allowDecimal = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = "واحد مصرف دلخواه (اختیاری — پیش‌فرض: گرم):",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkMuted,
                    fontWeight = FontWeight.SemiBold
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customUnitLabel,
                        onValueChange = { customUnitLabel = it },
                        label = { Text("واحد (عدد/بسته)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    PersianNumericField(
                        value = customUnitGrams,
                        onValueChange = { customUnitGrams = it },
                        label = "وزن ۱ واحد (گ)",
                        allowDecimal = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                MicronutrientFieldsSection(
                    draft = microDraft,
                    onChange = { microDraft = it },
                    initiallyExpanded = false
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val calVal = PersianTextUtils.parseDoubleOrNull(caloriesPer100g) ?: 0.0
                    if (name.isNotBlank() && calVal > 0.0) {
                        val base = CustomFoodInput(
                            name = name,
                            category = category,
                            caloriesPer100g = calVal,
                            proteinPer100g = PersianTextUtils.parseDoubleOrNull(proteinPer100g) ?: 0.0,
                            carbsPer100g = PersianTextUtils.parseDoubleOrNull(carbsPer100g) ?: 0.0,
                            fatPer100g = PersianTextUtils.parseDoubleOrNull(fatPer100g) ?: 0.0,
                            sugarPer100g = PersianTextUtils.parseDoubleOrNull(sugarPer100g) ?: 0.0,
                            saltPer100g = PersianTextUtils.parseDoubleOrNull(saltPer100g) ?: 0.0,
                            transFatPer100g = PersianTextUtils.parseDoubleOrNull(transFatPer100g) ?: 0.0,
                            customUnitLabel = customUnitLabel,
                            customUnitGrams = PersianTextUtils.parseDoubleOrNull(customUnitGrams) ?: 0.0
                        )
                        onSave(microDraft.applyTo(base))
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                modifier = Modifier.testTag("custom_food_save_button")
            ) {
                Text("ذخیره دائمی")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف", color = InkMuted) }
        }
    )
}
