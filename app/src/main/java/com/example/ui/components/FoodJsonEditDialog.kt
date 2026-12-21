package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DataObject
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.example.data.CustomFoodInput
import com.example.data.FOOD_CATEGORIES
import com.example.data.FoodItem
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
import com.example.utils.PersianTextUtils
import com.example.utils.SmartFoodParseResult
import com.example.utils.tr
import java.util.Locale

/**
 * Dual-mode food editor dialog for any food item (both built-in default foods and custom foods).
 * - Tab 0 (Form): Visual form with name, category chips, calories, macros, and custom unit.
 *   Every form edit automatically updates the JSON representation in real time.
 * - Tab 1 (JSON): Full JSON editor with Paste-Replace, Copy, Clear, and live validation.
 *   Every valid JSON edit or full replacement automatically updates the visual form fields.
 */
@Composable
fun FoodJsonEditDialog(
    food: FoodItem,
    isEditedBuiltIn: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, CustomFoodInput) -> Unit,
    onResetToDefault: ((String) -> Unit)? = null,
    onShowMessage: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val initialExportable = remember(food.id, food) { FoodExportHelper.toExportable(food) }
    val initialJson = remember(food.id, food) { FoodExportHelper.exportSingleFoodToJson(food) }

    // 0 = Visual Form, 1 = JSON Editor
    var selectedTab by remember(food.id) { mutableIntStateOf(0) }

    // Form state (pre-filled from food)
    var name by remember(food.id, food) { mutableStateOf(initialExportable.name) }
    var category by remember(food.id, food) { mutableStateOf(initialExportable.category) }
    var caloriesText by remember(food.id, food) { mutableStateOf(formatEditNumber(initialExportable.caloriesPer100g)) }
    var proteinText by remember(food.id, food) { mutableStateOf(formatEditNumber(initialExportable.proteinPer100g)) }
    var carbsText by remember(food.id, food) { mutableStateOf(formatEditNumber(initialExportable.carbsPer100g)) }
    var fatText by remember(food.id, food) { mutableStateOf(formatEditNumber(initialExportable.fatPer100g)) }
    var sugarText by remember(food.id, food) { mutableStateOf(formatEditNumber(initialExportable.sugarPer100g)) }
    var saltText by remember(food.id, food) { mutableStateOf(formatEditNumber(initialExportable.saltPer100g)) }
    var transFatText by remember(food.id, food) { mutableStateOf(formatEditNumber(initialExportable.transFatPer100g)) }
    var customUnitLabel by remember(food.id, food) {
        mutableStateOf(if (initialExportable.unitLabel == "گرم") "" else initialExportable.unitLabel)
    }
    var customUnitGramsText by remember(food.id, food) {
        mutableStateOf(if (initialExportable.unitLabel == "گرم") "" else formatEditNumber(initialExportable.unitGrams))
    }

    // Preserved micronutrients state (edited via JSON tab, kept intact during Form edits)
    var preservedMicro by remember(food.id, food) { mutableStateOf(initialExportable) }

    // Raw JSON state
    var jsonText by remember(food.id, food) { mutableStateOf(initialJson) }

    fun buildFormInput(
        fName: String = name,
        fCat: String = category,
        fCal: String = caloriesText,
        fP: String = proteinText,
        fC: String = carbsText,
        fF: String = fatText,
        fSugar: String = sugarText,
        fSalt: String = saltText,
        fTrans: String = transFatText,
        fUnitLabel: String = customUnitLabel,
        fUnitGrams: String = customUnitGramsText
    ): CustomFoodInput {
        val cleanUnit = fUnitLabel.trim()
        val parsedUnitGrams = PersianTextUtils.parseDoubleOrNull(fUnitGrams) ?: 0.0
        val m = preservedMicro
        return CustomFoodInput(
            name = fName.trim(),
            category = fCat,
            caloriesPer100g = (PersianTextUtils.parseDoubleOrNull(fCal) ?: 0.0).coerceAtLeast(0.0),
            proteinPer100g = (PersianTextUtils.parseDoubleOrNull(fP) ?: 0.0).coerceAtLeast(0.0),
            carbsPer100g = (PersianTextUtils.parseDoubleOrNull(fC) ?: 0.0).coerceAtLeast(0.0),
            fatPer100g = (PersianTextUtils.parseDoubleOrNull(fF) ?: 0.0).coerceAtLeast(0.0),
            sugarPer100g = (PersianTextUtils.parseDoubleOrNull(fSugar) ?: 0.0).coerceAtLeast(0.0),
            saltPer100g = (PersianTextUtils.parseDoubleOrNull(fSalt) ?: 0.0).coerceAtLeast(0.0),
            transFatPer100g = (PersianTextUtils.parseDoubleOrNull(fTrans) ?: 0.0).coerceAtLeast(0.0),
            customUnitLabel = if (cleanUnit.isNotEmpty() && cleanUnit != "گرم" && parsedUnitGrams > 0.0) cleanUnit else "",
            customUnitGrams = if (cleanUnit.isNotEmpty() && cleanUnit != "گرم" && parsedUnitGrams > 0.0) parsedUnitGrams else 0.0,
            calciumMgPer100g = m.calciumMgPer100g,
            ironMgPer100g = m.ironMgPer100g,
            magnesiumMgPer100g = m.magnesiumMgPer100g,
            phosphorusMgPer100g = m.phosphorusMgPer100g,
            potassiumMgPer100g = m.potassiumMgPer100g,
            sodiumMgPer100g = m.sodiumMgPer100g,
            zincMgPer100g = m.zincMgPer100g,
            copperMgPer100g = m.copperMgPer100g,
            manganeseMgPer100g = m.manganeseMgPer100g,
            seleniumMcgPer100g = m.seleniumMcgPer100g,
            iodineMcgPer100g = m.iodineMcgPer100g,
            vitaminAMcgPer100g = m.vitaminAMcgPer100g,
            vitaminCMgPer100g = m.vitaminCMgPer100g,
            vitaminDMcgPer100g = m.vitaminDMcgPer100g,
            vitaminEMgPer100g = m.vitaminEMgPer100g,
            vitaminKMcgPer100g = m.vitaminKMcgPer100g,
            vitaminB1MgPer100g = m.vitaminB1MgPer100g,
            vitaminB2MgPer100g = m.vitaminB2MgPer100g,
            vitaminB3MgPer100g = m.vitaminB3MgPer100g,
            vitaminB5MgPer100g = m.vitaminB5MgPer100g,
            vitaminB6MgPer100g = m.vitaminB6MgPer100g,
            vitaminB7McgPer100g = m.vitaminB7McgPer100g,
            vitaminB9McgPer100g = m.vitaminB9McgPer100g,
            vitaminB12McgPer100g = m.vitaminB12McgPer100g
        )
    }

    fun syncFormChangeToJson(
        fName: String = name,
        fCat: String = category,
        fCal: String = caloriesText,
        fP: String = proteinText,
        fC: String = carbsText,
        fF: String = fatText,
        fSugar: String = sugarText,
        fSalt: String = saltText,
        fTrans: String = transFatText,
        fUnitLabel: String = customUnitLabel,
        fUnitGrams: String = customUnitGramsText
    ) {
        val updated = buildFormInput(
            fName, fCat, fCal, fP, fC, fF, fSugar, fSalt, fTrans, fUnitLabel, fUnitGrams
        )
        jsonText = FoodExportHelper.exportCustomFoodInputToJson(updated)
    }

    fun applyParsedInputToForm(input: CustomFoodInput) {
        name = input.name
        category = input.category
        caloriesText = formatEditNumber(input.caloriesPer100g)
        proteinText = formatEditNumber(input.proteinPer100g)
        carbsText = formatEditNumber(input.carbsPer100g)
        fatText = formatEditNumber(input.fatPer100g)
        sugarText = formatEditNumber(input.sugarPer100g)
        saltText = formatEditNumber(input.saltPer100g)
        transFatText = formatEditNumber(input.transFatPer100g)
        if (input.customUnitLabel.isNotBlank() && input.customUnitLabel != "گرم" && input.customUnitGrams > 0.0) {
            customUnitLabel = input.customUnitLabel
            customUnitGramsText = formatEditNumber(input.customUnitGrams)
        } else {
            customUnitLabel = ""
            customUnitGramsText = ""
        }
        preservedMicro = preservedMicro.copy(
            calciumMgPer100g = input.calciumMgPer100g,
            ironMgPer100g = input.ironMgPer100g,
            magnesiumMgPer100g = input.magnesiumMgPer100g,
            phosphorusMgPer100g = input.phosphorusMgPer100g,
            potassiumMgPer100g = input.potassiumMgPer100g,
            sodiumMgPer100g = input.sodiumMgPer100g,
            zincMgPer100g = input.zincMgPer100g,
            copperMgPer100g = input.copperMgPer100g,
            manganeseMgPer100g = input.manganeseMgPer100g,
            seleniumMcgPer100g = input.seleniumMcgPer100g,
            iodineMcgPer100g = input.iodineMcgPer100g,
            vitaminAMcgPer100g = input.vitaminAMcgPer100g,
            vitaminCMgPer100g = input.vitaminCMgPer100g,
            vitaminDMcgPer100g = input.vitaminDMcgPer100g,
            vitaminEMgPer100g = input.vitaminEMgPer100g,
            vitaminKMcgPer100g = input.vitaminKMcgPer100g,
            vitaminB1MgPer100g = input.vitaminB1MgPer100g,
            vitaminB2MgPer100g = input.vitaminB2MgPer100g,
            vitaminB3MgPer100g = input.vitaminB3MgPer100g,
            vitaminB5MgPer100g = input.vitaminB5MgPer100g,
            vitaminB6MgPer100g = input.vitaminB6MgPer100g,
            vitaminB7McgPer100g = input.vitaminB7McgPer100g,
            vitaminB9McgPer100g = input.vitaminB9McgPer100g,
            vitaminB12McgPer100g = input.vitaminB12McgPer100g
        )
    }

    fun updateJsonAndSyncForm(newJson: String) {
        jsonText = newJson
        val parsed = FoodExportHelper.parseSingleFoodJson(newJson)
        if (parsed is SmartFoodParseResult.Success) {
            parsed.foods.firstOrNull()?.let { applyParsedInputToForm(it) }
        }
    }

    val jsonParseResult = remember(jsonText) { FoodExportHelper.parseSingleFoodJson(jsonText) }
    val parsedJsonFood = (jsonParseResult as? SmartFoodParseResult.Success)?.foods?.firstOrNull()
    val jsonErrorMsg = (jsonParseResult as? SmartFoodParseResult.Error)?.let {
        if (lang.isEnglish) it.messageEn else it.messageFa
    }

    val parsedFormCal = PersianTextUtils.parseDoubleOrNull(caloriesText)
    val isFormValid = name.trim().isNotEmpty() && parsedFormCal != null && parsedFormCal >= 0.0
    val canSave = if (selectedTab == 0) isFormValid else parsedJsonFood != null

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        containerColor = PureWhiteSurface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = EmeraldContainer,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = if (selectedTab == 0) Icons.Rounded.EditNote else Icons.Rounded.DataObject,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier
                            .padding(8.dp)
                            .size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("ویرایش اطلاعات غذا", "Edit Food Info"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (food.isCustom) {
                                tr("غذای ثبت‌شده شما", "Your Custom Food")
                            } else {
                                tr("غذای پیش‌فرض برنامه", "Built-in App Food")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = InkMuted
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
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Mode Switcher: Form Editor <-> JSON Editor (two-way auto-synced)
                Surface(
                    color = SoftCreamVariant,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, WarmBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        EditModeTabPill(
                            label = tr("فرم ساده", "Form"),
                            icon = Icons.Rounded.EditNote,
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("food_edit_tab_form")
                        )
                        EditModeTabPill(
                            label = tr("کد JSON", "JSON"),
                            icon = Icons.Rounded.DataObject,
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("food_edit_tab_json")
                        )
                    }
                }

                if (selectedTab == 0) {
                    // --- TAB 0: Visual Form (auto-updates JSON on every change) ---
                    Text(
                        text = tr(
                            "هر تغییری در فرم زیر بدهید به‌طور خودکار در JSON این غذا هم اعمال می‌شود:",
                            "Any change you make here automatically updates the food's JSON:"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            syncFormChangeToJson(fName = it)
                        },
                        label = { Text(tr("نام ماده غذایی * (مثلاً بیسکویت ساقه‌طلایی)", "Food Name *")) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = EmeraldPrimary,
                            unfocusedBorderColor = WarmBorder,
                            focusedLabelColor = EmeraldPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_food_form_name_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(FOOD_CATEGORIES.drop(1)) { cat ->
                            val selected = category == cat
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    category = cat
                                    syncFormChangeToJson(fCat = cat)
                                },
                                label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = EmeraldContainer,
                                    selectedLabelColor = OnEmeraldContainer
                                )
                            )
                        }
                    }

                    PersianNumericField(
                        value = caloriesText,
                        onValueChange = {
                            caloriesText = it
                            syncFormChangeToJson(fCal = it)
                        },
                        label = tr("کالری در ۱۰۰ گرم *", "Calories per 100g *"),
                        suffix = tr("کالری", "kcal"),
                        allowDecimal = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_food_form_calories_input")
                    )

                    Text(
                        text = tr(
                            "ارزش‌های غذایی اختیاری در ۱۰۰ گرم (در صورت خالی بودن صفر ثبت می‌شود):",
                            "Optional nutrition per 100g (blank = 0):"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PersianNumericField(
                            value = proteinText,
                            onValueChange = {
                                proteinText = it
                                syncFormChangeToJson(fP = it)
                            },
                            label = tr("پروتئین (گ)", "Protein (g)"),
                            allowDecimal = true,
                            modifier = Modifier.weight(1f)
                        )
                        PersianNumericField(
                            value = carbsText,
                            onValueChange = {
                                carbsText = it
                                syncFormChangeToJson(fC = it)
                            },
                            label = tr("کربو (گ)", "Carbs (g)"),
                            allowDecimal = true,
                            modifier = Modifier.weight(1f)
                        )
                        PersianNumericField(
                            value = fatText,
                            onValueChange = {
                                fatText = it
                                syncFormChangeToJson(fF = it)
                            },
                            label = tr("چربی (گ)", "Fat (g)"),
                            allowDecimal = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PersianNumericField(
                            value = sugarText,
                            onValueChange = {
                                sugarText = it
                                syncFormChangeToJson(fSugar = it)
                            },
                            label = tr("قند (گ)", "Sugar (g)"),
                            allowDecimal = true,
                            modifier = Modifier.weight(1f)
                        )
                        PersianNumericField(
                            value = saltText,
                            onValueChange = {
                                saltText = it
                                syncFormChangeToJson(fSalt = it)
                            },
                            label = tr("نمک (گ)", "Salt (g)"),
                            allowDecimal = true,
                            modifier = Modifier.weight(1f)
                        )
                        PersianNumericField(
                            value = transFatText,
                            onValueChange = {
                                transFatText = it
                                syncFormChangeToJson(fTrans = it)
                            },
                            label = tr("ترانس (گ)", "Trans (g)"),
                            allowDecimal = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = tr(
                            "واحد مصرف دلخواه (اختیاری — پیش‌فرض: گرم):",
                            "Custom serving unit (optional — default: gram):"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted,
                        fontWeight = FontWeight.SemiBold
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customUnitLabel,
                            onValueChange = {
                                customUnitLabel = it
                                syncFormChangeToJson(fUnitLabel = it)
                            },
                            label = { Text(tr("واحد (عدد/بسته)", "Unit (piece/cup)")) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = WarmBorder,
                                focusedLabelColor = EmeraldPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        PersianNumericField(
                            value = customUnitGramsText,
                            onValueChange = {
                                customUnitGramsText = it
                                syncFormChangeToJson(fUnitGrams = it)
                            },
                            label = tr("وزن ۱ واحد (گ)", "1 unit weight (g)"),
                            allowDecimal = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (!isFormValid) {
                        Surface(
                            color = WarningContainer,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, WarningCrimson.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = tr(
                                    "لطفاً نام ماده غذایی و مقدار کالری معتبر وارد کنید.",
                                    "Please enter a food name and valid calorie value."
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = WarningCrimson,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                } else {
                    // --- TAB 1: Full JSON Editor (auto-syncs Form on valid JSON) ---
                    Text(
                        text = tr(
                            "می‌توانید هر بخش از JSON زیر را ویرایش کنید یا کل آن را جایگزین نمایید (فرم ساده هم خودکار به‌روز می‌شود):",
                            "Edit any field below or replace the entire JSON (Form tab stays synced automatically):"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkMuted
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        JsonToolbarPill(
                            label = tr("جایگذاری کل JSON", "Paste Replace"),
                            icon = Icons.Rounded.ContentPaste,
                            tint = EmeraldPrimary,
                            containerColor = EmeraldContainer,
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                val pasted = clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()?.trim().orEmpty()
                                if (pasted.isNotEmpty()) {
                                    updateJsonAndSyncForm(pasted)
                                    onShowMessage(
                                        if (lang.isEnglish) "Replaced JSON from clipboard"
                                        else "کل JSON از حافظه جایگذاری شد"
                                    )
                                } else {
                                    onShowMessage(
                                        if (lang.isEnglish) "Clipboard is empty"
                                        else "حافظه کلیپ‌بورد خالی است"
                                    )
                                }
                            },
                            modifier = Modifier
                                .weight(1.3f)
                                .testTag("food_json_paste_replace_button")
                        )
                        JsonToolbarPill(
                            label = tr("کپی", "Copy"),
                            icon = Icons.Rounded.ContentCopy,
                            tint = SaffronAccent,
                            containerColor = SaffronContainer,
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                clipboard?.setPrimaryClip(ClipData.newPlainText("Food JSON", jsonText))
                                onShowMessage(
                                    if (lang.isEnglish) "Food JSON copied"
                                    else "JSON این غذا کپی شد"
                                )
                            },
                            modifier = Modifier
                                .weight(0.85f)
                                .testTag("food_json_copy_button")
                        )
                        JsonToolbarPill(
                            label = tr("پاک کردن", "Clear"),
                            icon = Icons.Rounded.DeleteSweep,
                            tint = WarningCrimson,
                            containerColor = WarningContainer,
                            onClick = { jsonText = "" },
                            modifier = Modifier
                                .weight(0.85f)
                                .testTag("food_json_clear_button")
                        )
                    }

                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        OutlinedTextField(
                            value = jsonText,
                            onValueChange = { updateJsonAndSyncForm(it) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("food_json_editor_input"),
                            textStyle = TextStyle(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            placeholder = {
                                Text(
                                    text = "{\n  \"name\": \"...\",\n  \"caloriesPer100g\": 200\n}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 12.sp,
                                    color = InkMuted
                                )
                            },
                            isError = jsonErrorMsg != null,
                            minLines = 10,
                            maxLines = 14,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = EmeraldPrimary,
                                unfocusedBorderColor = WarmBorder,
                                errorBorderColor = WarningCrimson,
                                focusedContainerColor = SoftCreamVariant,
                                unfocusedContainerColor = SoftCreamVariant
                            )
                        )
                    }

                    if (parsedJsonFood != null) {
                        Surface(
                            color = EmeraldContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = EmeraldPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = parsedJsonFood.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = OnEmeraldContainer,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        color = PureWhiteSurface,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = parsedJsonFood.category,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = EmeraldPrimary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                val unitText = if (parsedJsonFood.customUnitLabel.isNotBlank() && parsedJsonFood.customUnitGrams > 0.0) {
                                    "${parsedJsonFood.customUnitLabel} (${PersianTextUtils.formatDecimal(parsedJsonFood.customUnitGrams, 1)} گرم)"
                                } else {
                                    tr("گرم", "g")
                                }
                                Text(
                                    text = tr(
                                        "هر ۱۰۰ گرم: ${PersianTextUtils.formatDecimal(parsedJsonFood.caloriesPer100g, 1)} کالری • واحد: $unitText",
                                        "Per 100g: ${PersianTextUtils.formatDecimal(parsedJsonFood.caloriesPer100g, 1)} kcal • Unit: $unitText"
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = OnEmeraldContainer
                                )

                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${tr("پروتئین", "P")}: ${PersianTextUtils.formatDecimal(parsedJsonFood.proteinPer100g, 1)}گ",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ProteinColor
                                    )
                                    Text(
                                        text = "${tr("کربو", "C")}: ${PersianTextUtils.formatDecimal(parsedJsonFood.carbsPer100g, 1)}گ",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = CarbsColor
                                    )
                                    Text(
                                        text = "${tr("چربی", "F")}: ${PersianTextUtils.formatDecimal(parsedJsonFood.fatPer100g, 1)}گ",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = FatColor
                                    )
                                }
                            }
                        }
                    } else if (jsonErrorMsg != null) {
                        Surface(
                            color = WarningContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, WarningCrimson.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = WarningCrimson,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = jsonErrorMsg,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarningCrimson
                                )
                            }
                        }
                    }
                }

                if (isEditedBuiltIn && onResetToDefault != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Surface(
                        color = SoftCreamVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, WarmBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onResetToDefault(food.id)
                                onDismiss()
                            }
                            .testTag("reset_food_default_button")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                tint = InkMuted,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr("بازگشت به اطلاعات پیش‌فرض برنامه", "Reset to Built-in Default"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val toSave = if (selectedTab == 0) {
                        if (isFormValid) buildFormInput() else null
                    } else {
                        parsedJsonFood
                    }
                    if (toSave != null) {
                        onSave(food.id, toSave)
                        onDismiss()
                    }
                },
                enabled = canSave,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("save_food_json_edit_button")
            ) {
                Text(
                    text = tr("ذخیره تغییرات", "Save Changes"),
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("انصراف", "Cancel"), color = InkMuted)
            }
        }
    )
}

private fun formatEditNumber(value: Double): String {
    if (value == 0.0) return "0"
    return if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
    }
}

@Composable
private fun EditModeTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) EmeraldPrimary else Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.onPrimary else InkMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun JsonToolbarPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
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
