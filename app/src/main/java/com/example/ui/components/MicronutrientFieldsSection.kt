package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.CustomFoodInput
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.InkMuted
import com.example.ui.theme.OnEmeraldContainer
import com.example.ui.theme.SaffronAccent
import com.example.ui.theme.SoftCreamVariant
import com.example.ui.theme.WarmBorder
import com.example.utils.PersianTextUtils
import com.example.utils.fmtInt
import com.example.utils.tr
import java.util.Locale

/**
 * Editable string draft for all 24 micronutrient fields (11 minerals + 13 vitamins per 100g).
 * Shared across CreateCustomFoodDialog, SmartFoodImportDialog, and FoodJsonEditDialog.
 */
data class MicronutrientDraft(
    // Minerals (11)
    val calciumMg: String = "",
    val ironMg: String = "",
    val magnesiumMg: String = "",
    val phosphorusMg: String = "",
    val potassiumMg: String = "",
    val sodiumMg: String = "",
    val zincMg: String = "",
    val copperMg: String = "",
    val manganeseMg: String = "",
    val seleniumMcg: String = "",
    val iodineMcg: String = "",
    // Vitamins (13)
    val vitaminAMcg: String = "",
    val vitaminCMg: String = "",
    val vitaminDMcg: String = "",
    val vitaminEMg: String = "",
    val vitaminKMcg: String = "",
    val vitaminB1Mg: String = "",
    val vitaminB2Mg: String = "",
    val vitaminB3Mg: String = "",
    val vitaminB5Mg: String = "",
    val vitaminB6Mg: String = "",
    val vitaminB7Mcg: String = "",
    val vitaminB9Mcg: String = "",
    val vitaminB12Mcg: String = ""
) {
    private fun parseNonNeg(raw: String): Double =
        (PersianTextUtils.parseDoubleOrNull(raw) ?: 0.0).coerceAtLeast(0.0)

    fun filledCount(): Int = listOf(
        calciumMg, ironMg, magnesiumMg, phosphorusMg, potassiumMg, sodiumMg,
        zincMg, copperMg, manganeseMg, seleniumMcg, iodineMcg,
        vitaminAMcg, vitaminCMg, vitaminDMcg, vitaminEMg, vitaminKMcg,
        vitaminB1Mg, vitaminB2Mg, vitaminB3Mg, vitaminB5Mg, vitaminB6Mg,
        vitaminB7Mcg, vitaminB9Mcg, vitaminB12Mcg
    ).count { parseNonNeg(it) > 0.0 }

    fun applyTo(base: CustomFoodInput): CustomFoodInput = base.copy(
        calciumMgPer100g = parseNonNeg(calciumMg),
        ironMgPer100g = parseNonNeg(ironMg),
        magnesiumMgPer100g = parseNonNeg(magnesiumMg),
        phosphorusMgPer100g = parseNonNeg(phosphorusMg),
        potassiumMgPer100g = parseNonNeg(potassiumMg),
        sodiumMgPer100g = parseNonNeg(sodiumMg),
        zincMgPer100g = parseNonNeg(zincMg),
        copperMgPer100g = parseNonNeg(copperMg),
        manganeseMgPer100g = parseNonNeg(manganeseMg),
        seleniumMcgPer100g = parseNonNeg(seleniumMcg),
        iodineMcgPer100g = parseNonNeg(iodineMcg),
        vitaminAMcgPer100g = parseNonNeg(vitaminAMcg),
        vitaminCMgPer100g = parseNonNeg(vitaminCMg),
        vitaminDMcgPer100g = parseNonNeg(vitaminDMcg),
        vitaminEMgPer100g = parseNonNeg(vitaminEMg),
        vitaminKMcgPer100g = parseNonNeg(vitaminKMcg),
        vitaminB1MgPer100g = parseNonNeg(vitaminB1Mg),
        vitaminB2MgPer100g = parseNonNeg(vitaminB2Mg),
        vitaminB3MgPer100g = parseNonNeg(vitaminB3Mg),
        vitaminB5MgPer100g = parseNonNeg(vitaminB5Mg),
        vitaminB6MgPer100g = parseNonNeg(vitaminB6Mg),
        vitaminB7McgPer100g = parseNonNeg(vitaminB7Mcg),
        vitaminB9McgPer100g = parseNonNeg(vitaminB9Mcg),
        vitaminB12McgPer100g = parseNonNeg(vitaminB12Mcg)
    )

    companion object {
        private fun fmt(v: Double): String {
            if (v <= 0.0) return ""
            return if (v % 1.0 == 0.0) {
                v.toInt().toString()
            } else {
                String.format(Locale.US, "%.3f", v).trimEnd('0').trimEnd('.')
            }
        }

        fun fromCustomFoodInput(input: CustomFoodInput): MicronutrientDraft = MicronutrientDraft(
            calciumMg = fmt(input.calciumMgPer100g),
            ironMg = fmt(input.ironMgPer100g),
            magnesiumMg = fmt(input.magnesiumMgPer100g),
            phosphorusMg = fmt(input.phosphorusMgPer100g),
            potassiumMg = fmt(input.potassiumMgPer100g),
            sodiumMg = fmt(input.sodiumMgPer100g),
            zincMg = fmt(input.zincMgPer100g),
            copperMg = fmt(input.copperMgPer100g),
            manganeseMg = fmt(input.manganeseMgPer100g),
            seleniumMcg = fmt(input.seleniumMcgPer100g),
            iodineMcg = fmt(input.iodineMcgPer100g),
            vitaminAMcg = fmt(input.vitaminAMcgPer100g),
            vitaminCMg = fmt(input.vitaminCMgPer100g),
            vitaminDMcg = fmt(input.vitaminDMcgPer100g),
            vitaminEMg = fmt(input.vitaminEMgPer100g),
            vitaminKMcg = fmt(input.vitaminKMcgPer100g),
            vitaminB1Mg = fmt(input.vitaminB1MgPer100g),
            vitaminB2Mg = fmt(input.vitaminB2MgPer100g),
            vitaminB3Mg = fmt(input.vitaminB3MgPer100g),
            vitaminB5Mg = fmt(input.vitaminB5MgPer100g),
            vitaminB6Mg = fmt(input.vitaminB6MgPer100g),
            vitaminB7Mcg = fmt(input.vitaminB7McgPer100g),
            vitaminB9Mcg = fmt(input.vitaminB9McgPer100g),
            vitaminB12Mcg = fmt(input.vitaminB12McgPer100g)
        )

        fun fromExportable(e: com.example.utils.ExportableFoodItem): MicronutrientDraft = MicronutrientDraft(
            calciumMg = fmt(e.calciumMgPer100g),
            ironMg = fmt(e.ironMgPer100g),
            magnesiumMg = fmt(e.magnesiumMgPer100g),
            phosphorusMg = fmt(e.phosphorusMgPer100g),
            potassiumMg = fmt(e.potassiumMgPer100g),
            sodiumMg = fmt(e.sodiumMgPer100g),
            zincMg = fmt(e.zincMgPer100g),
            copperMg = fmt(e.copperMgPer100g),
            manganeseMg = fmt(e.manganeseMgPer100g),
            seleniumMcg = fmt(e.seleniumMcgPer100g),
            iodineMcg = fmt(e.iodineMcgPer100g),
            vitaminAMcg = fmt(e.vitaminAMcgPer100g),
            vitaminCMg = fmt(e.vitaminCMgPer100g),
            vitaminDMcg = fmt(e.vitaminDMcgPer100g),
            vitaminEMg = fmt(e.vitaminEMgPer100g),
            vitaminKMcg = fmt(e.vitaminKMcgPer100g),
            vitaminB1Mg = fmt(e.vitaminB1MgPer100g),
            vitaminB2Mg = fmt(e.vitaminB2MgPer100g),
            vitaminB3Mg = fmt(e.vitaminB3MgPer100g),
            vitaminB5Mg = fmt(e.vitaminB5MgPer100g),
            vitaminB6Mg = fmt(e.vitaminB6MgPer100g),
            vitaminB7Mcg = fmt(e.vitaminB7McgPer100g),
            vitaminB9Mcg = fmt(e.vitaminB9McgPer100g),
            vitaminB12Mcg = fmt(e.vitaminB12McgPer100g)
        )
    }
}

@Composable
fun MicronutrientFieldsSection(
    draft: MicronutrientDraft,
    onChange: (MicronutrientDraft) -> Unit,
    initiallyExpanded: Boolean = false,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(initiallyExpanded) }
    val filled = remember(draft) { draft.filledCount() }

    Surface(
        color = SoftCreamVariant,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, WarmBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { expanded = !expanded }
                    .padding(horizontal = 12.dp, vertical = 11.dp)
                    .testTag("micronutrients_toggle_section"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Spa,
                        contentDescription = null,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = tr("مواد معدنی و ویتامین‌ها (اختیاری)", "Minerals & Vitamins (Optional)"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (filled > 0) {
                                tr("${fmtInt(filled)} از ۲۴ مورد ثبت شده (در ۱۰۰ گرم)", "$filled of 24 filled (per 100g)")
                            } else {
                                tr("۱۱ ماده معدنی و ۱۳ ویتامین در ۱۰۰ گرم", "11 minerals & 13 vitamins per 100g")
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (filled > 0) EmeraldPrimary else InkMuted
                        )
                    }
                }
                if (filled > 0) {
                    Surface(
                        color = EmeraldContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "${fmtInt(filled)}/۲۴",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = OnEmeraldContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                    contentDescription = tr("باز یا بسته کردن ریزمغذی‌ها", "Toggle micronutrients"),
                    tint = EmeraldPrimary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HorizontalDivider(color = WarmBorder)

                    // Minerals (11)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Science,
                            contentDescription = null,
                            tint = SaffronAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tr("مواد معدنی (۱۱ مورد — در ۱۰۰ گرم)", "Minerals (11 — per 100g)"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MicroNumField(draft.calciumMg, { onChange(draft.copy(calciumMg = it)) }, tr("کلسیم (mg)", "Ca (mg)"), Modifier.weight(1f))
                        MicroNumField(draft.ironMg, { onChange(draft.copy(ironMg = it)) }, tr("آهن (mg)", "Fe (mg)"), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MicroNumField(draft.magnesiumMg, { onChange(draft.copy(magnesiumMg = it)) }, tr("منیزیم (mg)", "Mg (mg)"), Modifier.weight(1f))
                        MicroNumField(draft.phosphorusMg, { onChange(draft.copy(phosphorusMg = it)) }, tr("فسفر (mg)", "P (mg)"), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MicroNumField(draft.potassiumMg, { onChange(draft.copy(potassiumMg = it)) }, tr("پتاسیم (mg)", "K (mg)"), Modifier.weight(1f))
                        MicroNumField(draft.sodiumMg, { onChange(draft.copy(sodiumMg = it)) }, tr("سدیم (mg)", "Na (mg)"), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MicroNumField(draft.zincMg, { onChange(draft.copy(zincMg = it)) }, tr("روی (mg)", "Zn (mg)"), Modifier.weight(1f))
                        MicroNumField(draft.copperMg, { onChange(draft.copy(copperMg = it)) }, tr("مس (mg)", "Cu (mg)"), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MicroNumField(draft.manganeseMg, { onChange(draft.copy(manganeseMg = it)) }, tr("منگنز (mg)", "Mn (mg)"), Modifier.weight(1f))
                        MicroNumField(draft.seleniumMcg, { onChange(draft.copy(seleniumMcg = it)) }, tr("سلنیوم (mcg)", "Se (mcg)"), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MicroNumField(draft.iodineMcg, { onChange(draft.copy(iodineMcg = it)) }, tr("ید (mcg)", "I (mcg)"), Modifier.weight(1f))
                        Spacer(modifier = Modifier.weight(1f))
                    }

                    HorizontalDivider(color = WarmBorder)

                    // Vitamins (13)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Spa,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = tr("ویتامین‌ها (۱۳ مورد — در ۱۰۰ گرم)", "Vitamins (13 — per 100g)"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MicroNumField(draft.vitaminAMcg, { onChange(draft.copy(vitaminAMcg = it)) }, tr("ویتامین A (mcg)", "Vit A (mcg)"), Modifier.weight(1f))
                        MicroNumField(draft.vitaminCMg, { onChange(draft.copy(vitaminCMg = it)) }, tr("ویتامین C (mg)", "Vit C (mg)"), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MicroNumField(draft.vitaminDMcg, { onChange(draft.copy(vitaminDMcg = it)) }, tr("ویتامین D (mcg)", "Vit D (mcg)"), Modifier.weight(1f))
                        MicroNumField(draft.vitaminEMg, { onChange(draft.copy(vitaminEMg = it)) }, tr("ویتامین E (mg)", "Vit E (mg)"), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MicroNumField(draft.vitaminKMcg, { onChange(draft.copy(vitaminKMcg = it)) }, tr("ویتامین K (mcg)", "Vit K (mcg)"), Modifier.weight(1f))
                        MicroNumField(draft.vitaminB1Mg, { onChange(draft.copy(vitaminB1Mg = it)) }, tr("تیامین B1 (mg)", "B1 (mg)"), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MicroNumField(draft.vitaminB2Mg, { onChange(draft.copy(vitaminB2Mg = it)) }, tr("ریبوفلاوین B2 (mg)", "B2 (mg)"), Modifier.weight(1f))
                        MicroNumField(draft.vitaminB3Mg, { onChange(draft.copy(vitaminB3Mg = it)) }, tr("نیاسین B3 (mg)", "B3 (mg)"), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MicroNumField(draft.vitaminB5Mg, { onChange(draft.copy(vitaminB5Mg = it)) }, tr("پانتوتنیک B5 (mg)", "B5 (mg)"), Modifier.weight(1f))
                        MicroNumField(draft.vitaminB6Mg, { onChange(draft.copy(vitaminB6Mg = it)) }, tr("ویتامین B6 (mg)", "B6 (mg)"), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MicroNumField(draft.vitaminB7Mcg, { onChange(draft.copy(vitaminB7Mcg = it)) }, tr("بیوتین B7 (mcg)", "B7 (mcg)"), Modifier.weight(1f))
                        MicroNumField(draft.vitaminB9Mcg, { onChange(draft.copy(vitaminB9Mcg = it)) }, tr("فولات B9 (mcg)", "B9 (mcg)"), Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MicroNumField(draft.vitaminB12Mcg, { onChange(draft.copy(vitaminB12Mcg = it)) }, tr("ویتامین B12 (mcg)", "B12 (mcg)"), Modifier.weight(1f))
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun MicroNumField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    PersianNumericField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        allowDecimal = true,
        modifier = modifier
    )
}
